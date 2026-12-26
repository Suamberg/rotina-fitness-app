package com.rotinafitness.app.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.rotinafitness.app.domain.model.AuthSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.authSessionDataStore: DataStore<Preferences> by preferencesDataStore(name = "auth_session_secure")

@kotlinx.serialization.Serializable
data class SupabaseRuntimeConfig(
    val url: String,
    val anonKey: String
)

interface AuthSessionStorage {
    val session: Flow<AuthSession?>
    suspend fun getSession(): AuthSession?
    suspend fun saveSession(session: AuthSession)
    suspend fun clearSession()
    suspend fun getSupabaseConfig(): SupabaseRuntimeConfig? = null
    suspend fun saveSupabaseConfig(config: SupabaseRuntimeConfig) {}
    suspend fun clearSupabaseConfig() {}
}

class SecureAuthSessionStore(private val context: Context) : AuthSessionStorage {

    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val ENCRYPTED_SESSION = stringPreferencesKey("encrypted_session_v1")
        val ENCRYPTED_SUPABASE_CONFIG = stringPreferencesKey("encrypted_supabase_cfg_v1")
    }

    override val session: Flow<AuthSession?> = context.authSessionDataStore.data.map { prefs ->
        val encoded = prefs[Keys.ENCRYPTED_SESSION] ?: return@map null
        runCatching {
            val decrypted = decrypt(encoded)
            json.decodeFromString<AuthSession>(decrypted)
        }.getOrNull()
    }

    override suspend fun getSession(): AuthSession? = session.first()

    override suspend fun saveSession(session: AuthSession) {
        val plain = json.encodeToString(session)
        val encrypted = encrypt(plain)
        context.authSessionDataStore.edit { prefs ->
            prefs[Keys.ENCRYPTED_SESSION] = encrypted
        }
    }

    override suspend fun clearSession() {
        context.authSessionDataStore.edit { prefs ->
            prefs.remove(Keys.ENCRYPTED_SESSION)
        }
    }

    override suspend fun getSupabaseConfig(): SupabaseRuntimeConfig? {
        val encoded = context.authSessionDataStore.data.first()[Keys.ENCRYPTED_SUPABASE_CONFIG] ?: return null
        return runCatching {
            val decrypted = decrypt(encoded)
            json.decodeFromString<SupabaseRuntimeConfig>(decrypted)
        }.getOrNull()
    }

    override suspend fun saveSupabaseConfig(config: SupabaseRuntimeConfig) {
        val plain = json.encodeToString(config)
        val encrypted = encrypt(plain)
        context.authSessionDataStore.edit { prefs ->
            prefs[Keys.ENCRYPTED_SUPABASE_CONFIG] = encrypted
        }
    }

    override suspend fun clearSupabaseConfig() {
        context.authSessionDataStore.edit { prefs ->
            prefs.remove(Keys.ENCRYPTED_SUPABASE_CONFIG)
        }
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
        val combined = ByteArray(1 + iv.size + cipherBytes.size)
        combined[0] = iv.size.toByte()
        System.arraycopy(iv, 0, combined, 1, iv.size)
        System.arraycopy(cipherBytes, 0, combined, 1 + iv.size, cipherBytes.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(encoded: String): String {
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        require(combined.size > 13) { "Payload cifrado inválido." }
        val ivLength = combined[0].toInt() and 0xFF
        val iv = combined.copyOfRange(1, 1 + ivLength)
        val cipherBytes = combined.copyOfRange(1 + ivLength, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        val plainBytes = cipher.doFinal(cipherBytes)
        return String(plainBytes, StandardCharsets.UTF_8)
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "rotinafitness_supabase_session_aes_gcm"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}

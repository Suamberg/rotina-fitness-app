package com.rotinafitness.app.data.remote

import com.rotinafitness.app.BuildConfig
import com.rotinafitness.app.domain.model.AuthSession
import com.rotinafitness.app.domain.model.AuthSignUpResult
import com.rotinafitness.app.domain.model.ExerciseGuide
import com.rotinafitness.app.domain.model.SupabaseAuthCallbackParser
import com.rotinafitness.app.domain.model.WorkoutImportPayload
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import java.time.Instant

@Serializable
private data class RemoteTemplateRow(
    @SerialName("share_code") val shareCode: String,
    val title: String,
    @SerialName("trainer_name") val trainerName: String = "Personal Trainer",
    val payload: WorkoutImportPayload
)

@Serializable
private data class PublishTemplateRequest(
    @SerialName("share_code") val shareCode: String,
    val title: String,
    @SerialName("trainer_name") val trainerName: String,
    val payload: WorkoutImportPayload,
    @SerialName("created_by") val createdBy: String
)

@Serializable
private data class RemoteExerciseRow(
    val slug: String,
    @SerialName("name_pt") val namePt: String,
    @SerialName("aliases_pt") val aliasesPt: List<String> = emptyList(),
    val category: String = "strength",
    val equipment: String = "Peso corporal",
    @SerialName("primary_muscles") val primaryMuscles: List<String> = emptyList(),
    @SerialName("secondary_muscles") val secondaryMuscles: List<String> = emptyList(),
    @SerialName("instructions_pt") val instructionsPt: List<String> = emptyList(),
    @SerialName("common_mistakes_pt") val commonMistakesPt: List<String> = emptyList(),
    @SerialName("media_url") val mediaUrl: String? = null
)

@Serializable
private data class ParseWorkoutRequest(
    val text: String? = null,
    val shareCode: String? = null,
    val trainerName: String? = null
)

@Serializable
private data class EmailPasswordRequest(
    val email: String,
    val password: String
)

@Serializable
private data class MagicLinkRequest(
    val email: String,
    @SerialName("create_user") val createUser: Boolean = true
)

@Serializable
private data class RefreshTokenRequest(
    @SerialName("refresh_token") val refreshToken: String
)

@Serializable
data class SupabaseAuthUserDto(
    val id: String,
    val email: String? = null
)

@Serializable
private data class SupabaseAuthResponse(
    @SerialName("access_token") val accessToken: String? = null,
    @SerialName("refresh_token") val refreshToken: String? = null,
    @SerialName("expires_in") val expiresIn: Long? = null,
    @SerialName("expires_at") val expiresAt: Long? = null,
    val user: SupabaseAuthUserDto? = null,
    val id: String? = null,
    val email: String? = null
)

@Serializable
private data class SupabaseErrorPayload(
    val msg: String? = null,
    val message: String? = null,
    @SerialName("error_description") val errorDescription: String? = null,
    val error: String? = null
)

class SupabaseRestClient(
    baseUrl: String = BuildConfig.SUPABASE_URL.trimEnd('/'),
    anonKey: String = BuildConfig.SUPABASE_ANON_KEY.trim(),
    httpClient: HttpClient? = null
) {
    @Volatile
    private var baseUrl: String = baseUrl.trim().trimEnd('/')

    @Volatile
    private var anonKey: String = anonKey.trim()

    val currentBaseUrl: String
        get() = baseUrl

    fun updateCredentials(url: String, key: String) {
        baseUrl = url.trim().trimEnd('/')
        anonKey = key.trim()
    }

    private val jsonConfig = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = true
    }

    private val client: HttpClient = httpClient ?: HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(jsonConfig)
        }
    }

    val isConfigured: Boolean
        get() = baseUrl.startsWith("https://") && anonKey.isNotEmpty()

    private fun HttpRequestBuilder.applySupabaseHeaders(accessToken: String? = null) {
        header("apikey", anonKey)
        val bearer = accessToken?.takeIf { it.isNotBlank() }
            ?: anonKey.takeIf { it.startsWith("eyJ") }
        if (bearer != null) {
            header("Authorization", "Bearer $bearer")
        }
    }

    // ---------- SUPABASE AUTH (/auth/v1) ----------
    suspend fun signInWithPassword(email: String, password: String): Result<AuthSession> = runCatching {
        check(isConfigured) { "Supabase não configurado em local.properties." }
        val normalizedEmail = email.trim()
        require(normalizedEmail.contains("@")) { "Informe um e-mail válido." }
        require(password.length >= 6) { "A senha deve ter pelo menos 6 caracteres." }

        val response = client.post("$baseUrl/auth/v1/token") {
            url { parameters.append("grant_type", "password") }
            applySupabaseHeaders()
            contentType(ContentType.Application.Json)
            setBody(EmailPasswordRequest(email = normalizedEmail, password = password))
        }
        if (!response.status.isSuccess()) {
            error(extractErrorMessage(response, "Falha ao entrar. Verifique e-mail e senha."))
        }
        val payload = response.body<SupabaseAuthResponse>()
        payload.toAuthSession(fallbackEmail = normalizedEmail)
            ?: error("Sessão incompleta retornada pelo Supabase Auth.")
    }

    suspend fun signUpWithPassword(email: String, password: String): Result<AuthSignUpResult> = runCatching {
        check(isConfigured) { "Supabase não configurado em local.properties." }
        val normalizedEmail = email.trim()
        require(normalizedEmail.contains("@")) { "Informe um e-mail válido." }
        require(password.length >= 6) { "A senha deve ter pelo menos 6 caracteres." }

        val response = client.post("$baseUrl/auth/v1/signup") {
            url { parameters.append("redirect_to", SupabaseAuthCallbackParser.REDIRECT_URI) }
            applySupabaseHeaders()
            contentType(ContentType.Application.Json)
            setBody(EmailPasswordRequest(email = normalizedEmail, password = password))
        }
        if (!response.status.isSuccess()) {
            error(extractErrorMessage(response, "Não foi possível criar a conta."))
        }
        val payload = response.body<SupabaseAuthResponse>()
        val session = payload.toAuthSession(fallbackEmail = normalizedEmail)
        if (session != null) {
            AuthSignUpResult.SignedIn(session)
        } else {
            AuthSignUpResult.ConfirmationRequired(email = payload.user?.email ?: payload.email ?: normalizedEmail)
        }
    }

    suspend fun sendMagicLink(
        email: String,
        redirectTo: String = SupabaseAuthCallbackParser.REDIRECT_URI
    ): Result<Unit> = runCatching {
        check(isConfigured) { "Supabase não configurado em local.properties." }
        val normalizedEmail = email.trim()
        require(normalizedEmail.contains("@")) { "Informe um e-mail válido." }

        val response = client.post("$baseUrl/auth/v1/otp") {
            url { parameters.append("redirect_to", redirectTo) }
            applySupabaseHeaders()
            contentType(ContentType.Application.Json)
            setBody(MagicLinkRequest(email = normalizedEmail, createUser = true))
        }
        if (!response.status.isSuccess()) {
            error(extractErrorMessage(response, "Não foi possível enviar o Magic Link."))
        }
    }

    suspend fun refreshSession(refreshToken: String): Result<AuthSession> = runCatching {
        check(isConfigured) { "Supabase não configurado em local.properties." }
        require(refreshToken.isNotBlank()) { "Refresh token ausente." }

        val response = client.post("$baseUrl/auth/v1/token") {
            url { parameters.append("grant_type", "refresh_token") }
            applySupabaseHeaders()
            contentType(ContentType.Application.Json)
            setBody(RefreshTokenRequest(refreshToken = refreshToken))
        }
        if (!response.status.isSuccess()) {
            error(extractErrorMessage(response, "Sessão expirada. Entre novamente."))
        }
        val payload = response.body<SupabaseAuthResponse>()
        payload.toAuthSession(fallbackEmail = "")
            ?: error("Resposta de refresh sem access_token.")
    }

    suspend fun fetchAuthUser(accessToken: String): Result<SupabaseAuthUserDto> = runCatching {
        check(isConfigured) { "Supabase não configurado em local.properties." }
        val response = client.get("$baseUrl/auth/v1/user") {
            applySupabaseHeaders(accessToken)
        }
        if (!response.status.isSuccess()) {
            error(extractErrorMessage(response, "Não foi possível validar o usuário autenticado."))
        }
        response.body<SupabaseAuthUserDto>()
    }

    suspend fun signOut(accessToken: String): Result<Unit> = runCatching {
        if (!isConfigured || accessToken.isBlank()) return@runCatching
        client.post("$baseUrl/auth/v1/logout") {
            applySupabaseHeaders(accessToken)
        }
    }

    // ---------- PUBLIC CATALOG, TEMPLATES & EDGE FUNCTION ----------
    suspend fun fetchTemplateByShareCode(
        shareCode: String,
        accessToken: String? = null
    ): Result<WorkoutImportPayload> = runCatching {
        check(isConfigured) { "Supabase não configurado em local.properties." }
        val normalized = shareCode.trim().uppercase()
        val response = client.get("$baseUrl/rest/v1/shared_workout_templates") {
            url {
                parameters.append("share_code", "eq.$normalized")
                parameters.append("select", "share_code,title,trainer_name,payload")
                parameters.append("limit", "1")
            }
            applySupabaseHeaders(accessToken)
        }
        check(response.status.isSuccess()) { "Erro HTTP ${response.status.value} ao buscar código." }
        val rows: List<RemoteTemplateRow> = response.body()
        rows.firstOrNull()?.payload ?: error("Código '$normalized' não encontrado no Supabase.")
    }

    suspend fun invokeParseWorkoutEdgeFunction(
        rawText: String,
        trainerName: String = "Personal Trainer",
        accessToken: String? = null
    ): Result<WorkoutImportPayload> = runCatching {
        check(isConfigured) { "Supabase não configurado em local.properties." }
        val response = client.post("$baseUrl/functions/v1/parse-workout") {
            applySupabaseHeaders(accessToken)
            contentType(ContentType.Application.Json)
            setBody(ParseWorkoutRequest(text = rawText, trainerName = trainerName))
        }
        check(response.status.isSuccess()) { "Edge Function retornou HTTP ${response.status.value}." }
        response.body<WorkoutImportPayload>()
    }

    suspend fun fetchRemoteExerciseCatalog(
        accessToken: String? = null
    ): Result<List<ExerciseGuide>> = runCatching {
        check(isConfigured) { "Supabase não configurado em local.properties." }
        val response = client.get("$baseUrl/rest/v1/exercises") {
            url {
                parameters.append("select", "slug,name_pt,aliases_pt,category,equipment,primary_muscles,secondary_muscles,instructions_pt,common_mistakes_pt,media_url")
                parameters.append("order", "name_pt.asc")
            }
            applySupabaseHeaders(accessToken)
        }
        check(response.status.isSuccess()) { "Erro HTTP ${response.status.value} ao baixar catálogo." }
        response.body<List<RemoteExerciseRow>>().map {
            ExerciseGuide(
                slug = it.slug,
                namePt = it.namePt,
                aliasesPt = it.aliasesPt,
                category = it.category,
                equipment = it.equipment,
                primaryMuscles = it.primaryMuscles,
                secondaryMuscles = it.secondaryMuscles,
                instructionsPt = it.instructionsPt,
                commonMistakesPt = it.commonMistakesPt,
                mediaUrl = it.mediaUrl
            )
        }
    }

    // ---------- BIDIRECTIONAL TABLE SYNC (/rest/v1) ----------
    suspend fun pushRowsToTable(
        tableName: String,
        rows: List<JsonObject>,
        accessToken: String,
        onConflict: String? = null
    ): Result<Unit> = runCatching {
        check(isConfigured) { "Supabase não configurado em local.properties." }
        require(accessToken.isNotBlank()) { "Usuário não autenticado para enviar dados." }
        if (rows.isEmpty()) return@runCatching
        val response = client.post("$baseUrl/rest/v1/$tableName") {
            url {
                if (!onConflict.isNullOrBlank()) {
                    parameters.append("on_conflict", onConflict)
                }
            }
            applySupabaseHeaders(accessToken)
            header("Prefer", "resolution=merge-duplicates,return=minimal")
            contentType(ContentType.Application.Json)
            setBody(rows)
        }
        if (!response.status.isSuccess()) {
            error(extractErrorMessage(response, "Falha ao enviar '$tableName' (HTTP ${response.status.value})."))
        }
    }

    suspend fun fetchRowsFromTable(
        tableName: String,
        accessToken: String,
        updatedAfterIso: String? = null
    ): Result<List<JsonObject>> = runCatching {
        check(isConfigured) { "Supabase não configurado em local.properties." }
        require(accessToken.isNotBlank()) { "Usuário não autenticado para baixar dados." }
        val response = client.get("$baseUrl/rest/v1/$tableName") {
            url {
                parameters.append("select", "*")
                if (!updatedAfterIso.isNullOrBlank()) {
                    parameters.append("updated_at", "gt.$updatedAfterIso")
                }
                parameters.append("order", "updated_at.asc")
            }
            applySupabaseHeaders(accessToken)
        }
        if (!response.status.isSuccess()) {
            error(extractErrorMessage(response, "Falha ao baixar '$tableName' (HTTP ${response.status.value})."))
        }
        response.body<List<JsonObject>>()
    }

    suspend fun deleteRowFromTable(
        tableName: String,
        recordId: String,
        accessToken: String
    ): Result<Unit> = runCatching {
        check(isConfigured) { "Supabase não configurado em local.properties." }
        require(accessToken.isNotBlank()) { "Usuário não autenticado para remover dados." }
        val uuid = SyncMappers.ensureUuid(recordId)
        val response = client.delete("$baseUrl/rest/v1/$tableName") {
            url {
                parameters.append("id", "eq.$uuid")
            }
            applySupabaseHeaders(accessToken)
        }
        if (!response.status.isSuccess()) {
            error(extractErrorMessage(response, "Falha ao remover '$tableName/$uuid' (HTTP ${response.status.value})."))
        }
    }

    suspend fun publishSharedWorkoutTemplate(
        shareCode: String,
        payload: WorkoutImportPayload,
        userId: String,
        accessToken: String
    ): Result<String> = runCatching {
        check(isConfigured) { "Supabase não configurado em local.properties." }
        require(accessToken.isNotBlank()) { "Entre na sua conta para publicar um código na nuvem." }
        val normalizedCode = shareCode.trim().uppercase()
        val body = PublishTemplateRequest(
            shareCode = normalizedCode,
            title = payload.title.ifBlank { "Ficha Compartilhada" },
            trainerName = payload.trainerName.ifBlank { "Personal Trainer" },
            payload = payload,
            createdBy = userId
        )
        val response = client.post("$baseUrl/rest/v1/shared_workout_templates") {
            applySupabaseHeaders(accessToken)
            header("Prefer", "return=minimal")
            contentType(ContentType.Application.Json)
            setBody(body)
        }
        if (!response.status.isSuccess()) {
            error(extractErrorMessage(response, "Falha ao publicar código '$normalizedCode' (HTTP ${response.status.value})."))
        }
        normalizedCode
    }

    private fun SupabaseAuthResponse.toAuthSession(fallbackEmail: String): AuthSession? {
        val token = accessToken?.takeIf { it.isNotBlank() } ?: return null
        val refresh = refreshToken?.takeIf { it.isNotBlank() } ?: return null
        val uid = user?.id ?: id ?: return null
        val mail = user?.email ?: email ?: fallbackEmail
        val nowSec = Instant.now().epochSecond
        val exp = expiresAt ?: expiresIn?.let { nowSec + it } ?: (nowSec + 3600L)
        return AuthSession(
            accessToken = token,
            refreshToken = refresh,
            userId = uid,
            email = mail,
            expiresAtEpochSec = exp
        )
    }

    private suspend fun extractErrorMessage(response: HttpResponse, fallback: String): String {
        val rawBody = runCatching { response.bodyAsText() }.getOrNull().orEmpty()
        val parsed = runCatching { jsonConfig.decodeFromString<SupabaseErrorPayload>(rawBody) }.getOrNull()
        val detail = parsed?.msg ?: parsed?.errorDescription ?: parsed?.message ?: parsed?.error
        return if (!detail.isNullOrBlank()) "$detail (HTTP ${response.status.value})" else fallback
    }
}

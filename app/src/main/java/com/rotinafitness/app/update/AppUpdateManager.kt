package com.rotinafitness.app.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.rotinafitness.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

data class ReleaseUpdateInfo(
    val tagName: String,
    val title: String,
    val notes: String,
    val apkUrl: String,
    val apkSizeBytes: Long,
    val sha256Hex: String?,
    val htmlUrl: String
)

object VersionComparator {
    fun parseParts(raw: String): List<Int> {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V").substringBefore("-")
        if (cleaned.isBlank()) return emptyList()
        return cleaned.split(".").map { segment ->
            segment.filter { it.isDigit() }.toIntOrNull() ?: 0
        }
    }

    fun isRemoteNewer(currentVersion: String, remoteTag: String): Boolean {
        val local = parseParts(currentVersion)
        val remote = parseParts(remoteTag)
        if (remote.isEmpty()) return false
        val maxLen = maxOf(local.size, remote.size)
        for (i in 0 until maxLen) {
            val l = local.getOrElse(i) { 0 }
            val r = remote.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }
}

@Serializable
private data class GitHubReleaseAssetDto(
    val name: String = "",
    @SerialName("browser_download_url") val browserDownloadUrl: String = "",
    val size: Long = 0L,
    val digest: String? = null
)

@Serializable
private data class GitHubReleaseDto(
    @SerialName("tag_name") val tagName: String = "",
    val name: String? = null,
    val body: String? = null,
    @SerialName("html_url") val htmlUrl: String = "",
    val assets: List<GitHubReleaseAssetDto> = emptyList()
)

object GitHubReleaseParser {
    private val json = Json { ignoreUnknownKeys = true }

    fun parseLatestRelease(rawJson: String): ReleaseUpdateInfo? {
        val dto = runCatching { json.decodeFromString<GitHubReleaseDto>(rawJson) }.getOrNull() ?: return null
        if (dto.tagName.isBlank()) return null
        val apkAsset = dto.assets.firstOrNull { asset ->
            asset.name.endsWith(".apk", ignoreCase = true) &&
                asset.browserDownloadUrl.startsWith("https://github.com/")
        } ?: return null
        val sha256 = apkAsset.digest
            ?.trim()
            ?.takeIf { it.startsWith("sha256:", ignoreCase = true) }
            ?.substringAfter(":")
            ?.lowercase()
            ?.takeIf { it.length == 64 }
        return ReleaseUpdateInfo(
            tagName = dto.tagName.trim(),
            title = dto.name?.takeIf { it.isNotBlank() } ?: "RotinaFitness ${dto.tagName.trim()}",
            notes = dto.body?.trim().orEmpty(),
            apkUrl = apkAsset.browserDownloadUrl.trim(),
            apkSizeBytes = apkAsset.size.coerceAtLeast(0L),
            sha256Hex = sha256,
            htmlUrl = dto.htmlUrl.trim()
        )
    }
}

class AppUpdateManager(
    private val context: Context,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()
) {
    private val updatesDir: File
        get() = File(context.cacheDir, "updates")

    fun cleanupCachedApks() {
        runCatching {
            val dir = updatesDir
            if (dir.exists()) {
                dir.listFiles()?.forEach { file ->
                    if (file.isFile) file.delete()
                }
            }
        }
    }

    suspend fun checkLatestRelease(
        repo: String = BuildConfig.GITHUB_REPO
    ): Result<ReleaseUpdateInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val request = Request.Builder()
                .url("https://api.github.com/repos/$repo/releases/latest")
                .header("Accept", "application/vnd.github+json")
                .header("User-Agent", "RotinaFitness-Android/${BuildConfig.VERSION_NAME}")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Não foi possível verificar atualizações (HTTP ${response.code}).")
                }
                val body = response.body?.string().orEmpty()
                GitHubReleaseParser.parseLatestRelease(body)
                    ?: error("Nenhum APK válido encontrado na última release do GitHub.")
            }
        }
    }

    suspend fun downloadApk(
        info: ReleaseUpdateInfo,
        onProgress: (downloadedBytes: Long, totalBytes: Long) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            require(info.apkUrl.startsWith("https://github.com/")) {
                "URL de atualização não confiável."
            }
            val dir = updatesDir.apply { mkdirs() }
            val tempFile = File(dir, "RotinaFitness-download.tmp")
            val safeTag = info.tagName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val targetFile = File(dir, "RotinaFitness-$safeTag.apk")
            if (tempFile.exists()) tempFile.delete()
            if (targetFile.exists()) targetFile.delete()

            val request = Request.Builder()
                .url(info.apkUrl)
                .header("User-Agent", "RotinaFitness-Android/${BuildConfig.VERSION_NAME}")
                .build()

            val digest = MessageDigest.getInstance("SHA-256")
            var downloaded = 0L

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    error("Falha ao baixar atualização (HTTP ${response.code}).")
                }
                val body = response.body ?: error("Resposta vazia ao baixar APK.")
                val totalBytes = body.contentLength().takeIf { it > 0L } ?: info.apkSizeBytes
                onProgress(0L, totalBytes)

                val buffer = ByteArray(16 * 1024)
                val headerBytes = ByteArray(4)
                var headerRead = 0
                var lastReported = 0L

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            if (headerRead < 4) {
                                val toCopy = minOf(4 - headerRead, read)
                                System.arraycopy(buffer, 0, headerBytes, headerRead, toCopy)
                                headerRead += toCopy
                            }
                            output.write(buffer, 0, read)
                            digest.update(buffer, 0, read)
                            downloaded += read
                            if (downloaded - lastReported >= 64 * 1024 || downloaded == totalBytes) {
                                lastReported = downloaded
                                onProgress(downloaded, totalBytes)
                            }
                        }
                        output.flush()
                    }
                }
                onProgress(downloaded, maxOf(totalBytes, downloaded))

                // Verifica assinatura mágica ZIP/APK (PK\x03\x04)
                val isValidZip = headerRead == 4 &&
                    headerBytes[0] == 0x50.toByte() &&
                    headerBytes[1] == 0x4B.toByte() &&
                    headerBytes[2] == 0x03.toByte() &&
                    headerBytes[3] == 0x04.toByte()
                if (!isValidZip) {
                    tempFile.delete()
                    error("O arquivo baixado não é um APK válido.")
                }

                // Verifica SHA-256 se a release fornecer o digest
                val expectedHash = info.sha256Hex
                if (!expectedHash.isNullOrBlank()) {
                    val actualHash = digest.digest().joinToString("") { "%02x".format(it) }
                    if (!actualHash.equals(expectedHash, ignoreCase = true)) {
                        tempFile.delete()
                        error("Falha na verificação de integridade SHA-256 do APK.")
                    }
                }
            }

            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            targetFile
        }
    }

    fun canRequestPackageInstalls(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.O ||
            context.packageManager.canRequestPackageInstalls()
    }

    fun buildManageUnknownSourcesIntent(): Intent {
        return Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun launchApkInstaller(apkFile: File): Result<Unit> = runCatching {
        require(apkFile.exists()) { "Arquivo APK não encontrado para instalação." }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
    }
}

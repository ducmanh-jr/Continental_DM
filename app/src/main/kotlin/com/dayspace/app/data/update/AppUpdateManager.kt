package com.dayspace.app.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest

data class AppUpdateInfo(
    val versionCode: Long,
    val versionName: String,
    val apkUrl: String,
    val changelog: String,
    val sha256: String = ""
)

sealed interface UpdateDownloadState {
    data object Idle : UpdateDownloadState
    data class Downloading(val progressPercent: Int) : UpdateDownloadState
    data class ReadyToInstall(val apkFile: File) : UpdateDownloadState
    data class Error(val message: String) : UpdateDownloadState
}

sealed interface UpdateCheckResult {
    data class Available(val info: AppUpdateInfo) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data object Failed : UpdateCheckResult
}

object AppUpdateManager {
    private const val VERSION_CHECK_URL =
        "https://raw.githubusercontent.com/ducmanh-jr/Continental_DM/main/releases/version.json"
    private val TRUSTED_APK_HOSTS = setOf("raw.githubusercontent.com", "github.com")
    private const val TRUSTED_REPO_PREFIX = "/ducmanh-jr/Continental_DM/"

    internal fun isTrustedApkUrl(apkUrl: String): Boolean {
        val uri = runCatching { URI(apkUrl.trim()) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase() ?: return false
        val host = uri.host?.lowercase() ?: return false
        val path = uri.path ?: return false
        return scheme == "https" && host in TRUSTED_APK_HOSTS && path.startsWith(TRUSTED_REPO_PREFIX)
    }

    internal fun computeSha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buf = ByteArray(8 * 1024)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    fun getCurrentVersionCode(context: Context): Long {
        val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                android.content.pm.PackageManager.PackageInfoFlags.of(0)
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
        return PackageInfoCompat.getLongVersionCode(pkgInfo)
    }

    suspend fun checkForUpdate(context: Context): UpdateCheckResult = withContext(Dispatchers.IO) {
        runCatching {
            val url = URL("$VERSION_CHECK_URL?t=${System.currentTimeMillis()}")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 5_000
                readTimeout = 5_000
                useCaches = false
                setRequestProperty("Cache-Control", "no-cache")
            }
            try {
                if (conn.responseCode !in 200..299) return@withContext UpdateCheckResult.Failed
                val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                val json = JSONObject(body)
                val remoteCode = json.optLong("versionCode", -1L)
                val remoteName = json.optString("versionName", "")
                val rawApkUrl = json.optString("apkUrl", "")
                val apkFile = json.optString("apkFile", "")
                val apkUrl = rawApkUrl.ifBlank {
                    if (apkFile.isNotBlank()) {
                        "https://raw.githubusercontent.com/ducmanh-jr/Continental_DM/main/releases/$apkFile"
                    } else {
                        ""
                    }
                }
                val changelog = json.optString("changelog", "")
                val sha256 = json.optString("sha256", "").trim().lowercase()
                if (remoteCode <= 0L || !isTrustedApkUrl(apkUrl)) {
                    return@withContext UpdateCheckResult.Failed
                }
                val currentCode = getCurrentVersionCode(context)
                if (remoteCode > currentCode) {
                    UpdateCheckResult.Available(
                        AppUpdateInfo(
                            versionCode = remoteCode,
                            versionName = remoteName.ifBlank { remoteCode.toString() },
                            apkUrl = apkUrl,
                            changelog = changelog,
                            sha256 = sha256
                        )
                    )
                } else {
                    UpdateCheckResult.UpToDate
                }
            } finally {
                conn.disconnect()
            }
        }.getOrElse { UpdateCheckResult.Failed }
    }

    suspend fun downloadApk(
        context: Context,
        apkUrl: String,
        expectedSha256: String = "",
        onProgress: (Int) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            if (!isTrustedApkUrl(apkUrl)) {
                error("Untrusted update URL")
            }
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val destFile = File(updatesDir, "dayspace-update.apk")
            val tempFile = File(updatesDir, "dayspace-update.apk.part")

            val conn = (URL(apkUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 30_000
                instanceFollowRedirects = true
            }
            try {
                if (conn.responseCode !in 200..299) {
                    error("HTTP ${conn.responseCode}")
                }
                val totalBytes = conn.contentLengthLong
                var downloaded = 0L
                var lastReported = -1
                conn.inputStream.use { input ->
                    tempFile.outputStream().use { output ->
                        val buffer = ByteArray(8 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0) {
                                val pct = ((downloaded * 100) / totalBytes).toInt().coerceIn(0, 100)
                                if (pct != lastReported) {
                                    lastReported = pct
                                    onProgress(pct)
                                }
                            }
                        }
                    }
                }
                if (expectedSha256.isNotBlank()) {
                    val actualSha256 = computeSha256Hex(tempFile)
                    if (!actualSha256.equals(expectedSha256.trim(), ignoreCase = true)) {
                        tempFile.delete()
                        error("APK checksum mismatch")
                    }
                }
                if (destFile.exists()) destFile.delete()
                if (!tempFile.renameTo(destFile)) {
                    tempFile.copyTo(destFile, overwrite = true)
                    tempFile.delete()
                }
                onProgress(100)
                destFile
            } finally {
                conn.disconnect()
            }
        }
    }

    /**
     * Launches the Android package installer for [apkFile], or opens Unknown App Sources
     * settings if install permission has not been granted yet.
     * Returns true if the installer was launched, false if user must grant permission first.
     */
    fun installApk(context: Context, apkFile: File): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            !context.packageManager.canRequestPackageInstalls()
        ) {
            val settingsIntent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(settingsIntent)
            return false
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(installIntent)
        return true
    }
}

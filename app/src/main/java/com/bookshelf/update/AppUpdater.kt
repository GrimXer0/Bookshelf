package com.bookshelf.update

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.bookshelf.data.remote.Network
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File

data class UpdateInfo(
    val versionName: String,
    val releaseNotes: String,
    val downloadUrl: String,
    val htmlUrl: String,
)

sealed interface UpdateCheckResult {
    data class Available(val info: UpdateInfo) : UpdateCheckResult
    data class UpToDate(val currentVersion: String) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

/**
 * Checks GitHub Releases (`GrimXer0/Bookshelf`) for a newer APK, downloads it
 * to app cache with progress reporting, and hands it to Android's package installer.
 */
object AppUpdater {
    private const val REPO_OWNER = "GrimXer0"
    private const val REPO_NAME = "Bookshelf"
    private const val LATEST_RELEASE_API =
        "https://api.github.com/repos/$REPO_OWNER/$REPO_NAME/releases/latest"

    fun currentVersionName(context: Context): String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0.0"
    }.getOrDefault("1.0.0")

    suspend fun checkForUpdate(context: Context): UpdateCheckResult = withContext(Dispatchers.IO) {
        val current = currentVersionName(context)
        runCatching {
            val request = Request.Builder()
                .url(LATEST_RELEASE_API)
                .header("Accept", "application/vnd.github+json")
                .build()
            Network.okHttpClient().newCall(request).execute().use { response ->
                if (response.code == 404) {
                    return@withContext UpdateCheckResult.UpToDate(current)
                }
                if (!response.isSuccessful) {
                    return@withContext UpdateCheckResult.Error("GitHub returned HTTP ${response.code}")
                }
                val bodyStr = response.body.string()
                val json = JsonParser.parseString(bodyStr).asJsonObject
                val tag = json.get("tag_name")?.asString?.trim().orEmpty()
                val remoteVersion = tag.removePrefix("v").removePrefix("V")
                val notes = json.get("body")?.asString?.trim().orEmpty()
                val htmlUrl = json.get("html_url")?.asString?.trim().orEmpty()
                val assets = json.getAsJsonArray("assets")
                var apkUrl: String? = null
                if (assets != null) {
                    for (el in assets) {
                        val obj = el.asJsonObject
                        val name = obj.get("name")?.asString.orEmpty()
                        if (name.endsWith(".apk", ignoreCase = true)) {
                            apkUrl = obj.get("browser_download_url")?.asString
                            break
                        }
                    }
                }
                if (remoteVersion.isNotBlank() && apkUrl != null && isNewerVersion(remoteVersion, current)) {
                    UpdateCheckResult.Available(
                        UpdateInfo(
                            versionName = remoteVersion,
                            releaseNotes = notes,
                            downloadUrl = apkUrl,
                            htmlUrl = htmlUrl,
                        ),
                    )
                } else {
                    UpdateCheckResult.UpToDate(current)
                }
            }
        }.getOrElse { err ->
            UpdateCheckResult.Error(err.message ?: "Could not check for updates")
        }
    }

    /** Downloads the APK into cache/updates/ and launches the Android installer. */
    suspend fun downloadAndInstall(
        context: Context,
        downloadUrl: String,
        onProgress: (Float) -> Unit,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.cacheDir, "updates").apply { mkdirs() }
            val apkFile = File(dir, "bookshelf-update.apk")
            val request = Request.Builder().url(downloadUrl).build()
            Network.okHttpClient().newCall(request).execute().use { response ->
                if (!response.isSuccessful) error("Download failed (HTTP ${response.code})")
                val body = response.body
                val totalBytes = body.contentLength()
                body.byteStream().use { input ->
                    apkFile.outputStream().use { output ->
                        val buffer = ByteArray(16 * 1024)
                        var downloaded = 0L
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (totalBytes > 0L) {
                                onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                    }
                }
            }
            onProgress(1f)
            withContext(Dispatchers.Main) {
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    apkFile,
                )
                val intent = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/vnd.android.package-archive")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }
    }

    /** Compares dotted semantic versions like `1.2.0` > `1.0.9`. */
    internal fun isNewerVersion(remote: String, current: String): Boolean {
        val rParts = remote.split(".").map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        val cParts = current.split(".").map { it.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }
        val len = maxOf(rParts.size, cParts.size)
        for (i in 0 until len) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r != c) return r > c
        }
        return false
    }
}

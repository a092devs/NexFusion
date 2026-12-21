package io.github.a092devs.nexfusion.updates

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import io.github.a092devs.nexfusion.core.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

sealed interface UpdateDownloadState {
    data object Idle : UpdateDownloadState
    data class Downloading(val progress: Float, val bytesDownloaded: Long, val totalBytes: Long) : UpdateDownloadState
    data class ReadyToInstall(val apkFile: File) : UpdateDownloadState
    data class Error(val message: String) : UpdateDownloadState
}

object AppInstaller {

    private const val BUFFER_SIZE = 8192

    /**
     * Downloads an APK from [apkUrl] to the app's cache directory without relying on an external browser.
     * Reports progress via [onProgress].
     */
    suspend fun downloadApk(
        context: Context,
        tag: String,
        apkUrl: String,
        onProgress: (UpdateDownloadState) -> Unit,
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
            val cleanTag = tag.replace(Regex("[^a-zA-Z0-9.-]"), "_")
            val targetFile = File(updatesDir, "NexFusion-$cleanTag.apk")

            // Purge any stale update APKs or leftover temporary download chunks
            updatesDir.listFiles()?.forEach { file ->
                if (file.name.endsWith(".tmp") || (file.name.endsWith(".apk") && file.name != targetFile.name)) {
                    file.delete()
                }
            }

            onProgress(UpdateDownloadState.Downloading(0f, 0L, -1L))

            var connection: HttpURLConnection? = null
            try {
                var currentUrl = apkUrl
                io.github.a092devs.nexfusion.manager.SourceClient.requireHttps(currentUrl)
                var redirects = 0
                while (redirects < 5) {
                    val url = URL(currentUrl)
                    val conn = url.openConnection() as HttpURLConnection
                    conn.instanceFollowRedirects = false
                    conn.connectTimeout = 15000
                    conn.readTimeout = 30000
                    conn.setRequestProperty("User-Agent", "NexFusion-Updater")

                    val code = conn.responseCode
                    if (code in 300..399) {
                        val location = conn.getHeaderField("Location") ?: break
                        conn.disconnect()
                        currentUrl = java.net.URI(currentUrl).resolve(location).toString()
                        io.github.a092devs.nexfusion.manager.SourceClient.requireHttps(currentUrl)
                        redirects++
                        continue
                    }
                    connection = conn
                    break
                }

                val conn = connection ?: error("Failed to establish download connection")
                if (conn.responseCode !in 200..299) {
                    error("Server responded with HTTP ${conn.responseCode}")
                }

                val totalLength = conn.contentLengthLong
                if (totalLength > io.github.a092devs.nexfusion.manager.SourceClient.MAX_BUNDLE_BYTES) {
                    error("Update APK exceeds maximum allowed size")
                }
                val tempFile = File.createTempFile("update_", ".tmp", updatesDir)

                conn.inputStream.use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(BUFFER_SIZE)
                        var bytesRead: Int
                        var downloaded = 0L

                        while (input.read(buffer).also { bytesRead = it } != -1) {
                            downloaded += bytesRead
                            if (downloaded > io.github.a092devs.nexfusion.manager.SourceClient.MAX_BUNDLE_BYTES) {
                                error("Update APK exceeded maximum allowed size")
                            }
                            output.write(buffer, 0, bytesRead)
                            val progress = if (totalLength > 0) {
                                (downloaded.toFloat() / totalLength.toFloat()).coerceIn(0f, 1f)
                            } else {
                                -1f
                            }
                            onProgress(UpdateDownloadState.Downloading(progress, downloaded, totalLength))
                        }
                    }
                }

                verifyUpdateSignature(context, tempFile)

                if (targetFile.exists()) targetFile.delete()
                if (!tempFile.renameTo(targetFile)) {
                    tempFile.copyTo(targetFile, overwrite = true)
                    tempFile.delete()
                }

                onProgress(UpdateDownloadState.ReadyToInstall(targetFile))
                targetFile
            } catch (e: Exception) {
                onProgress(UpdateDownloadState.Error(e.message ?: context.getString(R.string.error_download_failed)))
                throw e
            } finally {
                connection?.disconnect()
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun verifyUpdateSignature(context: Context, apkFile: File) {
        val pm = context.packageManager
        val flags = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            android.content.pm.PackageManager.GET_SIGNATURES
        }
        val currentInfo = pm.getPackageInfo(context.packageName, flags)
        val updateInfo = pm.getPackageArchiveInfo(apkFile.path, flags)
            ?: run {
                apkFile.delete()
                error("Downloaded update is not a valid APK")
            }
        if (updateInfo.packageName != context.packageName) {
            apkFile.delete()
            error("Update package ID mismatch: ${updateInfo.packageName}")
        }
        val currentSigner = io.github.a092devs.nexfusion.core.BundleManifest.extractSigningCertSha256(currentInfo)
        val updateSigner = io.github.a092devs.nexfusion.core.BundleManifest.extractSigningCertSha256(updateInfo)
        if (currentSigner.isNotEmpty() && !currentSigner.equals(updateSigner, ignoreCase = true)) {
            apkFile.delete()
            throw SecurityException("Update APK signature does not match the installed app")
        }
    }

    /**
     * Launches Android's native package installer via FileProvider to install the downloaded APK.
     */
    fun installApk(context: Context, apkFile: File): Result<Unit> = runCatching {
        require(apkFile.exists() && apkFile.length() > 0) { "Target APK file does not exist or is empty" }

        val authority = "${context.packageName}.fileprovider"
        val contentUri = FileProvider.getUriForFile(context, authority, apkFile)

        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        context.startActivity(installIntent)
    }
}


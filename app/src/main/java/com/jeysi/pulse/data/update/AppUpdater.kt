package com.jeysi.pulse.data.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicLong

data class DownloadProgressInfo(
    val downloadedBytes: Long,
    val totalBytes: Long,
    val speedBytesPerSec: Long
) {
    val progress: Float = if (totalBytes > 0) (downloadedBytes.toFloat() / totalBytes).coerceIn(0f, 1f) else -1f

    val formattedProgressText: String
        get() {
            if (totalBytes <= 0) return "Downloading..."
            val downloadedMb = downloadedBytes.toDouble() / (1024.0 * 1024.0)
            val totalMb = totalBytes.toDouble() / (1024.0 * 1024.0)
            val speedMb = speedBytesPerSec.toDouble() / (1024.0 * 1024.0)

            return if (speedBytesPerSec > 0) {
                String.format(java.util.Locale.US, "%.1f MB / %.1f MB • %.1f MB/s", downloadedMb, totalMb, speedMb)
            } else {
                String.format(java.util.Locale.US, "%.1f MB / %.1f MB", downloadedMb, totalMb)
            }
        }
}

object AppUpdater {

    private data class UrlInfo(
        val finalUrl: String,
        val contentLength: Long,
        val supportsRanges: Boolean
    )

    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        onProgress: (DownloadProgressInfo) -> Unit
    ): Result<File> = withContext(Dispatchers.IO) {
        val updatesDir = File(context.cacheDir, "updates")
        if (!updatesDir.exists()) {
            updatesDir.mkdirs()
        }
        val apkFile = File(updatesDir, "pulse-update.apk")
        if (apkFile.exists()) {
            apkFile.delete()
        }

        try {
            val urlInfo = resolveUrlInfo(downloadUrl)

            if (urlInfo.supportsRanges && urlInfo.contentLength > 1_000_000L) {
                val parallelResult = runCatching {
                    downloadParallel(urlInfo, apkFile, onProgress)
                }
                if (parallelResult.isSuccess && apkFile.exists() && apkFile.length() == urlInfo.contentLength) {
                    return@withContext Result.success(apkFile)
                }
            }

            // Fallback to single-stream download with 64KB buffer
            downloadSingleStream(urlInfo.finalUrl.ifBlank { downloadUrl }, urlInfo.contentLength, apkFile, onProgress)
            if (apkFile.exists() && apkFile.length() > 0L) {
                Result.success(apkFile)
            } else {
                Result.failure(Exception("Downloaded APK is empty"))
            }
        } catch (e: CancellationException) {
            if (apkFile.exists()) apkFile.delete()
            throw e
        } catch (e: Exception) {
            if (apkFile.exists()) apkFile.delete()
            Result.failure(e)
        }
    }

    private fun resolveUrlInfo(initialUrl: String): UrlInfo {
        var currentUrl = initialUrl
        var redirects = 0
        var supportsRanges = false
        var contentLength = -1L

        while (redirects < 5) {
            val url = URL(currentUrl)
            val conn = (url.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15000
                readTimeout = 15000
                setRequestProperty("User-Agent", "PULSE-Android-App")
                setRequestProperty("Range", "bytes=0-0")
            }

            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_MOVED_PERM ||
                code == HttpURLConnection.HTTP_MOVED_TEMP ||
                code == HttpURLConnection.HTTP_SEE_OTHER ||
                code == 307 || code == 308
            ) {
                val location = conn.getHeaderField("Location")
                conn.disconnect()
                if (location.isNullOrBlank()) break
                currentUrl = location
                redirects++
            } else {
                if (code == HttpURLConnection.HTTP_PARTIAL) {
                    supportsRanges = true
                    val contentRange = conn.getHeaderField("Content-Range")
                    if (!contentRange.isNullOrBlank() && contentRange.contains("/")) {
                        val totalStr = contentRange.substringAfter("/")
                        contentLength = totalStr.toLongOrNull() ?: -1L
                    }
                } else if (code == HttpURLConnection.HTTP_OK) {
                    val acceptRanges = conn.getHeaderField("Accept-Ranges")
                    supportsRanges = acceptRanges?.equals("bytes", ignoreCase = true) == true
                    contentLength = conn.contentLengthLong.let { if (it > 0) it else conn.contentLength.toLong() }
                }
                conn.disconnect()
                break
            }
        }

        return UrlInfo(
            finalUrl = currentUrl,
            contentLength = contentLength,
            supportsRanges = supportsRanges
        )
    }

    private suspend fun downloadParallel(
        urlInfo: UrlInfo,
        apkFile: File,
        onProgress: (DownloadProgressInfo) -> Unit
    ) = coroutineScope {
        val totalBytes = urlInfo.contentLength
        val numChunks = 4
        val chunkSize = totalBytes / numChunks

        RandomAccessFile(apkFile, "rw").use { raf ->
            raf.setLength(totalBytes)
        }

        val totalDownloaded = AtomicLong(0L)
        var speedBytesPerSec = 0L

        val progressJob = launch {
            var prevTime = System.currentTimeMillis()
            var prevBytes = 0L
            while (isActive) {
                delay(150)
                val now = System.currentTimeMillis()
                val currentBytes = totalDownloaded.get()
                val timeDelta = now - prevTime
                if (timeDelta > 0) {
                    val bytesDelta = currentBytes - prevBytes
                    val speed = (bytesDelta * 1000L) / timeDelta
                    if (speed >= 0) {
                        speedBytesPerSec = speed
                    }
                    prevTime = now
                    prevBytes = currentBytes
                }
                onProgress(
                    DownloadProgressInfo(
                        downloadedBytes = currentBytes,
                        totalBytes = totalBytes,
                        speedBytesPerSec = speedBytesPerSec
                    )
                )
            }
        }

        try {
            val deferreds = (0 until numChunks).map { index ->
                val startByte = index * chunkSize
                val endByte = if (index == numChunks - 1) totalBytes - 1 else (index + 1) * chunkSize - 1

                async(Dispatchers.IO) {
                    downloadChunk(urlInfo.finalUrl, startByte, endByte, apkFile, totalDownloaded)
                }
            }

            deferreds.forEach { it.await() }
        } finally {
            progressJob.cancel()
        }

        onProgress(
            DownloadProgressInfo(
                downloadedBytes = totalBytes,
                totalBytes = totalBytes,
                speedBytesPerSec = 0L
            )
        )
    }

    private fun downloadChunk(
        urlStr: String,
        startByte: Long,
        endByte: Long,
        apkFile: File,
        totalDownloaded: AtomicLong
    ) {
        val url = URL(urlStr)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 15000
            readTimeout = 30000
            setRequestProperty("User-Agent", "PULSE-Android-App")
            setRequestProperty("Range", "bytes=$startByte-$endByte")
        }

        val status = conn.responseCode
        if (status != HttpURLConnection.HTTP_PARTIAL) {
            conn.disconnect()
            throw IllegalStateException("Chunk download failed with status $status")
        }

        RandomAccessFile(apkFile, "rw").use { raf ->
            raf.seek(startByte)
            conn.inputStream.use { inputStream ->
                val buffer = ByteArray(64 * 1024)
                var bytesRead: Int
                while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                    raf.write(buffer, 0, bytesRead)
                    totalDownloaded.addAndGet(bytesRead.toLong())
                }
            }
        }
        conn.disconnect()
    }

    private suspend fun downloadSingleStream(
        urlStr: String,
        contentLength: Long,
        apkFile: File,
        onProgress: (DownloadProgressInfo) -> Unit
    ) = coroutineScope {
        var currentUrl = urlStr
        var conn: HttpURLConnection? = null
        var redirects = 0

        while (redirects < 5) {
            val url = URL(currentUrl)
            conn = (url.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = 15000
                readTimeout = 30000
                setRequestProperty("User-Agent", "PULSE-Android-App")
            }

            val status = conn.responseCode
            if (status == HttpURLConnection.HTTP_MOVED_PERM ||
                status == HttpURLConnection.HTTP_MOVED_TEMP ||
                status == HttpURLConnection.HTTP_SEE_OTHER ||
                status == 307 || status == 308
            ) {
                currentUrl = conn.getHeaderField("Location") ?: break
                conn.disconnect()
                redirects++
            } else {
                break
            }
        }

        val finalConn = conn ?: throw IllegalStateException("Failed to connect")
        if (finalConn.responseCode != HttpURLConnection.HTTP_OK) {
            finalConn.disconnect()
            throw IllegalStateException("HTTP error code ${finalConn.responseCode}")
        }

        val total = if (contentLength > 0) contentLength else finalConn.contentLengthLong.let { if (it > 0) it else finalConn.contentLength.toLong() }
        val totalDownloaded = AtomicLong(0L)
        var speedBytesPerSec = 0L

        val progressJob = launch {
            var prevTime = System.currentTimeMillis()
            var prevBytes = 0L
            while (isActive) {
                delay(150)
                val now = System.currentTimeMillis()
                val currentBytes = totalDownloaded.get()
                val timeDelta = now - prevTime
                if (timeDelta > 0) {
                    val bytesDelta = currentBytes - prevBytes
                    val speed = (bytesDelta * 1000L) / timeDelta
                    if (speed >= 0) {
                        speedBytesPerSec = speed
                    }
                    prevTime = now
                    prevBytes = currentBytes
                }
                onProgress(
                    DownloadProgressInfo(
                        downloadedBytes = currentBytes,
                        totalBytes = total,
                        speedBytesPerSec = speedBytesPerSec
                    )
                )
            }
        }

        try {
            BufferedInputStream(finalConn.inputStream, 64 * 1024).use { input ->
                BufferedOutputStream(FileOutputStream(apkFile), 64 * 1024).use { output ->
                    val buffer = ByteArray(64 * 1024)
                    var bytesRead: Int
                    while (input.read(buffer).also { bytesRead = it } != -1) {
                        currentCoroutineContext().ensureActive()
                        output.write(buffer, 0, bytesRead)
                        totalDownloaded.addAndGet(bytesRead.toLong())
                    }
                }
            }
        } finally {
            progressJob.cancel()
            finalConn.disconnect()
        }

        onProgress(
            DownloadProgressInfo(
                downloadedBytes = totalDownloaded.get(),
                totalBytes = if (total > 0) total else totalDownloaded.get(),
                speedBytesPerSec = 0L
            )
        )
    }

    fun canInstallApks(context: Context): Boolean {
        return context.packageManager.canRequestPackageInstalls()
    }

    fun createManageUnknownAppSourcesIntent(context: Context): Intent {
        return Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        )
    }

    fun installApk(context: Context, apkFile: File) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK
        }
        context.startActivity(intent)
    }
}

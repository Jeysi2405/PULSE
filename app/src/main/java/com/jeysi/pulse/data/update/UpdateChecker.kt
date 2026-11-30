package com.jeysi.pulse.data.update

import com.jeysi.pulse.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

data class UpdateInfo(
    val isUpdateAvailable: Boolean,
    val latestVersion: String,
    val releaseUrl: String,
    val apkDownloadUrl: String? = null,
    val releaseNotes: String? = null
)

object UpdateChecker {
    private const val GITHUB_RELEASES_API_URL = "https://api.github.com/repos/Jeysi2405/PULSE/releases/latest"

    suspend fun checkForUpdate(): UpdateInfo = withContext(Dispatchers.IO) {
        try {
            val url = URL(GITHUB_RELEASES_API_URL)
            val connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("User-Agent", "PULSE-Android-App")
                setRequestProperty("Accept", "application/vnd.github.v3+json")
            }

            if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                val responseText = connection.inputStream.use { stream ->
                    BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
                }
                connection.disconnect()

                val json = JSONObject(responseText)
                val tagName = json.optString("tag_name", "").removePrefix("v").trim()
                val htmlUrl = json.optString("html_url", "https://github.com/Jeysi2405/PULSE/releases")
                val releaseNotes = json.optString("body", "").trim().takeIf { it.isNotEmpty() }

                var apkDownloadUrl: String? = null
                val assets = json.optJSONArray("assets")
                if (assets != null) {
                    for (i in 0 until assets.length()) {
                        val asset = assets.optJSONObject(i) ?: continue
                        val assetName = asset.optString("name", "")
                        if (assetName.endsWith(".apk", ignoreCase = true)) {
                            val downloadUrl = asset.optString("browser_download_url", "")
                            if (downloadUrl.isNotBlank()) {
                                apkDownloadUrl = downloadUrl
                                break
                            }
                        }
                    }
                }

                val currentVersion = BuildConfig.VERSION_NAME.removePrefix("v").trim()
                val isNewer = isVersionNewer(tagName, currentVersion)

                UpdateInfo(
                    isUpdateAvailable = isNewer,
                    latestVersion = tagName,
                    releaseUrl = htmlUrl,
                    apkDownloadUrl = apkDownloadUrl,
                    releaseNotes = releaseNotes
                )
            } else {
                connection.disconnect()
                UpdateInfo(false, BuildConfig.VERSION_NAME, "https://github.com/Jeysi2405/PULSE/releases")
            }
        } catch (_: Exception) {
            UpdateInfo(false, BuildConfig.VERSION_NAME, "https://github.com/Jeysi2405/PULSE/releases")
        }
    }

    internal fun isVersionNewer(latest: String, current: String): Boolean {
        val cleanLatest = latest.trim().removePrefix("v").removePrefix("V")
            .substringBefore("-").substringBefore("+")
        val cleanCurrent = current.trim().removePrefix("v").removePrefix("V")
            .substringBefore("-").substringBefore("+")
        if (cleanLatest.isBlank() || cleanCurrent.isBlank()) return false
        val latestParts = cleanLatest.split(".").mapNotNull { it.toIntOrNull() }
        val currentParts = cleanCurrent.split(".").mapNotNull { it.toIntOrNull() }
        if (latestParts.isEmpty() || currentParts.isEmpty()) return false

        val length = maxOf(latestParts.size, currentParts.size)
        for (i in 0 until length) {
            val l = latestParts.getOrElse(i) { 0 }
            val c = currentParts.getOrElse(i) { 0 }
            if (l > c) return true
            if (l < c) return false
        }
        return false
    }
}

package com.example.update

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

sealed class UpdateCheckResult {
    data class UpdateAvailable(
        val versionName: String,
        val downloadUrl: String
    ) : UpdateCheckResult()

    data object UpToDate : UpdateCheckResult()
    data object NotConfigured : UpdateCheckResult()
    data class Error(val message: String) : UpdateCheckResult()
}

object UpdateChecker {
    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 10_000

    val isConfigured: Boolean
        get() = BuildConfig.GITHUB_REPO.isNotBlank()

    suspend fun checkLatestRelease(
        repo: String = BuildConfig.GITHUB_REPO,
        currentVersion: String = BuildConfig.VERSION_NAME
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        if (repo.isBlank()) {
            return@withContext UpdateCheckResult.NotConfigured
        }

        var connection: HttpURLConnection? = null
        try {
            val url = URL("https://api.github.com/repos/${repo.trim()}/releases/latest")
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Recorder-UpdateChecker")
            }

            val code = connection.responseCode
            if (code !in 200..299) {
                return@withContext UpdateCheckResult.Error("HTTP $code")
            }

            val body = BufferedReader(InputStreamReader(connection.inputStream)).use { it.readText() }
            val json = JSONObject(body)
            val rawTag = json.optString("tag_name", "").trim()
            val remoteVersion = rawTag.removePrefix("v").removePrefix("V")
            if (remoteVersion.isBlank()) {
                return@withContext UpdateCheckResult.UpToDate
            }

            var apkUrl = ""
            val assets = json.optJSONArray("assets")
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val asset = assets.optJSONObject(i) ?: continue
                    val name = asset.optString("name", "")
                    val downloadUrl = asset.optString("browser_download_url", "")
                    if (name.endsWith(".apk", ignoreCase = true) && downloadUrl.isNotBlank()) {
                        apkUrl = downloadUrl
                        break
                    }
                }
            }

            if (apkUrl.isBlank()) {
                return@withContext UpdateCheckResult.UpToDate
            }

            if (isNewerVersion(remoteVersion, currentVersion)) {
                UpdateCheckResult.UpdateAvailable(
                    versionName = remoteVersion,
                    downloadUrl = apkUrl
                )
            } else {
                UpdateCheckResult.UpToDate
            }
        } catch (e: Exception) {
            UpdateCheckResult.Error(e.message ?: "Unable to check for updates")
        } finally {
            connection?.disconnect()
        }
    }

    internal fun isNewerVersion(remote: String, current: String): Boolean {
        val r = parseSemver(remote) ?: return false
        val c = parseSemver(current) ?: return false
        for (i in 0..2) {
            if (r[i] != c[i]) return r[i] > c[i]
        }
        return false
    }

    private fun parseSemver(version: String): IntArray? {
        val cleaned = version.trim().removePrefix("v").removePrefix("V").substringBefore("-")
        val parts = cleaned.split(".")
        if (parts.isEmpty() || parts.size > 3) return null
        val nums = IntArray(3)
        for (i in parts.indices) {
            nums[i] = parts[i].toIntOrNull() ?: return null
        }
        return nums
    }
}

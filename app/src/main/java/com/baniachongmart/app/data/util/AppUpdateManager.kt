package com.baniachongmart.app.data.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.baniachongmart.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.regex.Pattern

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val title: String,
    val releaseNotes: String,
    val forceUpdate: Boolean = false
)

object AppUpdateManager {

    private const val GITHUB_LATEST_RELEASE_URL =
        "https://github.com/MAHSHARY/baniachongmart-app/releases/latest"
    private const val GITHUB_FALLBACK_APK_URL =
        "https://github.com/MAHSHARY/baniachongmart-app/releases/latest/download/BaniachongMart.apk"

    private val _updateState = MutableStateFlow<AppUpdateInfo?>(null)
    val updateState: StateFlow<AppUpdateInfo?> = _updateState.asStateFlow()

    private val UPDATE_CHECK_URLS = listOf(
        "https://raw.githubusercontent.com/MAHSHARY/baniachongmart-app/main/app-update.json",
        "https://baniachongmart.com/app-update.json"
    )

    /**
     * Checks GitHub & remote server for available APK updates.
     * Falls back to GitHub Releases tag inspection if app-update.json is unavailable.
     */
    suspend fun checkForUpdates(
        currentVersionCode: Int,
        currentVersionName: String = ""
    ): AppUpdateInfo? = withContext(Dispatchers.IO) {
        if (!BuildConfig.ENABLE_EXTERNAL_UPDATE) return@withContext null

        // 1. Check structured app-update.json sources first (GitHub raw + website)
        for (urlStr in UPDATE_CHECK_URLS) {
            try {
                val url = URL(urlStr)
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 5000
                    readTimeout = 5000
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("Cache-Control", "no-cache")
                    setRequestProperty("User-Agent", "BaniachongMartApp/1.3")
                }

                if (conn.responseCode == 200) {
                    val response = conn.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(response)
                    val remoteVersionCode = json.optInt("versionCode", 0)
                    val remoteVersionName = json.optString("versionName", "")
                    val apkUrl = json.optString("apkUrl", GITHUB_FALLBACK_APK_URL)
                    val title = json.optString("title", "নতুন আপডেট উপলব্ধ!")
                    val releaseNotes = json.optString(
                        "releaseNotes",
                        "• নতুন সংস্করণ উপলব্ধ\n• পারফরম্যান্স উন্নতি ও বাগ ফিক্স"
                    )
                    val forceUpdate = json.optBoolean("forceUpdate", false)

                    if (remoteVersionCode > currentVersionCode) {
                        val info = AppUpdateInfo(
                            versionCode = remoteVersionCode,
                            versionName = remoteVersionName,
                            apkUrl = apkUrl,
                            title = title,
                            releaseNotes = releaseNotes,
                            forceUpdate = forceUpdate
                        )
                        _updateState.value = info
                        return@withContext info
                    }
                }
            } catch (_: Exception) {
                // Try next source
            }
        }

        // 2. Fallback: Check GitHub Releases latest tag directly (works even without app-update.json)
        if (currentVersionName.isNotBlank()) {
            val releaseInfo = checkGitHubLatestRelease(currentVersionCode, currentVersionName)
            if (releaseInfo != null) {
                _updateState.value = releaseInfo
                return@withContext releaseInfo
            }
        }

        return@withContext null
    }

    private fun checkGitHubLatestRelease(
        currentVersionCode: Int,
        currentVersionName: String
    ): AppUpdateInfo? {
        return try {
            val conn = (URL(GITHUB_LATEST_RELEASE_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 6000
                readTimeout = 6000
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android; BaniachongMartApp)")
            }
            if (conn.responseCode !in 200..299) return null

            // Consume stream cleanly before inspecting final redirected URL
            conn.inputStream.bufferedReader().use { it.readText() }
            val finalUrl = conn.url.toString()
            val tagMatcher = Pattern.compile("""/releases/tag/([^/?#]+)""").matcher(finalUrl)
            if (!tagMatcher.find()) return null

            val tag = tagMatcher.group(1)?.trim() ?: return null
            val remoteVersion = tag.removePrefix("v").removePrefix("V").trim()
            if (!isNewerVersion(remoteVersion, currentVersionName)) return null

            val apkUrl = resolveReleaseApkUrl(tag) ?: GITHUB_FALLBACK_APK_URL
            AppUpdateInfo(
                versionCode = currentVersionCode + 1,
                versionName = remoteVersion,
                apkUrl = apkUrl,
                title = "নতুন আপডেট (v$remoteVersion) উপলব্ধ!",
                releaseNotes = "• বানিয়াচং মার্ট অ্যাপের নতুন সংস্করণ v$remoteVersion প্রকাশিত হয়েছে\n• উন্নত পারফরম্যান্স, নতুন ফিচার ও বাগ ফিক্স",
                forceUpdate = false
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveReleaseApkUrl(tag: String): String? {
        return try {
            val assetsUrl = "https://github.com/MAHSHARY/baniachongmart-app/releases/expanded_assets/$tag"
            val conn = (URL(assetsUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android; BaniachongMartApp)")
            }
            if (conn.responseCode != 200) return null
            val html = conn.inputStream.bufferedReader().use { it.readText() }
            val m = Pattern.compile("""href=["'](/MAHSHARY/baniachongmart-app/releases/download/[^"']+\.apk)["']""").matcher(html)
            var firstApk: String? = null
            while (m.find()) {
                val path = m.group(1) ?: continue
                if (!path.contains("OfficialKey", ignoreCase = true)) {
                    return "https://github.com$path"
                }
                if (firstApk == null) firstApk = "https://github.com$path"
            }
            firstApk
        } catch (_: Exception) {
            null
        }
    }

    internal fun isNewerVersion(remote: String, local: String): Boolean {
        val normRemote = remote.replace(Regex("[,_\\-]"), ".")
        val normLocal = local.replace(Regex("[,_\\-]"), ".")
        val remoteParts = normRemote.split(".").filter { it.isNotBlank() }.map { it.replace(Regex("[^0-9]"), "").toIntOrNull() ?: 0 }
        val localParts = normLocal.split(".").filter { it.isNotBlank() }.map { it.replace(Regex("[^0-9]"), "").toIntOrNull() ?: 0 }
        val maxLen = maxOf(remoteParts.size, localParts.size)
        for (i in 0 until maxLen) {
            val r = remoteParts.getOrElse(i) { 0 }
            val l = localParts.getOrElse(i) { 0 }
            if (r > l) return true
            if (r < l) return false
        }
        return false
    }

    fun dismissUpdate() {
        _updateState.value = null
    }

    /**
     * Opens direct download/install URL for the new APK
     */
    fun startUpdateDownload(context: Context, apkUrl: String) {
        if (!BuildConfig.ENABLE_EXTERNAL_UPDATE) return
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(apkUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}

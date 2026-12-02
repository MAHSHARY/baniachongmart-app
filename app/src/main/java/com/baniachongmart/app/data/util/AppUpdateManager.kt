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

data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val title: String,
    val releaseNotes: String,
    val forceUpdate: Boolean = false
)

object AppUpdateManager {

    private val _updateState = MutableStateFlow<AppUpdateInfo?>(null)
    val updateState: StateFlow<AppUpdateInfo?> = _updateState.asStateFlow()

    private val UPDATE_CHECK_URLS = listOf(
        "https://baniachongmart.com/app-update.json",
        "https://baniachongmart.com/wp-content/uploads/app-update.json"
    )

    /**
     * Checks remote server for available APK updates.
     * Compares remote versionCode against current local app versionCode.
     */
    suspend fun checkForUpdates(currentVersionCode: Int): AppUpdateInfo? = withContext(Dispatchers.IO) {
        if (!BuildConfig.ENABLE_EXTERNAL_UPDATE) return@withContext null
        for (urlStr in UPDATE_CHECK_URLS) {
            try {
                val url = URL(urlStr)
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 5000
                    readTimeout = 5000
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "BaniachongMartApp/1.1")
                }

                if (conn.responseCode == 200) {
                    val response = conn.inputStream.bufferedReader().use { it.readText() }
                    val json = JSONObject(response)
                    val remoteVersionCode = json.optInt("versionCode", 0)
                    val remoteVersionName = json.optString("versionName", "")
                    val apkUrl = json.optString("apkUrl", "https://baniachongmart.com/BaniachongMart.apk")
                    val title = json.optString("title", "নতুন আপডেট উপলব্ধ!")
                    val releaseNotes = json.optString(
                        "releaseNotes",
                        "• নতুন আকর্ষণীয় ব্যানার ও লোগো কালার থিম\n• বড়বাজার ডেলিভারি চার্জ আপডেট (৪০৳ / ৫০৳)\n• পারফরম্যান্স উন্নতি ও বাগ ফিক্স"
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
            } catch (e: Exception) {
                // Ignore and try next endpoint or fail gracefully
            }
        }
        return@withContext null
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

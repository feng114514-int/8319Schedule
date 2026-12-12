package com.example.a8319schedule.data

import android.content.Context
import com.example.a8319schedule.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.time.LocalDate
import java.util.concurrent.TimeUnit

data class AppUpdateInfo(
    val version: String,
    val notes: String,
    val pageUrl: String?,
    val apkUrl: String?,
    val publishedAt: String? = null
)

object UpdateManager {

    private const val GITEE_OWNER = "feng114514-int"
    private const val GITEE_REPO = "8319Schedule"
    private const val GITHUB_OWNER = "feng114514-int"
    private const val GITHUB_REPO = "8319Schedule"

    private const val PREFS_NAME = "update_check"
    private const val KEY_LAST_CHECK = "last_check_day"

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val _availableUpdate = MutableStateFlow<AppUpdateInfo?>(null)
    val availableUpdate: StateFlow<AppUpdateInfo?> = _availableUpdate.asStateFlow()

    suspend fun checkLatest(context: Context): Result<AppUpdateInfo> =
        withContext(Dispatchers.IO) {
            runCatching {
                val release = fetchLatestRelease()
                if (isNewer(release.version, AppVersion.CURRENT)) {
                    _availableUpdate.value = release
                } else {
                    _availableUpdate.value = null
                }
                context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_LAST_CHECK, LocalDate.now().toString())
                    .apply()
                release
            }
        }

    suspend fun autoCheckIfNeeded(context: Context) = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getString(KEY_LAST_CHECK, null) == LocalDate.now().toString()) return@withContext
        runCatching { checkLatest(context) }
    }

    fun isNewer(remoteVersion: String, localVersion: String = AppVersion.CURRENT): Boolean {
        val remote = versionParts(remoteVersion)
        val local = versionParts(localVersion)
        val size = maxOf(remote.size, local.size)
        for (index in 0 until size) {
            val remotePart = remote.getOrElse(index) { 0 }
            val localPart = local.getOrElse(index) { 0 }
            if (remotePart != localPart) return remotePart > localPart
        }
        return false
    }

    private suspend fun fetchLatestRelease(): AppUpdateInfo {
        val sources = listOf(
            "https://gitee.com/api/v5/repos/$GITEE_OWNER/$GITEE_REPO/releases/latest",
            "https://api.github.com/repos/$GITHUB_OWNER/$GITHUB_REPO/releases/latest"
        )
        var lastError: Throwable? = null
        for (url in sources) {
            try {
                return fetchRelease(url)
            } catch (error: Throwable) {
                lastError = error
            }
        }
        throw IOException("无法连接更新服务器", lastError)
    }

    private fun fetchRelease(url: String): AppUpdateInfo {
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "JXUST-Schedule/${AppVersion.CURRENT}")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("更新接口返回 ${response.code}")
            }
            val payload = response.body?.string().orEmpty()
            val json = JSONObject(payload)
            val version = normalizeVersion(
                json.optString("tag_name").ifBlank { json.optString("name") }
            )
            if (version.isBlank()) throw IOException("更新信息缺少版本号")

            val notes = json.optString("body")
                .ifBlank { json.optString("name") }
                .ifBlank { "暂无更新说明" }
            val pageUrl = json.optString("html_url")
                .takeIf { it.startsWith("http") }
            val apkUrl = selectApkUrl(json.optJSONArray("assets"))
            val publishedAt = json.optString("published_at")
                .ifBlank { json.optString("created_at") }
                .takeIf { it.isNotBlank() }

            return AppUpdateInfo(
                version = version,
                notes = notes,
                pageUrl = pageUrl,
                apkUrl = apkUrl,
                publishedAt = publishedAt
            )
        }
    }

    private fun selectApkUrl(assets: JSONArray?): String? {
        if (assets == null || assets.length() == 0) return null
        val candidates = buildList {
            for (index in 0 until assets.length()) {
                val asset = assets.optJSONObject(index) ?: continue
                val name = asset.optString("name")
                val url = asset.optString("browser_download_url")
                    .ifBlank { asset.optString("download_url") }
                if (url.startsWith("http")) add(name to url)
            }
        }
        val flavor = BuildConfig.FLAVOR.lowercase()
        val wanted = if ("miui" in flavor) "miui" else "standard"
        val apkCandidates = candidates.filter { it.first.endsWith(".apk", ignoreCase = true) }
        return apkCandidates.firstOrNull { it.first.contains(wanted, ignoreCase = true) }?.second
            ?: apkCandidates.firstOrNull {
                wanted == "standard" && !it.first.contains("miui", ignoreCase = true)
            }?.second
            ?: apkCandidates.firstOrNull()?.second
    }

    private fun normalizeVersion(raw: String): String = raw
        .trim()
        .substringAfterLast('/')
        .removePrefix("v")
        .substringBefore('-')
        .substringBefore('+')
        .trim()

    private fun versionParts(version: String): List<Int> = normalizeVersion(version)
        .split('.')
        .map { it.toIntOrNull() ?: 0 }
}

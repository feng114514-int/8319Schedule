package com.example.a8319schedule.data

import android.content.Context
import android.content.SharedPreferences
import android.webkit.CookieManager
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * 学习通登录态管理。
 *
 * 学习通没有 OAuth / JWT，本质是一串 cookie（_uid、_d、fid、uf 等）。
 * 这里的职责只有三件事：
 *  1. 从 WebView 的 CookieManager 汇总 cookie 并加密落盘
 *  2. 冷启动时把 cookie 写回 CookieManager，供 WebView 与 OkHttp 共用
 *  3. 判断登录态是否还在（依据 _uid）
 */
object ChaoxingAuth {

    private const val PREFS_NAME = "chaoxing_auth_secure"
    private const val KEY_COOKIE = "cookie"
    private const val KEY_UID = "uid"
    private const val KEY_LOGIN_AT = "login_at"

    /** cookie 分布在多个子域，取并集才不会丢 */
    private val HOSTS = listOf(
        "https://passport2.chaoxing.com",
        "https://i.chaoxing.com",
        "https://mooc1.chaoxing.com",
        "https://mooc1-api.chaoxing.com",
        "https://mooc2-ans.chaoxing.com",
        "https://mobilelearn.chaoxing.com"
    )

    @Volatile
    private var cachedPrefs: SharedPreferences? = null

    private fun prefs(context: Context): SharedPreferences {
        cachedPrefs?.let { return it }
        return synchronized(this) {
            cachedPrefs ?: createPrefs(context.applicationContext).also { cachedPrefs = it }
        }
    }

    private fun createPrefs(appContext: Context): SharedPreferences {
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        return EncryptedSharedPreferences.create(
            appContext,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    /** 汇总所有 chaoxing 域下的 cookie，按名字去重后拼成 "k=v; k2=v2" */
    fun dumpCookies(): String {
        val cm = CookieManager.getInstance()
        val pairs = LinkedHashMap<String, String>()
        HOSTS.forEach { host ->
            val raw = runCatching { cm.getCookie(host) }.getOrNull() ?: return@forEach
            raw.split(";").forEach { part ->
                val t = part.trim()
                if (t.isEmpty()) return@forEach
                val idx = t.indexOf('=')
                if (idx <= 0) return@forEach
                pairs[t.substring(0, idx)] = t.substring(idx + 1)
            }
        }
        return pairs.entries.joinToString("; ") { "${it.key}=${it.value}" }
    }

    /** 从 cookie 串里取 _uid，拿到即视为已登录 */
    fun extractUid(cookie: String): String? {
        cookie.split(";").forEach { part ->
            val t = part.trim()
            if (t.startsWith("_uid=")) {
                val v = t.removePrefix("_uid=").trim()
                if (v.isNotEmpty() && v != "0" && v != "-1") return v
            }
        }
        return null
    }

    /** 登录成功后调用：flush 让 cookie 真正落盘，再加密保存 */
    fun save(context: Context): Boolean {
        val cm = CookieManager.getInstance()
        runCatching { cm.flush() }
        val cookie = dumpCookies()
        val uid = extractUid(cookie) ?: return false
        prefs(context).edit {
            putString(KEY_COOKIE, cookie)
            putString(KEY_UID, uid)
            putLong(KEY_LOGIN_AT, System.currentTimeMillis())
        }
        return true
    }

    fun isLoggedIn(context: Context): Boolean =
        !prefs(context).getString(KEY_UID, null).isNullOrEmpty()

    fun uid(context: Context): String? = prefs(context).getString(KEY_UID, null)

    /** 真实姓名，从个人空间页提取后缓存 */
    fun realName(context: Context): String? = prefs(context).getString("real_name", null)

    fun saveRealName(context: Context, name: String) {
        prefs(context).edit().putString("real_name", name).apply()
    }

    /** 头像地址：按 uid 拼，规则来自个人空间页的 img.icon-head */
    fun avatarUrl(context: Context): String? =
        uid(context)?.takeIf { it.isNotBlank() }?.let { "https://photo.chaoxing.com/p/${it}_80" }

    fun loginAt(context: Context): Long = prefs(context).getLong(KEY_LOGIN_AT, 0L)

    /**
     * 冷启动把已存 cookie 写回 CookieManager。
     * 这一步必须在打开任何 WebView 之前做，否则 WebView 会走未登录流程。
     */
    fun restoreToCookieManager(context: Context): Boolean {
        val cookie = prefs(context).getString(KEY_COOKIE, null) ?: return false
        if (cookie.isBlank()) return false
        val cm = CookieManager.getInstance()
        cm.setAcceptCookie(true)
        cookie.split(";").forEach { part ->
            val t = part.trim()
            if (t.isEmpty()) return@forEach
            HOSTS.forEach { host ->
                runCatching { cm.setCookie(host, t) }
            }
        }
        runCatching { cm.flush() }
        return true
    }

    fun logout(context: Context) {
        // 换账号必须清掉会话缓存，否则会读到上一个人的数据
        CxCache.clear()
        runCatching {
            val cm = CookieManager.getInstance()
            cm.removeAllCookies(null)
            cm.flush()
        }
        prefs(context).edit { clear() }
    }
}

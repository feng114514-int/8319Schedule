package com.example.a8319schedule.data

import android.content.Context
import android.util.Log
import android.webkit.CookieManager
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/** 学习通课程 */
data class CxCourseItem(
    val name: String,
    val teacher: String,
    val courseId: String,
    val clazzId: String,
    val cpi: String,
    /** 课程平台标记：4=通识课(tsjy)，5=普通课程(mooc1)。空则按普通课处理 */
    val appInfo: String = ""
) {
    /** 课程学习页：含章节、任务点、作业、考试、资料入口 */
    fun studyUrl(): String =
        "https://mooc1.chaoxing.com/mooc-ans/visit/stucoursemiddle" +
            "?courseid=" + courseId +
            "&clazzid=" + clazzId +
            "&vc=1&cpi=" + cpi +
            "&ismooc2=1&v=2&t=" + System.currentTimeMillis()
}

/**
 * 学习通数据层。
 *
 * cookie 直接以 WebView 的 CookieManager 为源，登录一次两边共用，
 * 因此这里不需要再维护一套 cookie 存储。
 */
object ChaoxingService {

    private const val TAG = "CxService"

    private const val UA =
        "Mozilla/5.0 (Linux; Android 14; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/120.0.0.0 Mobile Safari/537.36"

    private const val COURSE_LIST_URL =
        "https://mooc1.chaoxing.com/mycourse/backclazzdata?view=json&rss=1"

    private val cookieJar = object : CookieJar {
        override fun loadForRequest(url: HttpUrl): List<Cookie> {
            val raw = runCatching {
                CookieManager.getInstance().getCookie(url.toString())
            }.getOrNull() ?: return emptyList()
            return raw.split(";").mapNotNull { part ->
                runCatching { Cookie.parse(url, part.trim()) }.getOrNull()
            }
        }

        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            runCatching {
                val cm = CookieManager.getInstance()
                cookies.forEach { cm.setCookie(url.toString(), it.toString()) }
            }
        }
    }

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .cookieJar(cookieJar)
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    /**
     * 拉取课程列表。
     *
     * 数据源是课程中心的 backclazzdata 接口，返回 channelList（按教学班组织），
     * 每个 channel 的 content.course.data 才是课程本体。
     */
    suspend fun fetchCourses(context: Context): List<CxCourseItem> = CxCache.get("courses") {
        fetchCoursesUncached(context)
    }

    private suspend fun fetchCoursesUncached(context: Context): List<CxCourseItem> = withContext(Dispatchers.IO) {
        if (!ChaoxingAuth.isLoggedIn(context)) {
            Log.d(TAG, "未登录，跳过课程同步")
            return@withContext emptyList()
        }

        val list = runCatching { requestCourses() }
            .onFailure { Log.w(TAG, "课程同步失败：${it.message}") }
            .getOrDefault(emptyList())

        list
    }

    /**
     * 遍历所有课程，聚合全部作业。
     *
     * task-list 一次只能拿一门课，所以这里逐课请求（每课 1~2 页），
     * 每次请求间隔 800ms 避免风控。37 门课约 1 分钟。
     */
    suspend fun syncAllWorks(
        courses: List<CxCourseItem>,
        appCookie: String
    ): List<Pair<String, CxWorkItem>> = CxCache.get("allWorks|${courses.size}") {
        syncAllWorksUncached(courses, appCookie)
    }

    private suspend fun syncAllWorksUncached(
        courses: List<CxCourseItem>,
        appCookie: String
    ): List<Pair<String, CxWorkItem>> = withContext(Dispatchers.IO) {
        val result = java.util.Collections.synchronizedList(
            mutableListOf<Pair<String, CxWorkItem>>()
        )
        val referer = "https://mooc1-api.chaoxing.com/mooc-ans/work/stu-work"
        val started = System.currentTimeMillis()

        // 并发 10：37 门课分 4 批，约 5~6 秒
        val sem = Semaphore(10)
        coroutineScope {
            courses.map { course ->
                async {
                    sem.withPermit {
                        runCatching {
                            var page = 1
                            var totalPage = 1
                            while (page <= totalPage && page <= 10) {
                                val url = "https://mooc1-api.chaoxing.com/work/task-list" +
                                    "?courseId=" + course.courseId +
                                    "&classId=" + course.clazzId +
                                    "&cpi=" + course.cpi +
                                    "&pageNum=" + page
                                val body = fetchAppApi(url, appCookie, referer) ?: break
                                val (items, tp) = ChaoxingAppWorkParser.parsePage(body)
                                totalPage = tp
                                items.forEach { result += course.name to it }
                                page++
                            }
                        }.onFailure { Log.w(TAG, "${course.name} 同步失败：${it.message}") }
                    }
                }
            }.awaitAll()
        }

        val cost = System.currentTimeMillis() - started
        Log.i(TAG, "作业聚合完成：${courses.size} 门课，共 ${result.size} 条，耗时 ${cost}ms")
        result
    }

    /**
     * 课程级 stuenc 存在 Cookie 里，键名是 "{courseId}enc"。
     * 例如 266514085enc=eacadeb8ea637537ba34ca89ccd6b52c
     */
    fun courseLevelEnc(courseId: String): String {
        val cookies = android.webkit.CookieManager.getInstance()
            .getCookie("https://mooc1.chaoxing.com").orEmpty()
        return Regex("""(?:^|;\s*)${courseId}enc=([a-f0-9]{32})""")
            .find(cookies)?.groupValues?.getOrNull(1).orEmpty()
    }

    /** 课程资料列表；传入 dataId/dataName 时进入子文件夹 */
    suspend fun fetchMaterials(
        courseId: String, classId: String, cpi: String, stuenc: String,
        dataId: String = "", dataName: String = ""
    ): List<CxMaterialItem> = CxCache.get("materials|$courseId|$dataId") {
        fetchMaterialsUncached(courseId, classId, cpi, stuenc, dataId, dataName)
    }

    private suspend fun fetchMaterialsUncached(
        courseId: String, classId: String, cpi: String, stuenc: String,
        dataId: String, dataName: String
    ): List<CxMaterialItem> = withContext(Dispatchers.IO) {
        runCatching {
            val base = "https://mooc2-ans.chaoxing.com/mooc2-ans/coursedata/stu-datalist" +
                "?courseid=$courseId&clazzid=$classId&cpi=$cpi&ut=s" +
                "&t=${System.currentTimeMillis()}&stuenc=$stuenc"
            val url = if (dataId.isBlank()) base else base +
                "&dataName=${java.net.URLEncoder.encode(dataName, "UTF-8")}" +
                "&dataId=$dataId&type=1&parent=&enc=$stuenc"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", UA)
                .header("Referer", "https://mooc2-ans.chaoxing.com/mooc2-ans/mycourse/stu")
                .build()
            val html = client.newCall(req).execute().use { it.body?.string() }
                ?: return@runCatching emptyList()
            Log.i(TAG, "资料列表 len=${html.length}")
            ChaoxingMaterialParser.parse(html)
        }.getOrDefault(emptyList())
    }

    /** 取文件预览地址：返回的 url 是带签名的官方预览页，可直接给 WebView */
    suspend fun fetchPreviewUrl(
        courseId: String, classId: String, cpi: String, dataId: String
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val url = "https://mooc2-ans.chaoxing.com/mooc2-ans/coursedata/get-preview-url" +
                "?dataId=$dataId&cpi=$cpi&clazzid=$classId&ut=s&courseid=$courseId"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", UA)
                .header("Referer", "https://mooc2-ans.chaoxing.com/mooc2-ans/coursedata/stu-datalist")
                .build()
            val body = client.newCall(req).execute().use { it.body?.string() }.orEmpty()
            Log.i(TAG, "预览响应 len=${body.length}")
            Regex(""""url"\s*:\s*"([^"]+)"""").find(body)
                ?.groupValues?.getOrNull(1)
                ?.replace("\\/", "/")
                ?.replace("\\u0026", "&")
        }.getOrNull()
    }

    /** 全局考试列表：一次拿全部课程，不需要遍历 */
    suspend fun fetchExams(): List<CxExamItem> = CxCache.get("exams") {
        fetchExamsUncached()
    }

    private suspend fun fetchExamsUncached(): List<CxExamItem> = withContext(Dispatchers.IO) {
        runCatching {
            // status=-1 才会返回全部；默认 status=1 只给未提交的
            val url = "https://mooc1-api.chaoxing.com/exam-ans/exam/test/examcode/examlist?status=-1"
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", UA)
                .header("Referer", "https://mooc1.chaoxing.com/")
                .build()
            val html = client.newCall(req).execute().use { it.body?.string() }
                ?: return@runCatching emptyList()
            Log.i(TAG, "考试列表 len=${html.length}")
            ChaoxingExamParser.parse(html)
        }.getOrDefault(emptyList())
    }

    /** 下载头像。photo.chaoxing.com 需要登录态，必须走带 cookie 的 client */
    suspend fun fetchAvatar(context: Context, uid: String): android.graphics.Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = "https://photo.chaoxing.com/p/${uid}_80"
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", UA)
                    .header("Referer", "https://i.chaoxing.com")
                    .build()
                client.newCall(req).execute().use { r ->
                    val bytes = r.body?.bytes() ?: return@use null
                    android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                }
            }.getOrNull()
        }

    /** 从个人空间页提取真实姓名（li.user 里的 h3） */
    suspend fun fetchRealName(): String? = withContext(Dispatchers.IO) {
        runCatching {
            // 必须用桌面 UA：移动 UA 返回精简版页面，没有 li.user 节点
            val req = Request.Builder()
                .url("https://i.chaoxing.com")
                .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) " +
                    "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                .build()
            val html = client.newCall(req).execute().use { it.body?.string() }
                ?: return@runCatching null
            Log.i(TAG, "i.chaoxing.com len=${html.length} hasUser=${html.contains("class=\"user\"")}")
            val name = Regex("""<li class="user"[\s\S]{0,400}?<h3[^>]*>([^<]{2,12})</h3>""")
                .find(html)?.groupValues?.getOrNull(1)?.trim()
            Log.i(TAG, "realName=$name")
            name
        }.getOrNull()
    }

    /** 以学习通 App 身份请求移动端接口：合并 Web cookie + App 专属 token */
    suspend fun fetchAppApi(url: String, extraCookies: String, referer: String): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val base = android.webkit.CookieManager.getInstance()
                    .getCookie(url).orEmpty()
                val merged = listOf(base, extraCookies)
                    .filter { it.isNotBlank() }.joinToString("; ")
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", UA)
                    .header("X-Requested-With", "com.chaoxing.mobile")
                    .header("Referer", referer)
                    .header("Accept", "*/*")
                    .header("Cookie", merged)
                    .build()
                client.newCall(req).execute().use { r ->
                    if (!r.isSuccessful) {
                        Log.w(TAG, "fetchAppApi HTTP ${r.code}")
                        null
                    } else r.body?.string()
                }
            }.onFailure { Log.w(TAG, "fetchAppApi 失败：${it.message}") }.getOrNull()
        }

    private fun requestCourses(): List<CxCourseItem> {
        val request = Request.Builder()
            .url(COURSE_LIST_URL)
            .header("User-Agent", UA)
            .header("Referer", "https://mooc1.chaoxing.com/mycourse/studentcourse")
            .header("Accept", "application/json, text/plain, */*")
            .build()

        client.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                Log.w(TAG, "课程接口 HTTP ${resp.code}")
                return emptyList()
            }
            val body = resp.body?.string().orEmpty()
            if (body.isBlank() || body.trimStart().startsWith("<")) {
                Log.w(TAG, "课程接口返回 HTML，登录态可能已失效")
                return emptyList()
            }

            val root = runCatching { JsonParser.parseString(body) }.getOrNull()
                ?: return emptyList()

            val out = mutableListOf<CxCourseItem>()
            if (root.isJsonObject) {
                parseChannelList(root.asJsonObject, out)
                if (out.isEmpty()) walk(root, out)
            } else {
                walk(root, out)
            }

            val courses = out
                .distinctBy { it.courseId.ifBlank { it.name } }
                .filter { it.name.length in 2..60 }
                .take(80)

            Log.d(TAG, "课程同步完成：${courses.size} 门")
            return courses
        }
    }

    /** 精确路径：channelList[].content.course.data[] */
    private fun parseChannelList(root: JsonObject, out: MutableList<CxCourseItem>) {
        val channels = root.getAsJsonArray("channelList") ?: return
        channels.forEach { channel ->
            val ch = channel.asJsonObject
            val cpi = ch.str("cpi")
            val clazzId = ch.str("key").ifBlank { ch.str("clazzId") }
            val content = ch.getAsJsonObject("content") ?: return@forEach
            val courseNode = content.getAsJsonObject("course") ?: return@forEach
            val dataArr = courseNode.getAsJsonArray("data") ?: return@forEach

            dataArr.forEach { item ->
                val o = item.asJsonObject
                val name = o.str("name")
                if (name.isBlank()) return@forEach
                out.add(
                    CxCourseItem(
                        name = name,
                        teacher = o.str("teacherfactor"),
                        courseId = o.str("id"),
                        clazzId = clazzId,
                        cpi = cpi,
                        appInfo = o.str("appInfo")
                    )
                )
            }
        }
    }

    /** 结构兜底：递归找同时带课程名与教师字段的对象 */
    private fun walk(element: JsonElement, out: MutableList<CxCourseItem>) {
        when {
            element.isJsonObject -> {
                val obj = element.asJsonObject
                val name = obj.firstString("name", "courseName")
                val teacher = obj.firstString("teacherfactor", "teacher", "teacherName")
                if (!name.isNullOrBlank() && !teacher.isNullOrBlank()) {
                    out.add(
                        CxCourseItem(
                            name = name,
                            teacher = teacher,
                            courseId = obj.firstString("id", "courseId").orEmpty(),
                            clazzId = obj.firstString("clazzId", "clazzid").orEmpty(),
                            cpi = obj.firstString("cpi", "personId").orEmpty(),
                            appInfo = obj.firstString("appInfo").orEmpty()
                        )
                    )
                }
                obj.entrySet().forEach { walk(it.value, out) }
            }
            element.isJsonArray -> element.asJsonArray.forEach { walk(it, out) }
        }
    }

    private fun JsonObject.str(key: String): String {
        val v = get(key) ?: return ""
        if (!v.isJsonPrimitive) return ""
        return runCatching { v.asString }.getOrNull().orEmpty()
    }

    private fun JsonObject.firstString(vararg keys: String): String? {
        keys.forEach { key ->
            val v = get(key) ?: return@forEach
            if (v.isJsonPrimitive) {
                val s = runCatching { v.asString }.getOrNull()
                if (!s.isNullOrBlank()) return s
            }
        }
        return null
    }
}

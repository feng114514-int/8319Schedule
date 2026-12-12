package com.example.a8319schedule.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.a8319schedule.data.ChaoxingCourseParser
import com.example.a8319schedule.data.CxChapter
import com.example.a8319schedule.data.CxCourseDetail
import com.example.a8319schedule.data.CxCourseItem
import com.example.a8319schedule.data.CxKnowledge
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.CardDefaults
import com.example.a8319schedule.ui.components.AppText

/**
 * 原生课程详情页。
 *
 * 数据链路：隐藏 WebView 加载课程页 → 拦截它发出的带签名 studentcourse 请求
 *          → OkHttp 请求该地址拿 HTML → Jsoup 解析出章节树 → 原生渲染。
 * 这样用户看到的是自己的 UI，而不是字很小的 PC 网页。
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ChaoxingCourseScreen(
    course: CxCourseItem,
    onBack: () -> Unit,
    onOpenKnowledge: (CxCourseItem, CxCourseDetail, CxKnowledge) -> Unit = { _, _, _ -> },
    onOpenWorks: () -> Unit = {},
    onOpenMaterials: () -> Unit = {},
    onSignedRefresh: (String) -> Unit = {},
    onOpenMenus: () -> Unit = {},
    worksLoading: Boolean = false
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var detail by remember { mutableStateOf<CxCourseDetail?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var signedUrl by remember { mutableStateOf<String?>(null) }
    var html by remember { mutableStateOf<String?>(null) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var expanded by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var reloadKey by remember { mutableStateOf(0) }

    val primaryColor = MaterialTheme.colorScheme.primary

    // 统一先走正常加载；只有真正拿不到课程内容时才给提示
    var retriedSilently by remember { mutableStateOf(false) }

    LaunchedEffect(reloadKey) {
        delay(15000)
        if (detail == null && error == null) {
            if (!retriedSilently) {
                // 第一次超时不打扰用户，自动重来一次（enc 有时效，第二次往往能过）
                retriedSilently = true
                signedUrl = null
                html = null
                reloadKey++
            } else {
                // 只有确认是通识课（appInfo=4）才提示平台限制，
                // 网络抖动、签名失效等情况给可重试的普通错误
                error = if (course.appInfo == "4") "__GENERAL_COURSE__" else "课程页加载超时"
            }
        }
    }

    // 拦截到签名地址后，让 WebView 自己打开移动页（渲染后才含完成状态）
    LaunchedEffect(signedUrl) {
        signedUrl?.let { webView?.loadUrl(it) }
    }

    // DOM 到手后解析
    LaunchedEffect(html, reloadKey) {
        val page = html ?: return@LaunchedEffect
        runCatching { ChaoxingCourseParser.parse(page, course.name) }
            .onSuccess {
                detail = it
                if (expanded.isEmpty() && it.chapters.isNotEmpty()) {
                    expanded = setOf(0)
                }
            }
            .onFailure { error = "解析失败：${it.message}" }
    }

    BackHandler(enabled = true) { onBack() }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                webView?.stopLoading()
                webView?.destroy()
            }
            webView = null
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        // 隐藏 WebView：只用于拿到带签名的章节地址
        if (html == null && error == null) {
            AndroidView(
                modifier = Modifier.size(1.dp),
                factory = { ctx ->
                    val cookieManager = CookieManager.getInstance()
                    cookieManager.setAcceptCookie(true)

                    WebView(ctx).apply {
                        cookieManager.setAcceptThirdPartyCookies(this, true)
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            databaseEnabled = true
                            loadsImagesAutomatically = false
                            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            userAgentString = WebSettings.getDefaultUserAgent(ctx)
                        }
                        webViewClient = object : WebViewClient() {
                            override fun shouldInterceptRequest(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): WebResourceResponse? {
                                val u = request?.url?.toString() ?: return null
                                if (signedUrl == null &&
                                    u.contains("/mycourse/studentcourse") &&
                                    u.contains("stuenc=")
                                ) {
                                    view?.post {
                                        signedUrl = u
                                        // 资料/作业接口要的是 stuenc
                                        Regex("""[?&]stuenc=([a-f0-9]{32})""")
                                            .find(u)?.groupValues?.getOrNull(1)
                                            ?.let { onSignedRefresh(it) }
                                    }
                                }
                                return null
                            }

                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                if (signedUrl != null &&
                                    url?.contains("studentcourse") == true &&
                                    html == null
                                ) {
                                    view?.postDelayed({
                                        view.evaluateJavascript(
                                            "(function(){return document.documentElement.outerHTML;})()"
                                        ) { raw ->
                                            runCatching {
                                                val text =
                                                    org.json.JSONTokener(raw).nextValue() as? String
                                                if (!text.isNullOrBlank()) {
                                                    html = text
                                                }
                                            }.onFailure { error = "页面读取失败" }
                                        }
                                    }, 900)
                                }
                            }
                        }
                        loadUrl(course.studyUrl())
                        webView = this
                    }
                }
            )
        }

        Column(modifier = Modifier.fillMaxSize()) {
            Surface(tonalElevation = 0.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {

                    AppText(
                        text = course.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = !worksLoading) { onOpenWorks() }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (worksLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                Icons.Default.Assignment,
                                contentDescription = "作业",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        AppText(
                            text = "作业",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    // 资料入口：和作业一样常驻顶栏，不依赖任务点是否加载完
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onOpenMaterials() }
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.Folder,
                            contentDescription = "资料",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        AppText(
                            text = "资料",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (detail == null) {
                        IconButton(onClick = {
                            signedUrl = null
                            html = null
                            detail = null
                            error = null
                            reloadKey++
                        }) {
                            Icon(
                                Icons.Default.Refresh,
                                contentDescription = "重新加载",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            when {
                detail != null -> CourseContent(
                    detail = detail!!,
                    expanded = expanded,
                    onToggle = { idx ->
                        expanded = if (expanded.contains(idx)) expanded - idx else expanded + idx
                    },
                    onKnowledgeClick = { k ->
                        val d = detail
                        if (d != null && d.enc.isNotBlank()) {
                            onOpenKnowledge(course, d, k)
                        } else {
                            openOfficialApp(context)
                        }
                    },
                    primaryColor = primaryColor,
                    onOpenMenus = onOpenMenus
                )
                error == "__GENERAL_COURSE__" -> GeneralCourseNotice(
                    onOpenWorks = onOpenWorks,
                    onOpenMaterials = onOpenMaterials
                )
                error != null -> Column(modifier = Modifier.fillMaxSize()) {
                    CourseHeadCard(
                        courseName = course.name,
                        teacher = course.teacher,
                        onOpenWorks = onOpenWorks,
                        onOpenMaterials = onOpenMaterials
                    )
                    ErrorState(error!!) {
                    signedUrl = null
                    html = null
                    detail = null
                    error = null
                    reloadKey++
                }
                }
                else -> CourseLoadingScaffold(
                    courseName = course.name,
                    teacher = course.teacher,
                    onOpenWorks = onOpenWorks,
                    onOpenMaterials = onOpenMaterials
                )
            }
        }
    }
}

@Composable
private fun CourseContent(
    detail: CxCourseDetail,
    expanded: Set<Int>,
    onToggle: (Int) -> Unit,
    onKnowledgeClick: (CxKnowledge) -> Unit,
    primaryColor: Color,
    onOpenMenus: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            ProgressCard(detail, primaryColor, onOpenMenus)
        }

        detail.chapters.forEachIndexed { ci, chapter ->
            item(key = "ch_$ci") {
                ChapterHeader(
                    chapter = chapter,
                    index = ci,
                    isExpanded = expanded.contains(ci),
                    primaryColor = primaryColor,
                    onClick = { onToggle(ci) }
                )
            }
            if (expanded.contains(ci)) {
                items(chapter.points.size) { pi ->
                    KnowledgeRow(
                        knowledge = chapter.points[pi],
                        primaryColor = primaryColor,
                        onClick = { onKnowledgeClick(chapter.points[pi]) }
                    )
                }
            }
        }

        item {
            AppText(
                text = "任务点进度以学习通服务端为准：视频、测验等内容需在对应内容页内完成并达到平台要求，进度才会更新。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 8.dp, bottom = 96.dp)
            )
        }
    }
}

@Composable
private fun ProgressCard(
    detail: CxCourseDetail,
    primaryColor: Color,
    onOpenMenus: () -> Unit
) {
    val finishedChapters = detail.chapters.count { it.unfinished == 0 }
    val ratio = if (detail.chapters.isEmpty()) 0f
    else finishedChapters.toFloat() / detail.chapters.size

    HyperOSCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.defaultColors(color = primaryColor.copy(alpha = 0.08f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { onOpenMenus() }
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    AppText(
                        text = "已完成章节",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    AppText(
                        text = "$finishedChapters / ${detail.chapters.size}",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    AppText(
                        text = "${detail.chapters.size} 章 · ${detail.pointCount} 个知识点",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    AppText(
                        text = "剩余 ${detail.unfinished} 个任务点",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(primaryColor.copy(alpha = 0.14f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(ratio.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(3.dp))
                        .background(primaryColor)
                )
            }
        }
    }
}

@Composable
private fun ChapterHeader(
    chapter: CxChapter,
    index: Int,
    isExpanded: Boolean,
    primaryColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(primaryColor.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            AppText(
                text = chapter.num.ifBlank { "${index + 1}" },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = primaryColor,
                fontSize = 11.sp
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        AppText(
            text = chapter.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        AppText(
            text = if (chapter.unfinished == 0) "已完成" else "剩 ${chapter.unfinished}",
            style = MaterialTheme.typography.labelSmall,
            color = if (chapter.unfinished == 0) Color(0xFF4CAF50)
            else MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.width(6.dp))

        Icon(
            imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp
            else Icons.Default.KeyboardArrowDown,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun KnowledgeRow(
    knowledge: CxKnowledge,
    primaryColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(start = 34.dp, end = 8.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AppText(
            text = knowledge.num,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
            fontSize = 11.sp,
            modifier = Modifier.width(34.dp)
        )

        AppText(
            text = knowledge.title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        Spacer(modifier = Modifier.width(8.dp))

        if (knowledge.finished) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF4CAF50)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = "已完成",
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFF9500).copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                AppText(
                    text = if (knowledge.unfinished > 9) "9+" else "${knowledge.unfinished}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFF9500),
                    fontSize = 10.sp
                )
            }
        }
    }
}

@Composable
private fun LoadingState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                strokeWidth = 2.dp
            )
            Spacer(modifier = Modifier.height(10.dp))
            AppText(
                text = "正在读取课程结构…",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ErrorState(message: String, onRetry: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AppText(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            AppText(
                text = "重试",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onRetry() }
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

/** 视频学习只能在官方客户端完成，直接唤起 */
private fun openOfficialApp(context: Context) {
    val intent = context.packageManager.getLaunchIntentForPackage("com.chaoxing.mobile")
    if (intent != null) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
        Toast.makeText(context, "正在打开学习通，视频学习需在官方 App 完成", Toast.LENGTH_SHORT).show()
    } else {
        Toast.makeText(context, "未安装学习通 App", Toast.LENGTH_SHORT).show()
    }
}

/** 通识课（tsjy 平台）提示：网页侧进不去，只说明情况并提供作业入口 */
@Composable
private fun GeneralCourseNotice(
    onOpenWorks: () -> Unit,
    onOpenMaterials: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AppText(
            text = "通识课程",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(10.dp))
        AppText(
            text = "此类课程挂在学习通通识课平台，\n报名与学习都需要官方 App，\n网页侧无法进入。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        AppText(
            text = "作业与资料仍可在本应用中查看",
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))
        HyperOSCard(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.defaultColors()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                AppText(
                    text = "查看该课程作业",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onOpenWorks() }
                        .padding(vertical = 13.dp),
                    textAlign = TextAlign.Center
                )
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f)
                )
                AppText(
                    text = "查看该课程资料",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onOpenMaterials() }
                        .padding(vertical = 13.dp),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

/** 顶部课程卡片：始终可见，作业/资料入口不依赖任务点加载 */
@Composable
private fun CourseHeadCard(
    courseName: String,
    teacher: String,
    onOpenWorks: () -> Unit,
    onOpenMaterials: () -> Unit
) {
    HyperOSCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.defaultColors()
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            AppText(
                text = courseName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (teacher.isNotBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                AppText(
                    text = teacher,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                HeadAction("作业", Modifier.weight(1f), onOpenWorks)
                Spacer(modifier = Modifier.width(8.dp))
                HeadAction("资料", Modifier.weight(1f), onOpenMaterials)
            }
        }
    }
}

@Composable
private fun HeadAction(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    AppText(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.primary,
        textAlign = TextAlign.Center,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
            .clickable { onClick() }
            .padding(vertical = 9.dp)
    )
}

/** 加载中的页面骨架：卡片在上，任务点区域小尺寸加载中 */
@Composable
private fun CourseLoadingScaffold(
    courseName: String,
    teacher: String,
    onOpenWorks: () -> Unit,
    onOpenMaterials: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        CourseHeadCard(courseName, teacher, onOpenWorks, onOpenMaterials)
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 28.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(8.dp))
            AppText(
                text = "正在加载任务点…",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

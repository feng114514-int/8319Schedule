package com.example.a8319schedule.ui.screens

import android.annotation.SuppressLint
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.a8319schedule.data.ChaoxingCourseParser
import com.example.a8319schedule.data.CxCourseItem
import com.example.a8319schedule.data.CxJobUnit
import com.example.a8319schedule.data.CxKnowledge
import top.yukonga.miuix.kmp.basic.CardDefaults
import com.example.a8319schedule.ui.components.AppText

/**
 * 任务点中间页。
 *
 * 一节可能包含多个任务点（视频、章节测验、文档），它们在学习通页面里是
 * 一组 tab（div#prev_tab li）。这里先解析出这组 tab 并用原生列表展示，
 * 用户选定后再进对应内容，而不是一上来就默认视频。
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ChaoxingUnitScreen(
    course: CxCourseItem,
    knowledge: CxKnowledge,
    enc: String,
    onBack: () -> Unit,
    onOpenJob: (CxJobUnit, Int) -> Unit
) {
    var units by remember { mutableStateOf<List<CxJobUnit>?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    val pageUrl = remember(course.courseId, knowledge.objectId, enc) {
        "https://mooc1.chaoxing.com/mycourse/studentstudy" +
            "?chapterId=" + knowledge.objectId +
            "&courseId=" + course.courseId +
            "&clazzid=" + course.clazzId +
            "&cpi=" + course.cpi +
            "&enc=" + enc +
            "&mooc2=1"
    }

    LaunchedEffect(pageUrl) {
        kotlinx.coroutines.delay(12000)
        if (units == null && error == null) error = "读取任务点超时"
    }

    BackHandler(enabled = true) { onBack() }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        // 隐藏 WebView：只用来解析这一节的任务点 tab
        if (units == null && error == null) {
            AndroidView(
                modifier = Modifier.size(1.dp),
                factory = { ctx ->
                    val cm = CookieManager.getInstance()
                    cm.setAcceptCookie(true)
                    WebView(ctx).apply {
                        cm.setAcceptThirdPartyCookies(this, true)
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            databaseEnabled = true
                            loadsImagesAutomatically = false
                            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            userAgentString = WebSettings.getDefaultUserAgent(ctx)
                        }
                        webViewClient = object :
                            android.webkit.WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                if (units != null) return
                                view?.postDelayed({
                                    view.evaluateJavascript(
                                        "(function(){var o=[];var ls=document.querySelectorAll('#prev_tab .prev_ul li');" +
                                            "for(var i=0;i<ls.length;i++){o.push(ls[i].getAttribute('title')+'|'+" +
                                            "ls[i].getAttribute('cardid')+'|'+ls[i].getAttribute('onclick'));}" +
                                            "return o.join('\\u0001');})()"
                                    ) { raw ->
                                        runCatching {
                                            val text = org.json.JSONTokener(raw).nextValue() as? String
                                            if (text.isNullOrBlank()) {
                                                error = "未找到任务点"
                                            } else {
                                                val list = text.split("\u0001").mapNotNull { seg ->
                                                    val p = seg.split("|")
                                                    if (p.size < 3) return@mapNotNull null
                                                    val idx = Regex("""changeDisplayContent\((\d+)""")
                                                        .find(p[2])?.groupValues?.getOrNull(1)
                                                        ?.toIntOrNull() ?: 0
                                                    CxJobUnit(
                                                        title = p[0].trim().trim(';', ' '),
                                                        cardId = p[1],
                                                        index = idx
                                                    )
                                                }
                                                if (list.isEmpty()) error = "未找到任务点"
                                                else units = list
                                            }
                                        }.onFailure { error = "解析失败" }
                                    }
                                }, 1500)
                            }
                        }
                        loadUrl(pageUrl)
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

                    Column(modifier = Modifier.weight(1f)) {
                        AppText(
                            text = knowledge.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        AppText(
                            text = "选择任务点",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            when {
                error != null -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    AppText(
                        text = error!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                units == null -> Box(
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
                            text = "正在读取任务点…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(units!!.size) { i ->
                        val unit = units!![i]
                        JobUnitRow(
                            unit = unit,
                            onClick = { onOpenJob(unit, units!!.size) }
                        )
                    }
                    item {
                        AppText(
                            text = "任务点的完成情况以学习通服务端为准；本章还剩 ${knowledge.unfinished} 个任务点。" +
                                "若某项显示未完成，请在对应内容页内完成。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            fontSize = 11.sp,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun JobUnitRow(unit: CxJobUnit, onClick: () -> Unit) {
    val isVideo = unit.title.contains("视频")
    val isQuiz = unit.title.contains("测验") || unit.title.contains("作业")

    HyperOSCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.defaultColors()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { onClick() }
                .padding(horizontal = 4.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isVideo -> Color(0xFF2196F3).copy(alpha = 0.14f)
                            isQuiz -> Color(0xFFFF9500).copy(alpha = 0.14f)
                            else -> Color(0xFF4CAF50).copy(alpha = 0.14f)
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        isVideo -> Icons.Default.PlayCircleOutline
                        isQuiz -> Icons.Default.Quiz
                        else -> Icons.Default.PlayCircleOutline
                    },
                    contentDescription = null,
                    tint = when {
                        isVideo -> Color(0xFF2196F3)
                        isQuiz -> Color(0xFFFF9500)
                        else -> Color(0xFF4CAF50)
                    },
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                AppText(
                    text = unit.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                AppText(
                    text = "第 ${unit.index} 个任务点",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
    }
}

package com.example.a8319schedule.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.app.PictureInPictureParams
import android.os.Build
import android.util.Rational
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.graphics.Color as AndroidColor
import android.view.View
import android.view.ViewGroup
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebChromeClient.CustomViewCallback
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.a8319schedule.ui.components.AppText

/** 学习通 App 的原生 UA，task-list 等移动端接口必须带它 */
private const val CX_APP_UA = "Mozilla/5.0 (Linux; Android 17; 25019PNF3C Build/CP2A.260605.016; wv) AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/150.0.7871.181 Mobile Safari/537.36 (schild:5c42cc034162d8c05f534a8316ad1ed2) (device:25019PNF3C) Language/zh_CN com.chaoxing.mobile/ChaoXingStudy_3_7.0.7_android_phone_10998_343 (@Kalimdor)_1b590e5cbfbf46d78e4cc99f97ca7239"

private const val DESKTOP_UA =
    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
        "(KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"

private val PLAYER_PROBE_JS = """
(function() {
  function hasVideo(doc) {
    try {
      if (!doc) return false;
      if (doc.querySelector('video, iframe.ans-insertvideo-online, .ans-insertvideo-online, .videoContainer, .vjs-tech, #video')) return true;
      var frames = doc.querySelectorAll('iframe');
      for (var i = 0; i < frames.length; i++) {
        try {
          if (hasVideo(frames[i].contentDocument)) return true;
        } catch (e) {}
      }
    } catch (e) {}
    return false;
  }
  return hasVideo(document);
})()
""".trimIndent()

/**
 * 学习通网页依赖原生桥 window.CXJSBridge。WebView 里没有这个对象，
 * 页面脚本一调用就抛错，整页变白（作业答题页就是这样）。
 * 注入一个空壳，让脚本继续执行——原生能力自然无效，但页面能渲染。
 */
private const val CX_BRIDGE_STUB = """
(function() {
  var noop = function() { return ''; };
  if (!window.CXJSBridge) {
    window.CXJSBridge = new Proxy({}, { get: function() { return noop; } });
  }
  if (!window.android) {
    window.android = new Proxy({}, { get: function() { return noop; } });
  }
})();
"""

/**
 * 学习通通用浏览页。
 *
 * 章节、作业、资料、讨论这些重交互页面都交给官方网页渲染，
 * 本页只提供容器与登录态（cookie 由 CookieManager 自动携带）。
 */
/** 向上查找宿主 Activity（WebView 的 context 常被包装过） */
private fun Context.findActivity(): Activity? {
    var ctx = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun ChaoxingWebScreen(
    url: String,
    title: String,
    onBack: () -> Unit,
    injectJs: String? = null
) {
    val context = LocalContext.current
    var webView by remember { mutableStateOf<WebView?>(null) }
    var progress by remember { mutableStateOf(0f) }
    var pageTitle by remember { mutableStateOf(title) }
    var fullscreenView by remember { mutableStateOf<View?>(null) }
    var isFullscreen by remember { mutableStateOf(false) }
    var isInPip by remember { mutableStateOf(false) }
    var isPlayerPage by remember { mutableStateOf(false) }
    var injectedOnce by remember { mutableStateOf(false) }
    // 课程页的移动版本需要 enc2/stuenc 签名，这两个值由页面 JS 现算，
    // 因此先加载 PC 壳、拦截它自己发出的 studentcourse 请求，再把签名 URL 换成移动页。
    var pendingMobileUrl by remember { mutableStateOf<String?>(null) }
    var redirected by remember { mutableStateOf(false) }
    // 带 pc=1 时不改写跳转，保留官方 PC 课程主页（带讨论/资料/记录菜单）
    val needsRedirect = url.contains("stucoursemiddle") && !url.contains("pc=1")

    BackHandler(enabled = true) {
        val wv = webView
        if (wv != null && wv.canGoBack()) wv.goBack() else onBack()
    }

    DisposableEffect(Unit) {
        onDispose {
            // 退出页面时若还在全屏，先移除全屏视图并恢复竖屏
            fullscreenView?.let { v ->
                runCatching {
                    val activity = context.findActivity()
                    (activity?.window?.decorView as? ViewGroup)?.removeView(v)
                    activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                }
            }
            fullscreenView = null
            runCatching {
                webView?.stopLoading()
                webView?.destroy()
            }
            webView = null
        }
    }

    LaunchedEffect(pendingMobileUrl) {
        val target = pendingMobileUrl
        if (needsRedirect && target != null && !redirected) {
            redirected = true
            progress = 0.15f
            webView?.loadUrl(target, mapOf("Accept-Language" to "zh-CN,zh;q=0.9,en;q=0.5"))
        }
    }

    val hostActivity = remember(context) { context.findActivity() }

    // 轮询画中画状态：退出小窗时恢复竖屏与正常布局
    LaunchedEffect(hostActivity) {
        val act = hostActivity ?: return@LaunchedEffect
        while (true) {
            delay(400)
            val now = act.isInPictureInPictureMode
            if (now != isInPip) {
                isInPip = now
                if (!now) {
                    isFullscreen = false
                    act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                }
            }
        }
    }

    // 只在播放器页开启自动小窗；离开播放器后立即关闭，避免其他页面按 Home 也进小窗
    LaunchedEffect(hostActivity, isPlayerPage) {
        val act = hostActivity ?: return@LaunchedEffect
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                act.setPictureInPictureParams(
                    PictureInPictureParams.Builder()
                        .setAspectRatio(Rational(16, 9))
                        .setAutoEnterEnabled(isPlayerPage)
                        .build()
                )
            }
        }
    }

    // 页面内的视频可能异步加载，轮询检测播放器元素
    LaunchedEffect(webView) {
        val wv = webView ?: return@LaunchedEffect
        while (true) {
            runCatching {
                wv.evaluateJavascript(PLAYER_PROBE_JS) { result ->
                    isPlayerPage = result?.trim()?.trim('"') == "true"
                }
            }
            delay(1200)
        }
    }

    DisposableEffect(hostActivity) {
        onDispose {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runCatching {
                    hostActivity?.setPictureInPictureParams(
                        PictureInPictureParams.Builder()
                            .setAutoEnterEnabled(false)
                            .build()
                    )
                }
            }
        }
    }

    val enterPip: () -> Unit = {
        val act = hostActivity
        if (act != null && isPlayerPage) {
            // 先切成只显示视频的布局，小窗里才不会出现完整顶栏
            isFullscreen = true
            act.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            runCatching {
                val builder = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    builder.setAutoEnterEnabled(true)
                }
                act.enterPictureInPictureMode(builder.build())
            }
        }
    }

    LaunchedEffect(isFullscreen) {
        // 全应用强制竖屏，全屏播放也保持竖屏
        hostActivity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }

    DisposableEffect(Unit) {
        onDispose {
            hostActivity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        Surface(
            tonalElevation = 0.dp,
            color = if (isFullscreen) Color.Black else MaterialTheme.colorScheme.surface
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isFullscreen) {

                    AppText(
                        text = pageTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (isPlayerPage) {
                        IconButton(onClick = enterPip) {
                            Icon(
                                Icons.Default.PictureInPictureAlt,
                                contentDescription = "悬浮窗播放",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    IconButton(onClick = { isFullscreen = true }) {
                        Icon(
                            Icons.Default.Fullscreen,
                            contentDescription = "全屏",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    IconButton(onClick = { webView?.reload() }) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = "刷新",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White.copy(alpha = 0.16f))
                            .clickable { isFullscreen = false }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.FullscreenExit,
                            contentDescription = "退出全屏",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        AppText(text = "退出全屏", color = Color.White, fontSize = 11.sp)
                    }
                }
            }
        }


        if (progress in 0.02f..0.98f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }

        if (needsRedirect && !redirected) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    AppText(
                        text = "正在打开课程…",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        AndroidView(
            modifier = Modifier.weight(1f),
            factory = { ctx ->
                val cookieManager = CookieManager.getInstance()
                cookieManager.setAcceptCookie(true)

                WebView(ctx).apply {
                    cookieManager.setAcceptThirdPartyCookies(this, true)

                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        databaseEnabled = true
                        loadsImagesAutomatically = true
                        // 关键：关掉 980px 虚拟视口，否则 PC 页面会按 980 布局再缩放，
                        // 内容只占中间一条，两侧留白且视频被压小。
                        // PC 版页面（课程详情/作业）按 1280 宽设计，开宽视口才能正常布局
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        // 桌面 UA：学习通对「电脑浏览器」允许正常学习并记录进度，
                        // 只有移动端非官方容器才会弹「请使用 App 学习」。
                        // 课程页要移动 UA 才不报 Tips；内容页（视频/测验）要桌面 UA 才算"电脑浏览器"学习
                        userAgentString = if (url.contains("stucoursemiddle") ||
                            url.contains("mycourse/studentcourse") ||
                            url.contains("coursedata") ||
                            url.contains("work/task-list") ||
                            url.contains("getAllWork")
                        ) {
                            CX_APP_UA
                        } else {
                            DESKTOP_UA
                        }
                        builtInZoomControls = false
                        displayZoomControls = false
                    }

                    webViewClient = object : WebViewClient() {
                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            val u = request?.url?.toString() ?: return null
                            if (!redirected && u.contains("/mycourse/studentcourse") &&
                                u.contains("enc2=") && u.contains("stuenc=")
                            ) {
                                view?.post { pendingMobileUrl = u }
                            }
                            return null
                        }

                        override fun onPageStarted(
                            view: WebView?,
                            url: String?,
                            favicon: Bitmap?
                        ) {
                            super.onPageStarted(view, url, favicon)
                            progress = 0.1f
                            isPlayerPage = false
                            // 学习通页面依赖原生桥 window.CXJSBridge；WebView 里没有这个对象，
                            // JS 一调用就抛错，整页变白。注入空壳让脚本继续跑（原生能力自然无效）。
                            view?.evaluateJavascript(CX_BRIDGE_STUB, null)
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            progress = 1f
                            // 已切到移动页：清掉 PC 壳的历史，返回键不会退回去
                            if (redirected && url?.contains("studentcourse") == true) {
                                runCatching { view?.clearHistory() }
                            }
                            // 中间页选择的 tab：等 iframe 内容就绪后再切换
                            val js = injectJs
                            // task-work 是重定向后的页，第一次注入可能打在前一页，需要重新打
                            val needReinject = url?.contains("task-work") == true
                            if (js != null && (!injectedOnce || needReinject)) {
                                if (needReinject) injectedOnce = false
                                injectedOnce = true
                                view?.postDelayed({
                                    runCatching { view.evaluateJavascript(js, null) }
                                }, 1200)
                            }
                            // 任务点内容页：注入样式让视频铺满，去掉多余留白
                            if (url?.contains("knowledge/cards") == true) {
                                runCatching {
                                    // 这个页面的内容容器父级带 padding-left:80px，且宽度超出 body，
                                    // 导致视频只有 846/1006 宽。逐层拉满并把那个内边距清零。
                                    val js = "(function(){" +
                                        "if(window.__cxStyled)return;window.__cxStyled=true;" +
                                        "var s=document.createElement('style');" +
                                        "s.textContent=" +
                                        "'html,body{margin:0!important;padding:0!important;" +
                                        "width:100%!important;max-width:100%!important}'+" +
                                        "'.wrap{padding:0!important;margin:0!important;" +
                                        "width:100%!important;max-width:100%!important;" +
                                        "box-sizing:border-box!important}'+" +
                                        "'.ans-cc,.ans-attach-ct,.videoContainer,p.editor-iframe{" +
                                        "width:100%!important;max-width:100%!important;" +
                                        "padding:0!important;margin:0!important;left:0!important;float:none!important}'+" +
                                        "'div:has(>.ans-cc){padding:0!important;margin:0!important;" +
                                        "width:100%!important;max-width:100%!important}'+" +
                                        "'iframe.ans-insertvideo-online{width:100%!important;border:0!important}'+" +
                                        "'@media (orientation:portrait){iframe.ans-insertvideo-online{height:56.25vw!important}}'+" +
                                        "'@media (orientation:landscape){iframe.ans-insertvideo-online{height:100vh!important}}';" +
                                        "document.head.appendChild(s);" +
                                        "var cc=document.querySelector('.ans-cc');" +
                                        "if(cc&&cc.parentElement){" +
                                        "var wrap=cc.parentElement;" +
                                        "wrap.id='cxwrap';" +
                                        "var st2=document.createElement('style');" +
                                        "st2.textContent='#cxwrap{padding:0!important;margin:0!important;" +
                                        "width:100%!important;max-width:100%!important;" +
                                        "left:0!important;box-sizing:border-box!important}'" +
                                        "'.ans-cc{width:100%!important}';" +
                                        "document.head.appendChild(st2);" +
                                        "}" +
                                        "})()"
                                    view?.evaluateJavascript(js, null)
                                }
                            }
                            view?.title?.takeIf { it.isNotBlank() }?.let { t ->
                                if (t.length < 40) pageTitle = t
                            }
                        }
                    }

                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            progress = newProgress / 100f
                        }

                        // HTML5 视频全屏：把播放器视图挂到 DecorView 上并横屏
                        override fun onShowCustomView(
                            view: View?,
                            callback: CustomViewCallback?
                        ) {
                            val activity = ctx.findActivity() ?: return
                            val decor = activity.window?.decorView as? ViewGroup ?: return
                            if (view == null || fullscreenView != null) return
                            fullscreenView = view
                            view.setBackgroundColor(AndroidColor.BLACK)
                            decor.addView(
                                view,
                                ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            )
                            activity.requestedOrientation =
                                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        }

                        override fun onHideCustomView() {
                            val activity = ctx.findActivity() ?: return
                            val decor = activity.window?.decorView as? ViewGroup
                            fullscreenView?.let { runCatching { decor?.removeView(it) } }
                            fullscreenView = null
                            activity.requestedOrientation =
                                ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        }
                    }

                    // 强制中文：页面语言由 Accept-Language 决定，
                    // 不带这个头时部分页面（如资料/考试）会按系统语言渲染成英文
                    loadUrl(url, mapOf("Accept-Language" to "zh-CN,zh;q=0.9,en;q=0.5"))
                    webView = this
                }
            }
        )
    }
}

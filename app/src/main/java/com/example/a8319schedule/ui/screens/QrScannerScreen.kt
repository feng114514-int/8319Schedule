package com.example.a8319schedule.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.LuminanceSource
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import java.util.concurrent.Executors
import com.example.a8319schedule.ui.components.AppText

/**
 * 扫码页：CameraX 预览 + ZXing 解码。
 *
 * 学习通签到二维码里带着服务端生成的签到场次参数，
 * 扫到内容后直接交给 WebView 打开，登录态由 CookieManager 自动携带。
 */
@Composable
fun QrScannerScreen(
    onResult: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var requested by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
        requested = true
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    val executor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) {
        onDispose { executor.shutdown() }
    }

    var locked by remember { mutableStateOf(false) }
    val primaryColor = MaterialTheme.colorScheme.primary

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (hasPermission) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val previewView = PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                    val providerFuture = ProcessCameraProvider.getInstance(ctx)
                    providerFuture.addListener({
                        runCatching {
                            val provider = providerFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            val analysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                                .setTargetResolution(android.util.Size(1280, 960))
                                .build()
                                .also { ia ->
                                    ia.setAnalyzer(executor, QrAnalyzer { text ->
                                        if (!locked) {
                                            locked = true
                                            ContextCompat.getMainExecutor(ctx).execute {
                                                onResult(text)
                                            }
                                        }
                                    })
                                }
                            provider.unbindAll()
                            provider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                analysis
                            )
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                    previewView
                }
            )
        }

        // 取景框
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(260.dp)
                .border(3.dp, primaryColor, RoundedCornerShape(20.dp))
        )

        // 顶栏
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {

            AppText(
                text = "扫码签到",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }

        // 底部提示
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 48.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AppText(
                text = when {
                    !hasPermission && requested -> "需要相机权限才能扫码，请在系统设置中开启"
                    !hasPermission -> "正在请求相机权限…"
                    else -> "将签到二维码放入框内"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            AppText(
                text = "二维码里的签到场次由服务端生成，需现场扫描",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 32.dp)
            )
        }
    }
}

/** ZXing 帧分析器 */
private class QrAnalyzer(private val onDecoded: (String) -> Unit) : ImageAnalysis.Analyzer {

    private val reader = MultiFormatReader().apply {
        setHints(
            mapOf(
                DecodeHintType.POSSIBLE_FORMATS to listOf(
                    BarcodeFormat.QR_CODE,
                    BarcodeFormat.CODE_128,
                    BarcodeFormat.DATA_MATRIX
                ),
                DecodeHintType.TRY_HARDER to true,
                DecodeHintType.CHARACTER_SET to "UTF-8"
            )
        )
    }

    @Volatile
    private var lastAt = 0L
    @Volatile
    private var frames = 0

    override fun analyze(imageProxy: ImageProxy) {
        frames++
        if (frames % 20 == 0) {
            android.util.Log.d(
                "QrScan",
                "frames=$frames size=${imageProxy.width}x${imageProxy.height}"
            )
        }
        val now = System.currentTimeMillis()
        if (now - lastAt < 180) {
            imageProxy.close()
            return
        }
        lastAt = now

        try {
            decode(imageProxy)?.let {
                onDecoded(it)
                runCatching {
                    val v = imageProxy.image?.let { null }
                    val vibrator = android.os.Build.VERSION.SDK_INT.let { _ ->
                        null as android.os.Vibrator?
                    }
                    vibrator?.vibrate(60)
                }
            }
        } catch (e: Throwable) {
            // NotFound 属正常，但要能把真正的错误暴露出来
            if (frames % 60 == 0) {
                android.util.Log.d("QrScan", "decode-fail ${e.javaClass.simpleName}: ${e.message}")
            }
        } finally {
            imageProxy.close()
        }
    }

    private fun decode(imageProxy: ImageProxy): String? {
        val image = imageProxy.image ?: return null
        val width = image.width
        val height = image.height
        val plane = image.planes[0]
        val buffer = plane.buffer
        val rowStride = plane.rowStride

        // 降采样 + 按相机角度重排像素。
        // 注意：PlanarYUVLuminanceSource 不支持 rotateCounterClockwise()，
        // 直接调用会抛 UnsupportedOperationException，所以旋转必须在这里做。
        val step = if (width > 1500) 2 else 1
        val srcW = width / step
        val srcH = height / step
        val rot = imageProxy.imageInfo.rotationDegrees
        val outW = if (rot == 90 || rot == 270) srcH else srcW
        val outH = if (rot == 90 || rot == 270) srcW else srcH
        val luminance = ByteArray(outW * outH)
        val dup = buffer.duplicate()
        dup.rewind()
        for (y in 0 until srcH) {
            val rowPos = y * step * rowStride
            if (rowPos >= dup.limit()) break
            for (x in 0 until srcW) {
                val p = rowPos + x * step
                if (p >= dup.limit()) break
                val v = dup.get(p)
                val (dx, dy) = when (rot) {
                    90 -> (srcH - 1 - y) to x
                    180 -> (srcW - 1 - x) to (srcH - 1 - y)
                    270 -> y to (srcW - 1 - x)
                    else -> x to y
                }
                luminance[dy * outW + dx] = v
            }
        }

        val source: LuminanceSource = PlanarYUVLuminanceSource(
            luminance, outW, outH, 0, 0, outW, outH, false
        )

        val bitmap = BinaryBitmap(HybridBinarizer(source))
        val result = reader.decodeWithState(bitmap)
        reader.reset()
        return result?.text
    }
}

package com.example.a8319schedule.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt
import com.example.a8319schedule.ui.components.AppText

/**
 * 背景图框选：按手机屏幕比例显示一个取景框，支持拖动和双指缩放，
 * 确认后把框内区域裁切保存为课表背景图。
 */
@Composable
fun BackgroundCropScreen(
    uri: Uri,
    onCancel: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val screenAspect =
        configuration.screenWidthDp.toFloat() / configuration.screenHeightDp.toFloat()

    BackHandler(enabled = true) { onCancel() }

    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(uri) {
        loading = true
        bitmap = withContext(Dispatchers.IO) { loadSampledBitmap(context, uri, 2048) }
        loading = false
    }

    var frameSize by remember { mutableStateOf(IntSize.Zero) }
    var baseScale by remember { mutableFloatStateOf(1f) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(bitmap, frameSize) {
        val bmp = bitmap ?: return@LaunchedEffect
        if (frameSize.width == 0 || frameSize.height == 0) return@LaunchedEffect
        val base = max(
            frameSize.width.toFloat() / bmp.width,
            frameSize.height.toFloat() / bmp.height
        )
        baseScale = base
        scale = base
        offset = Offset(
            (frameSize.width - bmp.width * base) / 2f,
            (frameSize.height - bmp.height * base) / 2f
        )
    }

    fun createCroppedFile(): String? {
        val bmp = bitmap ?: return null
        if (frameSize.width <= 0 || frameSize.height <= 0 || scale <= 0f) return null

        val srcX = (-offset.x / scale).coerceIn(0f, (bmp.width - 1).toFloat())
        val srcY = (-offset.y / scale).coerceIn(0f, (bmp.height - 1).toFloat())
        val srcW = (frameSize.width / scale).coerceAtMost(bmp.width - srcX)
        val srcH = (frameSize.height / scale).coerceAtMost(bmp.height - srcY)
        if (srcW < 1f || srcH < 1f) return null

        val srcXi = srcX.roundToInt().coerceIn(0, bmp.width - 1)
        val srcYi = srcY.roundToInt().coerceIn(0, bmp.height - 1)
        val srcWi = srcW.roundToInt().coerceAtLeast(1).coerceAtMost(bmp.width - srcXi)
        val srcHi = srcH.roundToInt().coerceAtLeast(1).coerceAtMost(bmp.height - srcYi)
        val crop = Bitmap.createBitmap(bmp, srcXi, srcYi, srcWi, srcHi)
        val targetW = context.resources.displayMetrics.widthPixels.coerceAtLeast(1080)
        val targetH = (targetW.toFloat() * frameSize.height / frameSize.width)
            .roundToInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(crop, targetW, targetH, true)

        val file = File(context.filesDir, "background_${System.currentTimeMillis()}.jpg")
        return runCatching {
            FileOutputStream(file).use {
                scaled.compress(Bitmap.CompressFormat.JPEG, 92, it)
            }
            file.absolutePath
        }.getOrNull()
    }

    Column(modifier = Modifier.fillMaxSize().background(Color(0xFF101214))) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "取消",
                tint = Color.White,
                modifier = Modifier
                    .size(22.dp)
                    .clickable { onCancel() }
            )
            Spacer(Modifier.weight(1f))
            AppText(
                text = "调整背景",
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
            Spacer(Modifier.weight(1f))
            Icon(
                imageVector = Icons.Default.Done,
                contentDescription = "完成",
                tint = Color.White,
                modifier = Modifier
                    .size(22.dp)
                    .clickable { createCroppedFile()?.let(onConfirm) }
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            when {
                loading -> CircularProgressIndicator(color = Color.White)
                bitmap == null -> AppText(
                    text = "图片加载失败",
                    color = Color.White,
                    fontSize = 14.sp
                )
                else -> {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val frameWidth = minOf(maxWidth, maxHeight * screenAspect)
                        val frameHeight = frameWidth / screenAspect

                        Box(
                            modifier = Modifier
                                .size(frameWidth, frameHeight)
                                .clipToBounds()
                                .background(Color.Black)
                                .border(1.dp, Color.White.copy(alpha = 0.5f))
                                .onSizeChanged { frameSize = it }
                                .pointerInput(bitmap) {
                                    detectTransformGestures { centroid, pan, zoom, _ ->
                                        val bmp = bitmap ?: return@detectTransformGestures
                                        if (baseScale <= 0f ||
                                            frameSize.width == 0 ||
                                            frameSize.height == 0
                                        ) {
                                            return@detectTransformGestures
                                        }
                                        val newScale = (scale * zoom)
                                            .coerceIn(baseScale, baseScale * 5f)
                                        val factor = newScale / scale
                                        var newOffset =
                                            (offset - centroid) * factor + centroid + pan
                                        val drawW = bmp.width * newScale
                                        val drawH = bmp.height * newScale
                                        newOffset = Offset(
                                            newOffset.x.coerceIn(
                                                frameSize.width - drawW, 0f
                                            ),
                                            newOffset.y.coerceIn(
                                                frameSize.height - drawH, 0f
                                            )
                                        )
                                        scale = newScale
                                        offset = newOffset
                                    }
                                }
                        ) {
                            val bmp = bitmap
                            if (bmp != null) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawImage(
                                        image = bmp.asImageBitmap(),
                                        dstOffset = IntOffset(
                                            offset.x.roundToInt(),
                                            offset.y.roundToInt()
                                        ),
                                        dstSize = IntSize(
                                            (bmp.width * scale).roundToInt()
                                                .coerceAtLeast(1),
                                            (bmp.height * scale).roundToInt()
                                                .coerceAtLeast(1)
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        AppText(
            text = "拖动图片，双指缩放，按手机屏幕比例选取显示区域",
            fontSize = 11.sp,
            color = Color.White.copy(alpha = 0.65f),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        )
    }
}

private fun loadSampledBitmap(context: Context, uri: Uri, maxDimension: Int): Bitmap? {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, bounds)
    }
    val width = bounds.outWidth
    val height = bounds.outHeight
    if (width <= 0 || height <= 0) return null

    var sample = 1
    while (width / sample > maxDimension || height / sample > maxDimension) {
        sample *= 2
    }
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    return resolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, options)
    }
}

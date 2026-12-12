package com.example.a8319schedule.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.isActive
import java.util.Random
import kotlin.math.sqrt

object WaterLensState {
    @Volatile var active = false
    @Volatile var left = 0f
    @Volatile var top = 0f
    @Volatile var width = 0f
    @Volatile var height = 0f
    @Volatile var strength = 0f
}

private val WATER_AGSL = """
uniform shader content;
uniform shader uWave;
uniform float2 uRes;
uniform float2 uWaveSize;
uniform float uOffsetScale;
uniform float4 uLens;
uniform float uLensStrength;

float2 decodeGrad(float4 c) {
    // 编码：通道 = grad * 2 + 0.5，grad 范围约 ±0.25
    return (c.rg * 2.0 - 1.0) * 0.25;
}

float4 waveTexel(float2 cell) {
    float2 p = clamp(cell, float2(0.5, 0.5), uWaveSize - float2(0.5, 0.5));
    return uWave.eval(p);
}

float2 gradAt(float2 fragCoord) {
    float2 g = fragCoord / uRes * uWaveSize;
    float2 gi = g - 0.5;
    float2 base = floor(gi);
    float2 f = gi - base;
    float2 c00 = decodeGrad(waveTexel(base + float2(0.5, 0.5)));
    float2 c10 = decodeGrad(waveTexel(base + float2(1.5, 0.5)));
    float2 c01 = decodeGrad(waveTexel(base + float2(0.5, 1.5)));
    float2 c11 = decodeGrad(waveTexel(base + float2(1.5, 1.5)));
    return mix(mix(c00, c10, f.x), mix(c01, c11, f.x), f.y);
}

float2 lensOffset(float2 p) {
    if (uLens.z < 2.0 || uLens.w < 2.0 || uLensStrength < 0.01) {
        return float2(0.0, 0.0);
    }
    if (p.x < uLens.x - 4.0 || p.x > uLens.x + uLens.z + 4.0
        || p.y < uLens.y - 4.0 || p.y > uLens.y + uLens.w + 4.0) {
        return float2(0.0, 0.0);
    }
    float r = uLens.w * 0.5;
    float2 a = float2(uLens.x + r, uLens.y + r);
    float2 b = float2(uLens.x + uLens.z - r, uLens.y + r);
    float2 pa = p - a;
    float2 ba = b - a;
    float h = clamp(dot(pa, ba) / max(dot(ba, ba), 0.0001), 0.0, 1.0);
    float2 nearest = a + ba * h;
    float2 d = p - nearest;
    float sd = length(d) - r;
    if (sd > 2.0) {
        return float2(0.0, 0.0);
    }
    float inside = smoothstep(-2.0, 2.0, -sd);
    float rim = smoothstep(-uLensStrength * 0.9, 0.0, sd);
    float2 n = normalize(d + float2(0.0001, 0.0001));
    float2 center = float2(uLens.x + uLens.z * 0.5, uLens.y + uLens.w * 0.5);
    float2 offset = -n * rim * rim * uLensStrength;
    return offset * inside;
}

half4 main(float2 fragCoord) {
    float2 offset = gradAt(fragCoord) * uOffsetScale;
    offset += lensOffset(fragCoord);
    float2 uv = fragCoord / max(uRes, float2(1.0, 1.0));
    float edge = min(min(uv.x, 1.0 - uv.x), min(uv.y, 1.0 - uv.y));
    offset *= smoothstep(0.0, 0.02, edge);
    half4 col = content.eval(fragCoord + offset);
    float sheen = clamp(dot(offset, float2(0.7071, 0.7071)) * 0.004, -0.02, 0.02);
    col = half4(col.rgb + half3(sheen, sheen, sheen), col.a);
    return col;
}
"""

private class WaterSimulation {
    var gridW = 0
        private set
    var gridH = 0
        private set
    private var screenW = 0f
    private var screenH = 0f

    private var cur = FloatArray(0)
    private var prev = FloatArray(0)
    private var next = FloatArray(0)
    private var pixels = IntArray(0)
    private var groove = FloatArray(0)

    var bitmap: Bitmap? = null
        private set

    var pointerDown = false
    var pointerX = 0f
    var pointerY = 0f

    private var lastGrooveX = 0f
    private var lastGrooveY = 0f
    private var hasLastGroove = false
    var rainEnabled = false
    private var nextDropNanos = 0L
    private val random = Random()

    fun ensureSize(w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        if (w == screenW.toInt() && h == screenH.toInt() && bitmap != null) return
        screenW = w.toFloat()
        screenH = h.toFloat()
        gridW = 200
        gridH = (gridW * h / w.toFloat()).toInt().coerceAtLeast(8)
        val n = gridW * gridH
        cur = FloatArray(n)
        prev = FloatArray(n)
        next = FloatArray(n)
        pixels = IntArray(n) { 0xFF808080.toInt() }
        groove = FloatArray(n)
        hasLastGroove = false
        bitmap = Bitmap.createBitmap(gridW, gridH, Bitmap.Config.ARGB_8888)
        nextDropNanos = 0L
        repeat(2) {
            stamp(
                random.nextFloat() * gridW,
                random.nextFloat() * gridH,
                3.5f + random.nextFloat() * 2.5f,
                -0.04f,
                additive = true
            )
        }
        encodeAndUpload()
    }

    fun update(nowNanos: Long) {
        if (gridW == 0 || bitmap == null) return

        // 沟槽实时衰减：一边拖动，一边持续向两侧扩散，松手只是自然收尾
        decayGroove()
        if (pointerDown) {
            val gx = pointerX / screenW * gridW
            val gy = pointerY / screenH * gridH
            if (!hasLastGroove) {
                lastGrooveX = gx
                lastGrooveY = gy
                hasLastGroove = true
                stampGroovePoint(gx, gy, 4.2f, -0.75f)
            } else {
                val dx = gx - lastGrooveX
                val dy = gy - lastGrooveY
                if (dx * dx + dy * dy > 0.35f * 0.35f) {
                    stampGrooveLine(
                        lastGrooveX, lastGrooveY, gx, gy, 4.2f, -0.75f
                    )
                    lastGrooveX = gx
                    lastGrooveY = gy
                }
                // 手指所在处保持凹陷，身后不再重复施压
                stampGroovePoint(gx, gy, 3.6f, -0.50f)
            }
        } else {
            hasLastGroove = false
        }
        if (rainEnabled) {
            if (nextDropNanos == 0L || nowNanos >= nextDropNanos) {
                val count = 1 + random.nextInt(2)
                repeat(count) {
                    stamp(
                        random.nextFloat() * gridW,
                        random.nextFloat() * gridH,
                        3.5f + random.nextFloat() * 2.0f,
                        -(0.35f + random.nextFloat() * 0.30f),
                        additive = true
                    )
                }
                nextDropNanos = nowNanos +
                    (1_200_000_000L + (random.nextFloat() * 1_400_000_000L).toLong())
            }
        } else {
            nextDropNanos = 0L
        }

        repeat(4) {
            applyGroove()
            step()
        }
        applyGroove()
        encodeAndUpload()
    }

    private fun decayGroove() {
        for (i in groove.indices) {
            val v = groove[i]
            if (v < -0.002f) {
                groove[i] = v * 0.82f
            } else if (v != 0f) {
                groove[i] = 0f
            }
        }
    }

    private fun stampGrooveLine(
        x0: Float, y0: Float, x1: Float, y1: Float,
        radius: Float, depth: Float
    ) {
        val dx = x1 - x0
        val dy = y1 - y0
        val len = sqrt(dx * dx + dy * dy)
        val steps = (len / 0.4f).toInt().coerceIn(1, 80)
        for (i in 1..steps) {
            val f = i.toFloat() / steps
            stampGroovePoint(x0 + dx * f, y0 + dy * f, radius, depth)
        }
    }

    private fun stampGroovePoint(
        cx: Float, cy: Float, radius: Float, depth: Float
    ) {
        if (gridW <= 2 || gridH <= 2) return
        val minX = (cx - radius).toInt().coerceAtLeast(1)
        val maxX = (cx + radius).toInt().coerceAtMost(gridW - 2)
        val minY = (cy - radius).toInt().coerceAtLeast(1)
        val maxY = (cy + radius).toInt().coerceAtMost(gridH - 2)
        if (minX > maxX || minY > maxY) return
        val r2 = radius * radius
        for (y in minY..maxY) {
            val row = y * gridW
            val ddy = y - cy
            for (x in minX..maxX) {
                val ddx = x - cx
                val d2 = ddx * ddx + ddy * ddy
                if (d2 >= r2) continue
                val f = 1f - d2 / r2
                val d = depth * f * f
                val idx = row + x
                if (d < groove[idx]) groove[idx] = d
            }
        }
    }

    private fun applyGroove() {
        for (i in groove.indices) {
            val d = groove[i]
            if (d >= -0.005f) continue
            if (d < cur[i]) cur[i] = d
            if (d < prev[i]) prev[i] = d
        }
    }

    private fun stamp(
        cx: Float, cy: Float, radius: Float, amount: Float, additive: Boolean
    ) {
        if (gridW <= 2 || gridH <= 2) return
        val minX = (cx - radius).toInt().coerceAtLeast(1)
        val maxX = (cx + radius).toInt().coerceAtMost(gridW - 2)
        val minY = (cy - radius).toInt().coerceAtLeast(1)
        val maxY = (cy + radius).toInt().coerceAtMost(gridH - 2)
        if (minX > maxX || minY > maxY) return
        val r2 = radius * radius
        for (y in minY..maxY) {
            val row = y * gridW
            val ddy = y - cy
            for (x in minX..maxX) {
                val ddx = x - cx
                val d2 = ddx * ddx + ddy * ddy
                if (d2 >= r2) continue
                val falloff = 1f - d2 / r2
                val delta = amount * falloff * falloff
                val i = row + x
                cur[i] = if (additive) {
                    (cur[i] + delta).coerceIn(-2.5f, 2.5f)
                } else {
                    cur[i].coerceAtMost(delta).coerceIn(-2.5f, 2.5f)
                }
            }
        }
    }

    private fun step() {
        val w = gridW
        val h = gridH
        val k = 0.45f
        val damp = 0.9965f
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val i = row + x
                val lap =
                    cur[i - 1] + cur[i + 1] + cur[i - w] + cur[i + w] - 4f * cur[i]
                var v = (2f * cur[i] - prev[i] + k * lap) * damp
                if (x < 3 || y < 3 || x >= w - 3 || y >= h - 3) {
                    v *= 0.9f
                }
                next[i] = if (v.isNaN()) 0f else v.coerceIn(-2.5f, 2.5f)
            }
        }
        for (x in 0 until w) {
            next[x] = 0f
            next[(h - 1) * w + x] = 0f
        }
        for (y in 0 until h) {
            next[y * w] = 0f
            next[y * w + w - 1] = 0f
        }
        val t = prev
        prev = cur
        cur = next
        next = t
    }

    private fun encodeAndUpload() {
        val w = gridW
        val h = gridH
        val enc = 2f
        for (y in 1 until h - 1) {
            val row = y * w
            for (x in 1 until w - 1) {
                val i = row + x
                val gx = (cur[i + 1] - cur[i - 1]) * 0.5f
                val gy = (cur[i + w] - cur[i - w]) * 0.5f
                val r = ((gx * enc + 0.5f) * 255f).toInt().coerceIn(0, 255)
                val g = ((gy * enc + 0.5f) * 255f).toInt().coerceIn(0, 255)
                pixels[i] = (0xFF shl 24) or (r shl 16) or (g shl 8) or 0x80
            }
        }
        bitmap?.setPixels(pixels, 0, w, 0, 0, w, h)
    }
}

@Composable
fun WaterRefractionHost(
    enabled: Boolean,
    intensity: Float = 1f,
    rainEnabled: Boolean = false,
    fillMaxSize: Boolean = true,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    if (Build.VERSION.SDK_INT < 33) {
        Box(
            modifier = if (fillMaxSize) modifier.fillMaxSize() else modifier,
            content = content
        )
        return
    }

    val shader = remember {
        runCatching { RuntimeShader(WATER_AGSL) }
            .onFailure { Log.e("WaterRefraction", "AGSL compile failed", it) }
            .getOrNull()
    }
    val active = enabled && shader != null

    var frameTick by remember { mutableFloatStateOf(0f) }
    var sizePx by remember { mutableStateOf(IntSize.Zero) }
    val water = remember { WaterSimulation() }
    androidx.compose.runtime.SideEffect { water.rainEnabled = rainEnabled }

    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        var lastUpdate = 0L
        while (isActive) {
            withFrameNanos { }
            val now = SystemClock.elapsedRealtimeNanos()
            if (now - lastUpdate >= 33_000_000L) {
                lastUpdate = now
                water.ensureSize(sizePx.width, sizePx.height)
                water.update(now)
                frameTick += 1f
            }
        }
    }

    Box(
        modifier = modifier
            .then(if (fillMaxSize) Modifier.fillMaxSize() else Modifier)
            .onSizeChanged {
                sizePx = it
                water.ensureSize(it.width, it.height)
            }
            .graphicsLayer {
                val tick = frameTick
                val w = if (sizePx.width > 0) sizePx.width.toFloat() else size.width
                val h = if (sizePx.height > 0) sizePx.height.toFloat() else size.height
                val bmp = water.bitmap
                if (active && shader != null && bmp != null && w > 0f && h > 0f) {
                    val waveShader = BitmapShader(
                        bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP
                    )
                    shader.setInputShader("uWave", waveShader)
                    shader.setFloatUniform("uRes", w, h)
                    shader.setFloatUniform(
                        "uWaveSize",
                        water.gridW.toFloat(), water.gridH.toFloat()
                    )
                    shader.setFloatUniform("uOffsetScale", 110f * intensity.coerceIn(0.2f, 3f))
                    if (WaterLensState.active && WaterLensState.width > 2f) {
                        shader.setFloatUniform(
                            "uLens",
                            WaterLensState.left, WaterLensState.top,
                            WaterLensState.width, WaterLensState.height
                        )
                        shader.setFloatUniform("uLensStrength", WaterLensState.strength)
                    } else {
                        shader.setFloatUniform("uLens", 0f, 0f, 0f, 0f)
                        shader.setFloatUniform("uLensStrength", 0f)
                    }
                    @Suppress("UNUSED_EXPRESSION")
                    tick
                    renderEffect = runCatching {
                        RenderEffect.createRuntimeShaderEffect(shader, "content")
                            .asComposeRenderEffect()
                    }.getOrNull()
                } else {
                    renderEffect = null
                }
            }
            .pointerInput(enabled) {
                if (!enabled) return@pointerInput
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.pressed }
                        if (change != null) {
                            when (event.type) {
                                PointerEventType.Press -> {
                                    water.pointerDown = true
                                    water.pointerX = change.position.x
                                    water.pointerY = change.position.y
                                }
                                PointerEventType.Move -> {
                                    water.pointerX = change.position.x
                                    water.pointerY = change.position.y
                                }
                            }
                        } else if (event.type == PointerEventType.Release) {
                            water.pointerDown = false
                        }
                    }
                }
            },
        content = content
    )
}

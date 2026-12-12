package com.example.a8319schedule.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.a8319schedule.data.AICourseService
import com.example.a8319schedule.data.Course
import com.example.a8319schedule.ui.components.AppBackgroundLayer
import com.example.a8319schedule.ui.components.AppPageHeader
import com.example.a8319schedule.ui.components.AppText
import com.example.a8319schedule.ui.components.AppTextTone
import com.example.a8319schedule.ui.components.StudioDialog
import com.example.a8319schedule.ui.components.liquidGlassFrame
import com.example.a8319schedule.ui.theme.StudioAccent
import com.example.a8319schedule.ui.theme.StudioInk
import com.example.a8319schedule.ui.theme.StudioInkSoft
import com.example.a8319schedule.ui.theme.StudioMuted
import com.example.a8319schedule.ui.theme.StudioPaper
import com.example.a8319schedule.viewmodel.AIChatViewModel
import com.example.a8319schedule.viewmodel.CourseViewModel
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream

@Composable
fun AIVisionImportScreen(
    viewModel: AIChatViewModel = viewModel(),
    courseViewModel: CourseViewModel = viewModel(),
    onNavigateBack: () -> Unit,
    onNavigateToSettings: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val aiSettings by viewModel.aiSettings.collectAsState()

    var selectedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var selectedImageBytes by remember { mutableStateOf<ByteArray?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var parseResult by remember { mutableStateOf<ParseImageResult?>(null) }
    var showResultDialog by remember { mutableStateOf(false) }
    var showPreviewDialog by remember { mutableStateOf(false) }

    val configured = aiSettings.enabled && aiSettings.apiKey.isNotBlank()

    BackHandler(enabled = true) {
        if (showPreviewDialog) {
            showPreviewDialog = false
        } else {
            onNavigateBack()
        }
    }

    val cameraImageUri = remember { mutableStateOf<Uri?>(null) }
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && cameraImageUri.value != null) {
            loadImageFromUri(context, cameraImageUri.value!!) { bitmap, bytes ->
                selectedBitmap = bitmap
                selectedImageBytes = bytes
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            loadImageFromUri(context, it) { bitmap, bytes ->
                selectedBitmap = bitmap
                selectedImageBytes = bytes
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = createImageUri(context)
            cameraImageUri.value = uri
            cameraLauncher.launch(uri)
        } else {
            Toast.makeText(context, "需要相机权限才能拍照", Toast.LENGTH_SHORT).show()
        }
    }

    fun pickFromCamera() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED
        ) {
            val uri = createImageUri(context)
            cameraImageUri.value = uri
            cameraLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun recognize() {
        val bytes = selectedImageBytes ?: return
        if (!configured) {
            Toast.makeText(context, "请先配置支持图片识别的 AI 模型", Toast.LENGTH_SHORT).show()
            return
        }
        isLoading = true
        scope.launch {
            try {
                val service = AICourseService(
                    apiKey = aiSettings.apiKey,
                    model = aiSettings.model,
                    baseUrl = aiSettings.baseUrl.ifBlank { "https://api.openai.com/v1" }
                )
                val base64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                service.parseScheduleImage(base64, "image/jpeg").fold(
                    onSuccess = { json ->
                        parseResult = parseImageJson(json)
                        showResultDialog = true
                    },
                    onFailure = {
                        Toast.makeText(context, "识别失败：${it.message}", Toast.LENGTH_LONG).show()
                    }
                )
            } catch (e: Exception) {
                Toast.makeText(context, "识别异常：${e.message}", Toast.LENGTH_LONG).show()
            } finally {
                isLoading = false
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AppBackgroundLayer()

        Column(modifier = Modifier.fillMaxSize()) {
            AppPageHeader(
                title = "拍照导入",
                subtitle = "拍摄或选择课表图片，由 AI 识别课程",
                onClose = onNavigateBack
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CourseEditorSection(index = "01", title = "识别流程") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(StudioAccent.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = StudioAccent,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            AppText(
                                text = "AI 识课表",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                tone = AppTextTone.Primary
                            )
                            AppText(
                                text = "图片清晰、课表完整时识别效果最好",
                                fontSize = 10.sp,
                                tone = AppTextTone.Muted,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    VisionStep("1", "拍照或从相册选择一张课表图片")
                    VisionStep("2", "AI 识别课程名、时间、教室与周次")
                    VisionStep("3", "确认结果后一次性导入课表")

                    if (!configured) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.error.copy(alpha = 0.06f))
                                .border(
                                    1.dp,
                                    Color.White.copy(alpha = 0.26f),
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { onNavigateToSettings() }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                AppText(
                                    text = "还没有可用的视觉模型",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.error
                                )
                                AppText(
                                    text = "前往 AI 设置配置支持图片的模型",
                                    fontSize = 9.5.sp,
                                    tone = AppTextTone.Muted,
                                    modifier = Modifier.padding(top = 1.dp)
                                )
                            }
                            AppText(
                                text = "去配置 ›",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                CourseEditorSection(
                    index = "02",
                    title = "选择图片",
                    trailing = {
                        if (selectedBitmap == null) {
                            AppText(
                                text = "拍照或相册",
                                fontSize = 9.5.sp,
                                tone = AppTextTone.Muted
                            )
                        }
                    }
                ) {
                    if (selectedBitmap == null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            VisionMethodCard(
                                icon = Icons.Default.PhotoCamera,
                                title = "拍照识别",
                                description = "直接拍摄课表",
                                modifier = Modifier.weight(1f),
                                onClick = { pickFromCamera() }
                            )
                            VisionMethodCard(
                                icon = Icons.Default.PhotoLibrary,
                                title = "相册选择",
                                description = "选择已有截图",
                                modifier = Modifier.weight(1f),
                                onClick = { galleryLauncher.launch("image/*") }
                            )
                        }
                    } else {
                        Image(
                            bitmap = selectedBitmap!!.asImageBitmap(),
                            contentDescription = "课表图片",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(18.dp))
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CourseEditorDialogPill(
                                text = "重新选择",
                                filled = false,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    selectedBitmap = null
                                    selectedImageBytes = null
                                }
                            )
                            CourseEditorDialogPill(
                                text = "查看大图",
                                filled = false,
                                modifier = Modifier.weight(1f),
                                onClick = { showPreviewDialog = true }
                            )
                        }
                    }
                }

                if (selectedBitmap != null) {
                    CourseEditorSection(index = "03", title = "开始识别") {
                        AppText(
                            text = "AI 会按图片内容生成课程记录，导入前请确认时间与周次。",
                            fontSize = 9.5.sp,
                            lineHeight = 14.sp,
                            tone = AppTextTone.Muted
                        )
                        if (isLoading) {
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(17.dp),
                                    strokeWidth = 2.dp,
                                    color = StudioAccent
                                )
                                Spacer(Modifier.width(9.dp))
                                AppText(
                                    text = "正在识别课表，请稍候…",
                                    fontSize = 11.sp,
                                    tone = AppTextTone.Secondary
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
            }

            if (selectedBitmap != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassFrame(26.dp)
                            .padding(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CourseEditorDialogPill(
                            text = "重新选择",
                            filled = false,
                            modifier = Modifier.weight(0.36f),
                            onClick = {
                                if (!isLoading) {
                                    selectedBitmap = null
                                    selectedImageBytes = null
                                }
                            }
                        )
                        VisionPrimaryAction(
                            text = when {
                                isLoading -> "识别中…"
                                !configured -> "去配置 AI"
                                else -> "开始识别"
                            },
                            enabled = !isLoading,
                            loading = isLoading,
                            modifier = Modifier.weight(0.64f),
                            onClick = {
                                if (!configured) onNavigateToSettings() else recognize()
                            }
                        )
                    }
                }
            }
        }
    }

    if (showResultDialog) {
        val result = parseResult
        if (result != null) {
            VisionResultDialog(
                result = result,
                onDismiss = { showResultDialog = false },
                onImport = {
                    scope.launch {
                        result.courses.forEach { courseViewModel.addCourse(it) }
                        showResultDialog = false
                        Toast.makeText(
                            context,
                            "已导入 ${result.courses.size} 条课程记录",
                            Toast.LENGTH_SHORT
                        ).show()
                        onNavigateBack()
                    }
                }
            )
        }
    }

    if (showPreviewDialog && selectedBitmap != null) {
        Dialog(
            onDismissRequest = { showPreviewDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .clickable { showPreviewDialog = false },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = selectedBitmap!!.asImageBitmap(),
                    contentDescription = "课表大图",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(16.dp)
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .clickable { showPreviewDialog = false },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "关闭",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun VisionStep(number: String, text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(19.dp)
                .clip(CircleShape)
                .background(StudioAccent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            AppText(
                text = number,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                tone = AppTextTone.Accent
            )
        }
        Spacer(Modifier.width(8.dp))
        AppText(
            text = text,
            fontSize = 10.5.sp,
            tone = AppTextTone.Secondary
        )
    }
}

@Composable
private fun VisionMethodCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color.White.copy(alpha = 0.10f))
            .border(
                1.dp,
                Color.White.copy(alpha = 0.28f),
                RoundedCornerShape(18.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(StudioAccent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = StudioAccent,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        AppText(
            text = title,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Medium,
            tone = AppTextTone.Primary
        )
        AppText(
            text = description,
            fontSize = 9.sp,
            tone = AppTextTone.Muted,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Composable
private fun VisionPrimaryAction(
    text: String,
    enabled: Boolean,
    loading: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .background(if (enabled) StudioAccent else StudioAccent.copy(alpha = 0.30f))
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = Color.White
            )
            Spacer(Modifier.width(7.dp))
        } else {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(7.dp))
        }
        AppText(
            text = text,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )
    }
}

@Composable
private fun VisionResultDialog(
    result: ParseImageResult,
    onDismiss: () -> Unit,
    onImport: () -> Unit
) {
    StudioDialog(
        onDismiss = onDismiss,
        shape = RoundedCornerShape(26.dp),
        backgroundColor = StudioPaper.copy(alpha = 0.97f),
        overlayColor = StudioAccent.copy(alpha = 0.04f),
        borderColor = StudioInk.copy(alpha = 0.12f)
    ) { closeWith ->
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = if (result.success) Icons.Default.CheckCircle else Icons.Default.Error,
                contentDescription = null,
                tint = if (result.success) StudioAccent else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(8.dp))
            AppText(
                text = if (result.success) "识别结果" else "识别失败",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                tone = AppTextTone.Primary
            )
        }
        Spacer(Modifier.height(4.dp))
        AppText(
            text = if (result.success) {
                "共识别到 ${result.courses.size} 条课程记录"
            } else {
                result.message
            },
            fontSize = 11.sp,
            tone = AppTextTone.Muted
        )

        if (result.success && result.courses.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 300.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                result.courses.forEachIndexed { index, course ->
                    if (index > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(StudioInk.copy(alpha = 0.08f))
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(course.color))
                        )
                        Spacer(Modifier.width(9.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            AppText(
                                text = course.name,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                tone = AppTextTone.Primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            AppText(
                                text = "周${course.dayOfWeek} · 第${course.startPeriod}-${course.endPeriod}节 · 第${course.weekNumber}周",
                                fontSize = 9.5.sp,
                                tone = AppTextTone.Muted,
                                modifier = Modifier.padding(top = 1.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CourseEditorDialogPill(
                text = "取消",
                filled = false,
                modifier = Modifier.weight(1f),
                onClick = { closeWith { onDismiss() } }
            )
            if (result.success && result.courses.isNotEmpty()) {
                CourseEditorDialogPill(
                    text = "导入 ${result.courses.size} 条",
                    filled = true,
                    modifier = Modifier.weight(1f),
                    onClick = { closeWith { onImport() } }
                )
            } else {
                CourseEditorDialogPill(
                    text = "关闭",
                    filled = true,
                    modifier = Modifier.weight(1f),
                    onClick = { closeWith { onDismiss() } }
                )
            }
        }
    }
}

private fun parseImageJson(jsonStr: String): ParseImageResult {
    return try {
        val cleaned = jsonStr
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        val jsonObject = JSONObject(cleaned)
        val success = jsonObject.optBoolean("success", true)
        if (!success) {
            return ParseImageResult(
                success = false,
                message = jsonObject.optString("message", "识别失败")
            )
        }

        val coursesArray = jsonObject.optJSONArray("courses") ?: JSONArray()
        val courses = mutableListOf<Course>()
        val courseColors = com.example.a8319schedule.data.CourseColors.PALETTE
        val colorMap = mutableMapOf<String, Long>()
        var colorIndex = 0
        val activeScheduleId = 1L

        for (i in 0 until coursesArray.length()) {
            val obj = coursesArray.getJSONObject(i)
            val name = obj.optString("name", "")
            if (name.isBlank()) continue

            val teacher = obj.optString("teacher", "")
            val classroom = obj.optString("classroom", "")
            val dayOfWeek = obj.optInt("dayOfWeek", 1).coerceIn(1, 7)
            val startPeriod = obj.optInt("startPeriod", 1).coerceIn(1, 10)
            val endPeriod = obj.optInt("endPeriod", startPeriod).coerceIn(1, 10)
            val weekRange = obj.optString("weekRange", "1-16")
            val weekNumbers = parseWeekRange(weekRange)

            val color = colorMap.getOrPut(name) {
                val c = courseColors.getOrNull(colorIndex % courseColors.size) ?: courseColors[0]
                colorIndex++
                c
            }
            val courseGroupId =
                "${name}_${teacher}_${classroom}_${startPeriod}_${System.currentTimeMillis()}"

            weekNumbers.forEach { weekNum ->
                courses.add(
                    Course(
                        id = 0,
                        name = name,
                        teacher = teacher,
                        classroom = classroom,
                        dayOfWeek = dayOfWeek,
                        weekNumber = weekNum,
                        startPeriod = startPeriod,
                        endPeriod = endPeriod,
                        color = color,
                        courseGroupId = courseGroupId,
                        courseInstanceId = "${courseGroupId}_${weekNum}",
                        scheduleId = activeScheduleId
                    )
                )
            }
        }

        ParseImageResult(success = true, courses = courses, message = "识别到 ${courses.size} 条课程")
    } catch (e: Exception) {
        ParseImageResult(success = false, message = "解析失败: ${e.message}")
    }
}

private fun parseWeekRange(weekRange: String): List<Int> {
    val weeks = mutableListOf<Int>()
    val parts = weekRange.split(",")
    for (part in parts) {
        val trimmed = part.trim()
        if (trimmed.contains("-")) {
            val rangeParts = trimmed.split("-")
            if (rangeParts.size == 2) {
                val start = rangeParts[0].trim().toIntOrNull() ?: continue
                val end = rangeParts[1].trim().toIntOrNull() ?: continue
                for (w in start..end) weeks.add(w)
            }
        } else {
            val w = trimmed.toIntOrNull()
            if (w != null) weeks.add(w)
        }
    }
    return if (weeks.isEmpty()) listOf(1) else weeks.sorted()
}

private fun loadImageFromUri(context: Context, uri: Uri, onLoaded: (Bitmap, ByteArray) -> Unit) {
    try {
        val inputStream = context.contentResolver.openInputStream(uri)
        val bitmap = BitmapFactory.decodeStream(inputStream)
        inputStream?.close()

        val resized = if (bitmap.width > 2048 || bitmap.height > 2048) {
            val scale = 2048f / maxOf(bitmap.width, bitmap.height)
            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt(),
                (bitmap.height * scale).toInt(),
                true
            )
        } else {
            bitmap
        }

        val outputStream = ByteArrayOutputStream()
        resized.compress(Bitmap.CompressFormat.JPEG, 85, outputStream)
        onLoaded(resized, outputStream.toByteArray())
    } catch (e: Exception) {
        e.printStackTrace()
    }
}

private fun createImageUri(context: Context): Uri {
    val timestamp = System.currentTimeMillis()
    val filename = "course_schedule_$timestamp.jpg"
    val contentValues = android.content.ContentValues().apply {
        put(android.provider.MediaStore.MediaColumns.DISPLAY_NAME, filename)
        put(android.provider.MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
    }
    return context.contentResolver.insert(
        android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
        contentValues
    ) ?: "".toUri()
}

data class ParseImageResult(
    val success: Boolean,
    val courses: List<Course> = emptyList(),
    val message: String = ""
)

package com.example.a8319schedule.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.a8319schedule.data.AISettings
import com.example.a8319schedule.data.ModelPreset
import com.example.a8319schedule.data.ModelPresets
import com.example.a8319schedule.ui.components.AppBackgroundLayer
import com.example.a8319schedule.ui.components.AppPageHeader
import com.example.a8319schedule.ui.components.AppText
import com.example.a8319schedule.ui.components.AppTextTone
import com.example.a8319schedule.ui.components.StudioDialog
import com.example.a8319schedule.ui.components.liquidGlassFrame
import com.example.a8319schedule.ui.theme.StudioAccent
import com.example.a8319schedule.ui.theme.StudioInk
import com.example.a8319schedule.ui.theme.StudioMuted
import com.example.a8319schedule.ui.theme.StudioPaper
import com.example.a8319schedule.viewmodel.AIChatViewModel

@Composable
fun AISettingsScreen(
    viewModel: AIChatViewModel = viewModel(),
    onNavigateBack: () -> Unit,
    onNavigateToChat: () -> Unit
) {
    val context = LocalContext.current
    val aiSettings by viewModel.aiSettings.collectAsState()
    val isConfigured by viewModel.isConfigured.collectAsState()

    var apiKey by remember { mutableStateOf(aiSettings.apiKey) }
    var baseUrl by remember { mutableStateOf(aiSettings.baseUrl) }
    var model by remember { mutableStateOf(aiSettings.model) }
    var enabled by remember { mutableStateOf(aiSettings.enabled) }
    var selectedPresetName by remember { mutableStateOf(aiSettings.presetName) }
    var showApiKey by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }

    LaunchedEffect(aiSettings) {
        apiKey = aiSettings.apiKey
        baseUrl = aiSettings.baseUrl
        model = aiSettings.model
        enabled = aiSettings.enabled
        selectedPresetName = aiSettings.presetName
    }

    val effectivePresetName = remember(selectedPresetName, baseUrl, model) {
        selectedPresetName.ifBlank {
            if (baseUrl.isNotBlank() || model.isNotBlank()) "自定义" else ""
        }
    }

    fun persist() {
        viewModel.saveSettings(
            AISettings(
                apiKey = apiKey,
                model = model,
                baseUrl = baseUrl,
                enabled = enabled,
                systemPrompt = aiSettings.systemPrompt,
                presetName = effectivePresetName.ifBlank { "自定义" }
            )
        )
    }

    fun saveWithToast() {
        persist()
        Toast.makeText(context, "AI 配置已保存", Toast.LENGTH_SHORT).show()
    }

    fun selectPreset(preset: ModelPreset) {
        selectedPresetName = preset.name
        if (preset.name != "自定义") {
            baseUrl = preset.baseUrl
            model = preset.defaultModel
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AppBackgroundLayer()

        Column(modifier = Modifier.fillMaxSize()) {
            AppPageHeader(
                title = "AI 助手",
                subtitle = "连接模型服务，让自然语言直接管理课表",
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
                CourseEditorSection(
                    index = "01",
                    title = "服务状态",
                    trailing = {
                        StatusPill(configured = isConfigured)
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(StudioAccent.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = StudioAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            AppText(
                                text = "启用 AI 助手",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                tone = AppTextTone.Primary
                            )
                            AppText(
                                text = if (enabled) {
                                    if (isConfigured) "已就绪，可以直接开始对话" else "已启用，还需要填写 API 配置"
                                } else {
                                    "关闭后不会加载 AI 对话"
                                },
                                fontSize = 10.sp,
                                tone = AppTextTone.Muted,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                        Switch(
                            checked = enabled,
                            onCheckedChange = {
                                enabled = it
                                viewModel.setEnabled(it)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = StudioAccent,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = StudioMuted.copy(alpha = 0.35f),
                                uncheckedBorderColor = Color.Transparent
                            )
                        )
                    }

                    if (isConfigured) {
                        Spacer(Modifier.height(14.dp))
                        SettingsDivider()
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    persist()
                                    onNavigateToChat()
                                },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Chat,
                                contentDescription = null,
                                tint = StudioAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(9.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                AppText(
                                    text = "打开 AI 对话",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    tone = AppTextTone.Primary
                                )
                                AppText(
                                    text = "用自然语言查询、添加和调整课程",
                                    fontSize = 9.5.sp,
                                    tone = AppTextTone.Muted,
                                    modifier = Modifier.padding(top = 1.dp)
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowRight,
                                contentDescription = null,
                                tint = StudioMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                CourseEditorSection(
                    index = "02",
                    title = "服务提供商",
                    trailing = {
                        AppText(
                            text = "选择预设",
                            fontSize = 9.5.sp,
                            tone = AppTextTone.Muted
                        )
                    }
                ) {
                    val rows = ModelPresets.presets.chunked(2)
                    rows.forEachIndexed { rowIndex, rowPresets ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowPresets.forEach { preset ->
                                PresetCard(
                                    preset = preset,
                                    selected = effectivePresetName == preset.name,
                                    modifier = Modifier.weight(1f),
                                    onClick = { selectPreset(preset) }
                                )
                            }
                            if (rowPresets.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                        if (rowIndex < rows.lastIndex) {
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }

                CourseEditorSection(index = "03", title = "连接配置") {
                    AiField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = "API Key",
                        placeholder = "输入你的 API 密钥",
                        visualTransformation = if (showApiKey) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailing = {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .clickable { showApiKey = !showApiKey },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (showApiKey) {
                                        Icons.Default.VisibilityOff
                                    } else {
                                        Icons.Default.Visibility
                                    },
                                    contentDescription = if (showApiKey) "隐藏" else "显示",
                                    tint = StudioMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    )
                    Spacer(Modifier.height(12.dp))
                    AiField(
                        value = baseUrl,
                        onValueChange = {
                            baseUrl = it
                            selectedPresetName = "自定义"
                        },
                        label = "API 地址",
                        placeholder = "https://api.example.com/v1"
                    )
                    Spacer(Modifier.height(12.dp))
                    AiField(
                        value = model,
                        onValueChange = {
                            model = it
                            selectedPresetName = "自定义"
                        },
                        label = "模型名称",
                        placeholder = "如：gpt-4o-mini"
                    )
                    Spacer(Modifier.height(10.dp))
                    AppText(
                        text = "选择预设会自动填充地址和模型；手动修改后视为自定义配置。",
                        fontSize = 9.5.sp,
                        tone = AppTextTone.Muted
                    )
                }

                CourseEditorSection(index = "04", title = "助手能力") {
                    CapabilityRow("查询课表", "按天、周次或课程名查询课程")
                    SettingsDivider()
                    CapabilityRow("调整课程", "临时调课或批量修改整门课")
                    SettingsDivider()
                    CapabilityRow("考试与提醒", "查询/管理考试，修改通知设置")
                    SettingsDivider()
                    CapabilityRow("安全确认", "缺信息先追问，改名前先核对准确课程")
                }

                CourseEditorSection(index = "05", title = "危险操作") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showResetDialog = true }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(9.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            AppText(
                                text = "重置 AI 设置",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.error
                            )
                            AppText(
                                text = "清除 API 配置、启用状态和自定义提示词",
                                fontSize = 9.5.sp,
                                tone = AppTextTone.Muted,
                                modifier = Modifier.padding(top = 1.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
            }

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
                    if (isConfigured) {
                        CourseEditorDialogPill(
                            text = "打开对话",
                            filled = false,
                            modifier = Modifier.weight(0.4f),
                            onClick = {
                                persist()
                                onNavigateToChat()
                            }
                        )
                    }
                    CourseEditorDialogPill(
                        text = "保存配置",
                        filled = true,
                        modifier = Modifier.weight(if (isConfigured) 0.6f else 1f),
                        onClick = { saveWithToast() }
                    )
                }
            }
        }
    }

    if (showResetDialog) {
        StudioDialog(
            onDismiss = { showResetDialog = false },
            shape = RoundedCornerShape(26.dp),
            backgroundColor = StudioPaper.copy(alpha = 0.97f),
            overlayColor = MaterialTheme.colorScheme.error.copy(alpha = 0.04f),
            borderColor = StudioInk.copy(alpha = 0.12f)
        ) { closeWith ->
            AppText(
                text = "重置 AI 设置",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                tone = AppTextTone.Primary
            )
            Spacer(Modifier.height(8.dp))
            AppText(
                text = "确定清除全部 AI 配置吗？包括 API Key、模型地址和启用状态。此操作不可撤销。",
                fontSize = 12.5.sp,
                lineHeight = 19.sp,
                tone = AppTextTone.Secondary
            )
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CourseEditorDialogPill(
                    text = "取消",
                    filled = false,
                    modifier = Modifier.weight(1f),
                    onClick = { closeWith { showResetDialog = false } }
                )
                CourseEditorDialogPill(
                    text = "重置",
                    filled = true,
                    danger = true,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        closeWith {
                            showResetDialog = false
                            viewModel.saveSettings(AISettings())
                            apiKey = ""
                            baseUrl = ""
                            model = ""
                            enabled = false
                            selectedPresetName = ""
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun StatusPill(configured: Boolean) {
    val color = if (configured) StudioAccent else StudioMuted
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 9.dp, vertical = 3.dp)
    ) {
        AppText(
            text = if (configured) "已就绪" else "未配置",
            fontSize = 9.sp,
            fontWeight = FontWeight.Medium,
            color = color
        )
    }
}

@Composable
private fun PresetCard(
    preset: ModelPreset,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(
                if (selected) StudioAccent.copy(alpha = 0.10f)
                else Color.White.copy(alpha = 0.06f)
            )
            .border(
                1.dp,
                if (selected) StudioAccent.copy(alpha = 0.45f)
                else Color.White.copy(alpha = 0.26f),
                shape
            )
            .clickable { onClick() }
            .padding(horizontal = 11.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppText(
                text = preset.name,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                tone = AppTextTone.Primary,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = StudioAccent,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
        AppText(
            text = preset.description,
            fontSize = 9.sp,
            lineHeight = 12.sp,
            tone = AppTextTone.Muted,
            modifier = Modifier.padding(top = 3.dp)
        )
    }
}

@Composable
private fun CapabilityRow(title: String, description: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(StudioAccent)
        )
        Spacer(Modifier.width(9.dp))
        Column(modifier = Modifier.weight(1f)) {
            AppText(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                tone = AppTextTone.Primary
            )
            AppText(
                text = description,
                fontSize = 9.5.sp,
                tone = AppTextTone.Muted,
                modifier = Modifier.padding(top = 1.dp)
            )
        }
    }
}

@Composable
private fun AiField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailing: (@Composable () -> Unit)? = null
) {
    Column {
        AppText(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.3.sp,
            tone = AppTextTone.Secondary
        )
        Spacer(Modifier.height(5.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            visualTransformation = visualTransformation,
            textStyle = TextStyle(
                color = StudioInk,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            ),
            cursorBrush = SolidColor(StudioAccent),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { innerTextField ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.10f))
                        .border(
                            1.dp,
                            Color.White.copy(alpha = 0.30f),
                            RoundedCornerShape(14.dp)
                        )
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (value.isEmpty()) {
                            AppText(
                                text = placeholder,
                                fontSize = 12.sp,
                                tone = AppTextTone.Muted
                            )
                        }
                        innerTextField()
                    }
                    trailing?.invoke()
                }
            }
        )
    }
}

@Composable
private fun SettingsDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Color.White.copy(alpha = 0.26f))
    )
}

package com.example.a8319schedule.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.a8319schedule.data.AISettings
import com.example.a8319schedule.data.ModelPreset
import com.example.a8319schedule.data.ModelPresets
import com.example.a8319schedule.ui.components.GlassFormCard
import com.example.a8319schedule.ui.components.SectionLabel
import com.example.a8319schedule.ui.components.liquidGlassFrame
import com.example.a8319schedule.ui.theme.StudioAccent
import com.example.a8319schedule.ui.theme.StudioInk
import com.example.a8319schedule.ui.theme.StudioMuted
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
    var isCustomMode by remember { mutableStateOf(false) }

    LaunchedEffect(aiSettings) {
        apiKey = aiSettings.apiKey
        baseUrl = aiSettings.baseUrl
        model = aiSettings.model
        enabled = aiSettings.enabled
        selectedPresetName = aiSettings.presetName
        isCustomMode = selectedPresetName == "自定义" ||
            (selectedPresetName.isEmpty() && (baseUrl.isNotEmpty() || model.isNotEmpty()))
    }

    fun persist() {
        viewModel.saveSettings(
            AISettings(
                apiKey = apiKey,
                model = model,
                baseUrl = baseUrl,
                enabled = enabled,
                presetName = selectedPresetName
            )
        )
        Toast.makeText(context, "配置已保存", Toast.LENGTH_SHORT).show()
    }

    fun selectPreset(preset: ModelPreset) {
        selectedPresetName = preset.name
        baseUrl = preset.baseUrl
        model = preset.defaultModel
        isCustomMode = preset.name == "自定义"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "AI 助手设置",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = StudioInk
            )
            Text(
                text = "配置模型服务，用于课表对话与课程操作",
                fontSize = 11.sp,
                color = StudioMuted,
                modifier = Modifier.padding(top = 2.dp)
            )
            Spacer(Modifier.height(4.dp))
        }

        item {
            GlassFormCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(StudioAccent.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = StudioAccent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "启用 AI 助手",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = StudioInk
                            )
                            Spacer(Modifier.width(6.dp))
                            StatusPill(configured = isConfigured)
                        }
                        Text(
                            text = "开启后可在课表界面使用 AI 对话",
                            fontSize = 11.sp,
                            color = StudioMuted
                        )
                    }
                    Switch(
                        checked = enabled,
                        onCheckedChange = {
                            enabled = it
                            viewModel.setEnabled(it)
                        }
                    )
                }
            }
        }

        item {
            GlassFormCard {
                SectionLabel("服务提供商")
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "选择预设服务，或使用自定义地址",
                    fontSize = 11.sp,
                    color = StudioMuted
                )
                Spacer(Modifier.height(10.dp))
                ModelPresets.presets.forEachIndexed { index, preset ->
                    PresetRow(
                        preset = preset,
                        selected = selectedPresetName == preset.name
                    ) { selectPreset(preset) }
                    if (index < ModelPresets.presets.lastIndex) {
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }

        item {
            GlassFormCard {
                SectionLabel("API 配置")
                Spacer(Modifier.height(10.dp))

                GlassAiField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = "API Key",
                    placeholder = "输入你的 API 密钥",
                    visualTransformation = if (showApiKey) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    trailingIcon = {
                        IconButton(onClick = { showApiKey = !showApiKey }) {
                            Icon(
                                imageVector = if (showApiKey) {
                                    Icons.Default.VisibilityOff
                                } else {
                                    Icons.Default.Visibility
                                },
                                contentDescription = if (showApiKey) "隐藏" else "显示",
                                tint = StudioMuted
                            )
                        }
                    }
                )

                Spacer(Modifier.height(12.dp))

                GlassAiField(
                    value = baseUrl,
                    onValueChange = {
                        baseUrl = it
                        isCustomMode = true
                        selectedPresetName = "自定义"
                    },
                    label = "API 地址",
                    placeholder = "https://api.example.com/v1",
                    enabled = isCustomMode,
                    supportingText = if (isCustomMode) {
                        "请输入完整的 API 地址"
                    } else {
                        "已根据预设自动填充"
                    },
                    keyboardType = KeyboardType.Uri
                )

                Spacer(Modifier.height(12.dp))

                GlassAiField(
                    value = model,
                    onValueChange = {
                        model = it
                        isCustomMode = true
                        selectedPresetName = "自定义"
                    },
                    label = "模型名称",
                    placeholder = "如：gpt-3.5-turbo",
                    enabled = isCustomMode,
                    supportingText = if (isCustomMode) {
                        "请输入模型名称"
                    } else {
                        "已根据预设自动填充"
                    }
                )

                Spacer(Modifier.height(16.dp))

                AccentCapsule(
                    text = "保存配置",
                    icon = Icons.Default.Save,
                    onClick = { persist() }
                )
            }
        }

        if (isConfigured) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidGlassFrame(18.dp)
                        .clickable {
                            persist()
                            onNavigateToChat()
                        }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(StudioAccent.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Chat,
                            contentDescription = null,
                            tint = StudioAccent,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "打开 AI 对话",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = StudioInk
                        )
                        Text(
                            text = "用自然语言管理课表",
                            fontSize = 11.sp,
                            color = StudioMuted
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowRight,
                        contentDescription = null,
                        tint = StudioMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        item {
            GlassFormCard {
                SectionLabel("支持的服务")
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "• OpenAI（GPT-3.5 / 4 / 4o）\n" +
                        "• 硅基流动（Qwen、GLM 等）\n" +
                        "• 智谱 AI（GLM-4）\n" +
                        "• 阿里云百炼（通义千问）\n" +
                        "• 百度千帆（文心一言）\n" +
                        "• 以及其他 OpenAI 兼容 API",
                    fontSize = 12.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(14.dp))
                SectionLabel("AI 可以帮你")
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "• 添加新课程\n" +
                        "• 修改课程信息\n" +
                        "• 删除课程（单周或全部）\n" +
                        "• 批量调整同一门课程",
                    fontSize = 12.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.35f),
                        shape = RoundedCornerShape(50)
                    )
                    .clickable { showResetDialog = true }
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "重置 AI 设置",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.error
                )
            }
            Spacer(Modifier.height(32.dp))
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            shape = RoundedCornerShape(20.dp),
            title = { Text("确认重置", fontWeight = FontWeight.SemiBold) },
            text = { Text("确定要清除所有 AI 设置吗？此操作不可恢复。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.saveSettings(AISettings())
                        apiKey = ""
                        baseUrl = ""
                        model = ""
                        enabled = false
                        selectedPresetName = ""
                        isCustomMode = false
                        showResetDialog = false
                    }
                ) {
                    Text("确认重置", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("取消", color = MaterialTheme.colorScheme.onSurface)
                }
            }
        )
    }
}

@Composable
private fun StatusPill(configured: Boolean) {
    val color = if (configured) StudioAccent else StudioMuted
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text = if (configured) "已配置" else "未配置",
            fontSize = 9.sp,
            fontWeight = FontWeight.Medium,
            color = color
        )
    }
}

@Composable
private fun PresetRow(
    preset: ModelPreset,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                if (selected) StudioAccent.copy(alpha = 0.10f)
                else Color.White.copy(alpha = 0.06f)
            )
            .border(
                width = 1.dp,
                color = if (selected) StudioAccent.copy(alpha = 0.45f)
                else Color.White.copy(alpha = 0.28f),
                shape = shape
            )
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(
                    if (selected) StudioAccent.copy(alpha = 0.14f)
                    else Color.White.copy(alpha = 0.10f)
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = if (selected) StudioAccent else StudioMuted,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = preset.name,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = StudioInk
            )
            Text(
                text = preset.description,
                fontSize = 10.sp,
                color = StudioMuted
            )
        }
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = StudioAccent,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun AccentCapsule(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(50))
            .background(StudioAccent)
            .clickable { onClick() }
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onPrimary
        )
    }
}

@Composable
private fun GlassAiField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = "",
    enabled: Boolean = true,
    supportingText: String? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: (@Composable () -> Unit)? = null,
    keyboardType: KeyboardType = KeyboardType.Text
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = { Text(placeholder) },
        visualTransformation = visualTransformation,
        trailingIcon = trailingIcon,
        supportingText = supportingText?.let { { Text(it, fontSize = 10.sp) } },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        enabled = enabled,
        shape = RoundedCornerShape(14.dp),
        textStyle = MaterialTheme.typography.bodyMedium,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = StudioInk,
            unfocusedTextColor = StudioInk,
            disabledTextColor = StudioMuted,
            focusedBorderColor = StudioAccent,
            unfocusedBorderColor = Color.White.copy(alpha = 0.45f),
            disabledBorderColor = Color.White.copy(alpha = 0.18f),
            focusedLabelColor = StudioAccent,
            unfocusedLabelColor = StudioMuted,
            disabledLabelColor = StudioMuted,
            cursorColor = StudioAccent,
            focusedContainerColor = Color.White.copy(alpha = 0.18f),
            unfocusedContainerColor = Color.White.copy(alpha = 0.10f),
            disabledContainerColor = Color.White.copy(alpha = 0.05f)
        )
    )
}

package com.example.a8319schedule.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.a8319schedule.data.ChatMessage
import com.example.a8319schedule.ui.components.AppBackgroundLayer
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

@Composable
fun AIChatScreen(
    viewModel: AIChatViewModel = viewModel(),
    onNavigateBack: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    val conversationHistory by viewModel.conversationHistory.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val error by viewModel.error.collectAsState()
    val isConfigured by viewModel.isConfigured.collectAsState()
    val hasContext by viewModel.hasContext.collectAsState()

    var inputText by remember { mutableStateOf("") }
    var showContextDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val isNearBottom by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            if (layoutInfo.totalItemsCount == 0) true
            else layoutInfo.visibleItemsInfo.lastOrNull()?.index == layoutInfo.totalItemsCount - 1
        }
    }

    LaunchedEffect(conversationHistory.size) {
        if (conversationHistory.isNotEmpty()) {
            listState.animateScrollToItem(conversationHistory.size - 1)
        }
    }

    LaunchedEffect(conversationHistory.lastOrNull()?.content) {
        if (conversationHistory.isNotEmpty() && isLoading && isNearBottom) {
            listState.scrollToItem(conversationHistory.size - 1)
        }
    }

    fun send(text: String) {
        if (text.isNotBlank() && !isLoading && isConfigured) {
            viewModel.sendMessage(text)
            inputText = ""
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AppBackgroundLayer()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
        ) {
            ChatHeader(
                hasContext = hasContext,
                onContext = { showContextDialog = true },
                onSettings = onNavigateToSettings,
                onClose = onNavigateBack
            )

            if (!isConfigured) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlassFrame(26.dp)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(StudioAccent.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = StudioAccent,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        AppText(
                            text = "请先配置 AI 助手",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            tone = AppTextTone.Primary
                        )
                        Spacer(Modifier.height(6.dp))
                        AppText(
                            text = "填入 API 密钥后，就可以用自然语言查询和调整课表",
                            fontSize = 11.sp,
                            tone = AppTextTone.Muted,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(18.dp))
                        AccentButton(
                            text = "前往设置",
                            icon = Icons.Default.Settings,
                            onClick = onNavigateToSettings
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    state = listState,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (conversationHistory.isEmpty()) {
                        item { ChatWelcomeCard(onSend = ::send) }
                    }

                    items(
                        conversationHistory.filter {
                            it.role != "tool" &&
                                (it.role != "assistant" || it.content.isNotBlank())
                        },
                        key = { it.id }
                    ) { message ->
                        ChatBubble(message = message)
                    }

                    if (isLoading) {
                        item {
                            val isStreaming = conversationHistory.isNotEmpty() &&
                                conversationHistory.last().role == "assistant" &&
                                conversationHistory.last().content.isNotEmpty()
                            LoadingBubble(isStreaming = isStreaming)
                        }
                    }
                }

                error?.let { errorMsg ->
                    ErrorBanner(
                        message = errorMsg,
                        onClose = { viewModel.clearError() }
                    )
                }

                ChatInputBar(
                    value = inputText,
                    onValueChange = { inputText = it },
                    enabled = !isLoading && isConfigured,
                    canSend = inputText.isNotBlank() && !isLoading && isConfigured,
                    onSend = { send(inputText) },
                    modifier = Modifier.navigationBarsPadding()
                )
            }
        }
    }

    if (showContextDialog) {
        ContextDialog(
            hasContext = hasContext,
            onClear = {
                viewModel.clearConversation()
                showContextDialog = false
            },
            onDismiss = { showContextDialog = false }
        )
    }
}

@Composable
private fun ChatHeader(
    hasContext: Boolean,
    onContext: () -> Unit,
    onSettings: () -> Unit,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 16.dp, top = 14.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            AppText(
                text = "课表助手",
                fontSize = 25.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-0.3).sp,
                tone = AppTextTone.Primary
            )
            AppText(
                text = "用中文查询、添加和调整课程",
                fontSize = 11.5.sp,
                tone = AppTextTone.Muted,
                modifier = Modifier.padding(top = 3.dp)
            )
        }
        ChatHeaderButton(
            icon = if (hasContext) Icons.Default.History else Icons.Default.HistoryToggleOff,
            description = "对话记忆",
            tint = if (hasContext) StudioAccent else StudioInk,
            onClick = onContext
        )
        Spacer(Modifier.width(6.dp))
        ChatHeaderButton(
            icon = Icons.Default.Settings,
            description = "AI 设置",
            onClick = onSettings
        )
        Spacer(Modifier.width(6.dp))
        ChatHeaderButton(
            icon = Icons.Default.Close,
            description = "关闭",
            onClick = onClose
        )
    }
}

@Composable
private fun ChatHeaderButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    tint: Color = StudioInk
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.12f))
            .border(1.dp, Color.White.copy(alpha = 0.34f), CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun ChatWelcomeCard(onSend: (String) -> Unit) {
    val suggestions = remember {
        listOf(
            "今天还有什么课？",
            "把高数改到周二三四节",
            "这周的英语课换到周五"
        )
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
            .liquidGlassFrame(26.dp)
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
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
            Column {
                AppText(
                    text = "你好，我是课表助手",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    tone = AppTextTone.Primary
                )
                AppText(
                    text = "可以直接用中文让我查课、改课、加课",
                    fontSize = 10.5.sp,
                    tone = AppTextTone.Muted,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        AppText(
            text = "试试这样问",
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.4.sp,
            tone = AppTextTone.Muted
        )
        Spacer(Modifier.height(8.dp))
        suggestions.forEach { suggestion ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(
                        1.dp,
                        Color.White.copy(alpha = 0.28f),
                        RoundedCornerShape(50)
                    )
                    .clickable { onSend(suggestion) }
                    .padding(horizontal = 13.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowForward,
                    contentDescription = null,
                    tint = StudioAccent,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(8.dp))
                AppText(
                    text = suggestion,
                    fontSize = 12.sp,
                    tone = AppTextTone.Primary
                )
            }
            Spacer(Modifier.height(7.dp))
        }
    }
}

@Composable
private fun ChatInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    canSend: Boolean,
    onSend: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .liquidGlassFrame(28.dp)
            .padding(6.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            maxLines = 4,
            textStyle = TextStyle(
                color = StudioInk,
                fontSize = 14.sp,
                lineHeight = 20.sp
            ),
            cursorBrush = SolidColor(StudioAccent),
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 10.dp, vertical = 9.dp),
            decorationBox = { innerTextField ->
                Box {
                    if (value.isEmpty()) {
                        AppText(
                            text = "输入你的问题…",
                            fontSize = 14.sp,
                            tone = AppTextTone.Muted
                        )
                    }
                    innerTextField()
                }
            }
        )
        Spacer(Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(
                    if (canSend) StudioAccent else StudioAccent.copy(alpha = 0.30f)
                )
                .clickable(enabled = canSend) { onSend() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Send,
                contentDescription = "发送",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun ChatBubble(message: ChatMessage) {
    val isUser = message.role == "user"

    if (isUser) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.Top
        ) {
            SelectionContainer {
                Box(
                    modifier = Modifier
                        .widthIn(max = 300.dp)
                        .clip(RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp))
                        .background(StudioAccent)
                        .padding(horizontal = 13.dp, vertical = 10.dp)
                ) {
                    AppText(
                        text = message.content,
                        color = Color.White,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(StudioAccent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp),
                    tint = StudioAccent
                )
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(StudioAccent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp),
                    tint = StudioAccent
                )
            }
            Spacer(Modifier.width(8.dp))
            SelectionContainer {
                Box(
                    modifier = Modifier
                        .widthIn(max = 300.dp)
                        .clip(RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .border(
                            1.dp,
                            Color.White.copy(alpha = 0.26f),
                            RoundedCornerShape(20.dp, 20.dp, 20.dp, 6.dp)
                        )
                        .padding(horizontal = 13.dp, vertical = 10.dp)
                ) {
                    AppText(
                        text = message.content,
                        color = StudioInk,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadingBubble(isStreaming: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 38.dp, top = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!isStreaming) {
            CircularProgressIndicator(
                modifier = Modifier.size(15.dp),
                strokeWidth = 2.dp,
                color = StudioAccent
            )
            Spacer(Modifier.width(8.dp))
        }
        AppText(
            text = if (isStreaming) "AI 正在输出…" else "AI 正在思考…",
            fontSize = 10.5.sp,
            tone = AppTextTone.Muted
        )
    }
}

@Composable
private fun ErrorBanner(message: String, onClose: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.08f))
            .border(
                1.dp,
                MaterialTheme.colorScheme.error.copy(alpha = 0.25f),
                RoundedCornerShape(16.dp)
            )
            .padding(11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Error,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(17.dp)
        )
        Spacer(Modifier.width(8.dp))
        AppText(
            text = message,
            fontSize = 11.5.sp,
            color = MaterialTheme.colorScheme.error,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .clickable { onClose() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "关闭",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

@Composable
private fun AccentButton(
    text: String,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .height(48.dp)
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
            tint = Color.White,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        AppText(
            text = text,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )
    }
}

@Composable
private fun ContextDialog(
    hasContext: Boolean,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    StudioDialog(
        onDismiss = onDismiss,
        shape = RoundedCornerShape(26.dp),
        backgroundColor = StudioPaper.copy(alpha = 0.97f),
        overlayColor = StudioAccent.copy(alpha = 0.04f),
        borderColor = StudioInk.copy(alpha = 0.12f)
    ) { closeWith ->
        AppText(
            text = "对话记忆",
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            tone = AppTextTone.Primary
        )
        Spacer(Modifier.height(8.dp))
        AppText(
            text = if (hasContext) {
                "已保存最近的对话上下文，重新打开 App 后会继续恢复。清空后 AI 将忘记之前的交流。"
            } else {
                "当前还没有保存的对话上下文。开始对话后会自动记忆最近几轮交流。"
            },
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
                text = "关闭",
                filled = !hasContext,
                modifier = Modifier.weight(1f),
                onClick = { closeWith { onDismiss() } }
            )
            if (hasContext) {
                CourseEditorDialogPill(
                    text = "清空记忆",
                    filled = true,
                    danger = true,
                    modifier = Modifier.weight(1f),
                    onClick = { closeWith { onClear() } }
                )
            }
        }
    }
}

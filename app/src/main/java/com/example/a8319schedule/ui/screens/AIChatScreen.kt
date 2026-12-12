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
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.a8319schedule.data.ChatMessage
import com.example.a8319schedule.ui.components.liquidGlassFrame
import com.example.a8319schedule.ui.theme.StudioAccent
import com.example.a8319schedule.ui.theme.StudioInk
import com.example.a8319schedule.ui.theme.StudioMuted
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
    val listState = rememberLazyListState()
    var showContextDialog by remember { mutableStateOf(false) }

    val isNearBottom by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            if (layoutInfo.totalItemsCount == 0) true
            else {
                val lastVisibleItem = layoutInfo.visibleItemsInfo.lastOrNull()
                lastVisibleItem?.index == layoutInfo.totalItemsCount - 1
            }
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        ChatHeader(
            hasContext = hasContext,
            onClear = { viewModel.clearConversation() },
            onContext = { showContextDialog = true },
            onSettings = onNavigateToSettings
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
                        .liquidGlassFrame(24.dp)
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
                    Text(
                        text = "请先配置 AI 助手",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = StudioInk
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "填入 API 密钥后即可使用课表对话",
                        fontSize = 11.sp,
                        color = StudioMuted,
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
                    item {
                        ChatEmptyState(onSend = ::send)
                    }
                }

                items(
                    conversationHistory.filter {
                        it.role != "tool" && (it.role != "assistant" || it.content.isNotBlank())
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
                onSend = { send(inputText) }
            )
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
    onClear: () -> Unit,
    onContext: () -> Unit,
    onSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "课表助手",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = StudioInk
            )
            Text(
                text = "用中文管理课程表",
                fontSize = 10.sp,
                color = StudioMuted
            )
        }
        ChatHeaderButton(
            icon = Icons.Default.DeleteSweep,
            description = "清空对话",
            onClick = onClear
        )
        Spacer(Modifier.width(6.dp))
        ChatHeaderButton(
            icon = if (hasContext) Icons.Default.History else Icons.Default.HistoryToggleOff,
            description = "对话上下文",
            tint = if (hasContext) StudioAccent else StudioInk,
            onClick = onContext
        )
        Spacer(Modifier.width(6.dp))
        ChatHeaderButton(
            icon = Icons.Default.Settings,
            description = "设置",
            onClick = onSettings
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
            .background(Color.White.copy(alpha = 0.16f))
            .border(1.dp, Color.White.copy(alpha = 0.38f), CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
private fun ChatEmptyState(onSend: (String) -> Unit) {
    val suggestions = remember {
        listOf(
            "把高数改到周二三四节",
            "删除周三的体育课",
            "添加一门周五下午的选修课"
        )
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
            .liquidGlassFrame(24.dp)
            .padding(20.dp),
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
        Spacer(Modifier.height(12.dp))
        Text(
            text = "你好，我是课表助手",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = StudioInk
        )
        Text(
            text = "可以直接用中文让我改课、删课、加课",
            fontSize = 11.sp,
            color = StudioMuted,
            modifier = Modifier.padding(top = 2.dp)
        )
        Spacer(Modifier.height(16.dp))
        suggestions.forEach { suggestion ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.12f))
                    .border(1.dp, Color.White.copy(alpha = 0.30f), RoundedCornerShape(50))
                    .clickable { onSend(suggestion) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = StudioAccent,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = suggestion,
                    fontSize = 12.sp,
                    color = StudioInk
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun ChatInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    enabled: Boolean,
    canSend: Boolean,
    onSend: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .liquidGlassFrame(28.dp)
            .padding(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text("输入你的问题…", color = StudioMuted) },
            modifier = Modifier.weight(1f),
            maxLines = 3,
            enabled = enabled,
            shape = RoundedCornerShape(22.dp),
            textStyle = MaterialTheme.typography.bodyMedium,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = StudioInk,
                unfocusedTextColor = StudioInk,
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                cursorColor = StudioAccent
            )
        )
        Spacer(Modifier.width(6.dp))
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(
                    if (canSend) StudioAccent else StudioAccent.copy(alpha = 0.35f)
                )
                .clickable(enabled = canSend) { onSend() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Send,
                contentDescription = "发送",
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun LoadingBubble(isStreaming: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 40.dp, top = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!isStreaming) {
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                strokeWidth = 2.dp,
                color = StudioAccent
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = if (isStreaming) "AI 正在输出…" else "AI 正在思考…",
            fontSize = 11.sp,
            color = StudioMuted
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
            .background(MaterialTheme.colorScheme.error.copy(alpha = 0.10f))
            .border(
                1.dp,
                MaterialTheme.colorScheme.error.copy(alpha = 0.35f),
                RoundedCornerShape(16.dp)
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Error,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = message,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.error,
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
                modifier = Modifier.size(16.dp)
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
                        .clip(RoundedCornerShape(18.dp))
                        .background(StudioAccent)
                        .padding(12.dp)
                ) {
                    Text(
                        text = message.content,
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MaterialTheme.colorScheme.secondary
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
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(StudioAccent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.SmartToy,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = StudioAccent
                )
            }
            Spacer(Modifier.width(8.dp))
            SelectionContainer {
                Box(
                    modifier = Modifier
                        .widthIn(max = 300.dp)
                        .liquidGlassFrame(18.dp)
                        .padding(12.dp)
                ) {
                    Text(
                        text = message.content,
                        color = StudioInk,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun ContextDialog(
    hasContext: Boolean,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text("对话上下文", fontWeight = FontWeight.SemiBold)
        },
        text = {
            Column {
                if (hasContext) {
                    Text(
                        "当前已保存对话上下文，AI 会记住之前的对话内容。",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "关闭 App 后重新打开，对话会自动恢复。",
                        fontSize = 13.sp,
                        color = StudioAccent
                    )
                } else {
                    Text(
                        "当前没有保存的对话上下文。开始对话后，上下文会自动保存。",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("知道了")
            }
        },
        dismissButton = {
            if (hasContext) {
                TextButton(onClick = onClear) {
                    Text("清空上下文", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    )
}

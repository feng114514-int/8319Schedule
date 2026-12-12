package com.example.a8319schedule.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.a8319schedule.data.AppUpdateInfo
import com.example.a8319schedule.data.AppVersion
import com.example.a8319schedule.data.UpdateInstaller
import com.example.a8319schedule.data.UpdateManager
import com.example.a8319schedule.ui.theme.StudioAccent
import com.example.a8319schedule.ui.theme.StudioCard
import com.example.a8319schedule.ui.theme.StudioInk
import com.example.a8319schedule.ui.theme.StudioLine
import com.example.a8319schedule.ui.theme.StudioLineStrong
import com.example.a8319schedule.ui.theme.StudioMuted
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

private sealed interface UpdateDialogState {
    data object Idle : UpdateDialogState
    data object Checking : UpdateDialogState
    data object Latest : UpdateDialogState
    data class Available(val info: AppUpdateInfo) : UpdateDialogState
    data class Downloading(val info: AppUpdateInfo, val progress: Float) : UpdateDialogState
    data class Ready(val info: AppUpdateInfo, val file: File, val message: String?) : UpdateDialogState
    data class Error(val message: String) : UpdateDialogState
}

@Composable
fun UpdateCheckCard() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val knownUpdate by UpdateManager.availableUpdate.collectAsState()
    var dialogVisible by remember { mutableStateOf(false) }
    var state by remember { mutableStateOf<UpdateDialogState>(UpdateDialogState.Idle) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }

    fun dismissDialog() {
        downloadJob?.cancel()
        downloadJob = null
        dialogVisible = false
        state = UpdateDialogState.Idle
    }

    fun openReleasePage(url: String?) {
        if (url.isNullOrBlank()) return
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.onFailure {
            Toast.makeText(context, "无法打开发布页", Toast.LENGTH_SHORT).show()
        }
    }

    fun startDownload(info: AppUpdateInfo) {
        val url = info.apkUrl ?: return
        downloadJob?.cancel()
        state = UpdateDialogState.Downloading(info, 0f)
        downloadJob = scope.launch {
            try {
                val file = UpdateInstaller.download(context, url, info.version) { progress ->
                    state = UpdateDialogState.Downloading(info, progress)
                }
                val error = UpdateInstaller.verifyApk(context, file)
                if (error != null) {
                    file.delete()
                    state = UpdateDialogState.Error(error)
                    return@launch
                }
                if (!UpdateInstaller.hasInstallPermission(context)) {
                    state = UpdateDialogState.Ready(
                        info,
                        file,
                        "请允许安装未知应用后，点击“立即安装”"
                    )
                    UpdateInstaller.openInstallPermissionSettings(context)
                } else {
                    state = UpdateDialogState.Ready(info, file, null)
                    if (!UpdateInstaller.install(context, file)) {
                        state = UpdateDialogState.Ready(
                            info,
                            file,
                            "无法调起安装程序，请点击“立即安装”重试"
                        )
                    }
                }
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (t: Throwable) {
                state = UpdateDialogState.Error(t.message ?: "下载失败，请稍后重试")
            }
        }
    }

    fun checkForUpdate() {
        downloadJob?.cancel()
        downloadJob = null
        dialogVisible = true
        state = UpdateDialogState.Checking
        scope.launch {
            val result = UpdateManager.checkLatest(context)
            state = result.fold(
                onSuccess = { info ->
                    if (UpdateManager.isNewer(info.version)) {
                        UpdateDialogState.Available(info)
                    } else {
                        UpdateDialogState.Latest
                    }
                },
                onFailure = {
                    UpdateDialogState.Error("检查失败，请检查网络后重试")
                }
            )
        }
    }

    GlassFormCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { checkForUpdate() }
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.SystemUpdate,
                contentDescription = null,
                tint = StudioAccent,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                AppText(
                    text = "检查更新",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = StudioInk
                )
                AppText(
                    text = knownUpdate?.let { "发现新版本 v${it.version}，点击查看更新内容" }
                        ?: "当前 v${AppVersion.CURRENT} · 检查是否有新版本",
                    fontSize = 11.sp,
                    color = StudioMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            knownUpdate?.let { info ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(StudioAccent.copy(alpha = 0.12f))
                        .border(
                            1.dp,
                            StudioAccent.copy(alpha = 0.35f),
                            RoundedCornerShape(8.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    AppText(
                        text = "v${info.version}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = StudioAccent
                    )
                }
                Spacer(Modifier.width(8.dp))
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = StudioMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }

    if (!dialogVisible) return

    val current = state
    val title = when (current) {
        UpdateDialogState.Idle,
        UpdateDialogState.Checking -> "正在检查更新"
        UpdateDialogState.Latest -> "已是最新版本"
        is UpdateDialogState.Available -> "发现新版本"
        is UpdateDialogState.Downloading -> "正在下载更新"
        is UpdateDialogState.Ready -> "下载完成"
        is UpdateDialogState.Error -> "检查更新失败"
    }

    StudioDialog(
        onDismiss = { dismissDialog() },
        backgroundColor = StudioCard
    ) { closeWith ->
        val close: () -> Unit = { closeWith { dismissDialog() } }

        AppText(
            text = title,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            color = StudioInk
        )
        AppText(
            text = "江理课程表 · 当前 v${AppVersion.CURRENT}",
            fontSize = 11.sp,
            color = StudioMuted,
            modifier = Modifier.padding(top = 3.dp)
        )
        Spacer(Modifier.height(18.dp))

        when (current) {
            UpdateDialogState.Idle,
            UpdateDialogState.Checking -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = StudioAccent,
                        strokeWidth = 2.dp
                    )
                    AppText(
                        text = "正在连接更新服务器…",
                        fontSize = 13.sp,
                        color = StudioMuted
                    )
                }
            }

            UpdateDialogState.Latest -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = StudioAccent,
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        AppText(
                            text = "当前已是最新版本",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = StudioInk
                        )
                        AppText(
                            text = "v${AppVersion.CURRENT}",
                            fontSize = 12.sp,
                            color = StudioMuted,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
                Spacer(Modifier.height(20.dp))
                DialogActionButton(
                    text = "知道了",
                    primary = true,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = close
                )
            }

            is UpdateDialogState.Available -> {
                VersionChangeRow(current.info.version)
                Spacer(Modifier.height(14.dp))
                UpdateNotes(current.info.notes)
                if (current.info.apkUrl == null) {
                    AppText(
                        text = if (current.info.pageUrl != null) {
                            "该版本暂未提供 APK 附件，可前往发布页下载。"
                        } else {
                            "该版本暂未提供可下载的安装包。"
                        },
                        fontSize = 11.sp,
                        color = StudioMuted,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DialogActionButton(
                        text = "稍后",
                        primary = false,
                        modifier = Modifier.weight(1f),
                        onClick = close
                    )
                    val canAct = current.info.apkUrl != null || current.info.pageUrl != null
                    DialogActionButton(
                        text = when {
                            current.info.apkUrl != null -> "下载并安装"
                            current.info.pageUrl != null -> "前往发布页"
                            else -> "关闭"
                        },
                        primary = true,
                        enabled = canAct,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (current.info.apkUrl != null) {
                                startDownload(current.info)
                            } else if (current.info.pageUrl != null) {
                                openReleasePage(current.info.pageUrl)
                                close()
                            }
                        }
                    )
                }
            }

            is UpdateDialogState.Downloading -> {
                VersionChangeRow(current.info.version)
                Spacer(Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(StudioLine)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(current.progress.coerceIn(0f, 1f))
                            .height(4.dp)
                            .background(StudioAccent)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    AppText(
                        text = "正在下载安装包…",
                        fontSize = 11.sp,
                        color = StudioMuted
                    )
                    AppText(
                        text = "${(current.progress * 100).roundToInt()}%",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = StudioAccent
                    )
                }
                Spacer(Modifier.height(20.dp))
                DialogActionButton(
                    text = "取消下载",
                    primary = false,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        downloadJob?.cancel()
                        downloadJob = null
                        state = UpdateDialogState.Available(current.info)
                    }
                )
            }

            is UpdateDialogState.Ready -> {
                VersionChangeRow(current.info.version)
                Spacer(Modifier.height(12.dp))
                AppText(
                    text = current.message ?: "安装包已下载，并通过签名校验。",
                    fontSize = 12.sp,
                    color = if (current.message == null) StudioMuted else StudioInk,
                    lineHeight = 17.sp
                )
                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DialogActionButton(
                        text = "关闭",
                        primary = false,
                        modifier = Modifier.weight(1f),
                        onClick = close
                    )
                    DialogActionButton(
                        text = "立即安装",
                        primary = true,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (!UpdateInstaller.hasInstallPermission(context)) {
                                state = UpdateDialogState.Ready(
                                    current.info,
                                    current.file,
                                    "请允许安装未知应用后，点击“立即安装”"
                                )
                                UpdateInstaller.openInstallPermissionSettings(context)
                            } else if (!UpdateInstaller.install(context, current.file)) {
                                state = UpdateDialogState.Ready(
                                    current.info,
                                    current.file,
                                    "无法调起安装程序，请点击“立即安装”重试"
                                )
                            }
                        }
                    )
                }
            }

            is UpdateDialogState.Error -> {
                AppText(
                    text = current.message,
                    fontSize = 13.sp,
                    color = StudioInk,
                    lineHeight = 19.sp
                )
                Spacer(Modifier.height(20.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DialogActionButton(
                        text = "关闭",
                        primary = false,
                        modifier = Modifier.weight(1f),
                        onClick = close
                    )
                    DialogActionButton(
                        text = "重试",
                        primary = true,
                        modifier = Modifier.weight(1f),
                        onClick = { checkForUpdate() }
                    )
                }
            }
        }
    }
}

@Composable
private fun VersionChangeRow(remoteVersion: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        AppText(
            text = "v${AppVersion.CURRENT}",
            fontSize = 13.sp,
            color = StudioMuted
        )
        AppText(
            text = "  →  ",
            fontSize = 13.sp,
            color = StudioMuted
        )
        AppText(
            text = "v$remoteVersion",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = StudioAccent
        )
    }
}

@Composable
private fun UpdateNotes(notes: String) {
    AppText(
        text = "更新内容",
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        color = StudioMuted
    )
    Spacer(Modifier.height(6.dp))
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 220.dp)
            .verticalScroll(rememberScrollState())
    ) {
        AppText(
            text = notes.trim().ifBlank { "暂无更新说明" },
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = StudioInk
        )
    }
}

@Composable
private fun DialogActionButton(
    text: String,
    primary: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    val background = when {
        !primary -> Color.Transparent
        enabled -> StudioAccent
        else -> StudioAccent.copy(alpha = 0.35f)
    }
    val borderColor = when {
        !primary -> StudioLineStrong
        enabled -> StudioAccent.copy(alpha = 0.6f)
        else -> StudioAccent.copy(alpha = 0.25f)
    }
    val textColor = when {
        !primary -> StudioInk
        enabled -> StudioCard
        else -> StudioCard.copy(alpha = 0.8f)
    }
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(shape)
            .background(background)
            .border(1.dp, borderColor, shape)
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        AppText(
            text = text,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = textColor,
            textAlign = TextAlign.Center
        )
    }
}

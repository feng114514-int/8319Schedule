package com.example.a8319schedule.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.example.a8319schedule.ui.theme.AppBackground
import com.example.a8319schedule.ui.theme.AppThemeManager
import com.example.a8319schedule.ui.theme.StudioPaper
import java.io.File

/**
 * 全局背景层：底色 + 可选背景图 + 对应底色蒙版。
 * 主 tab 与编辑页等需要展示背景图的界面共用。
 */
@Composable
fun AppBackgroundLayer(modifier: Modifier = Modifier) {
    val settings by AppThemeManager.settings.collectAsState()
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StudioPaper)
    ) {
        val path = settings.backgroundImagePath
        if (!path.isNullOrBlank() && File(path).exists()) {
            AsyncImage(
                model = File(path),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            val maskAlpha = when (settings.background) {
                AppBackground.WARM, AppBackground.GRAY -> 0.75f
                AppBackground.WHITE -> 0f
            }
            if (maskAlpha > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(StudioPaper.copy(alpha = maskAlpha))
                )
            }
        }
    }
}

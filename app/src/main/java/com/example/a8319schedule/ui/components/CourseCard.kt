package com.example.a8319schedule.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.a8319schedule.data.Course
import com.example.a8319schedule.ui.theme.AppMotion
import com.example.a8319schedule.ui.theme.AppThemeManager
import com.example.a8319schedule.ui.theme.StudioCard
import com.example.a8319schedule.ui.theme.StudioInk
import com.example.a8319schedule.ui.theme.StudioInkSoft
import com.example.a8319schedule.ui.components.AppText

/**
 * 在英文单词的字符之间插入零宽空格（ZWSP），允许单词中间换行。
 * 中文不受影响（中文字符本身就是合法断行点）。
 */
private fun String.allowMidWordBreak(): String {
    val result = StringBuilder()
    var prevIsEnglish = false
    for (char in this) {
        val isEnglish = char in 'a'..'z' || char in 'A'..'Z'
        if (prevIsEnglish && isEnglish) {
            result.append('\u200B')
        }
        result.append(char)
        prevIsEnglish = isEnglish
    }
    return result.toString()
}

@Composable
fun CourseCard(
    course: Course,
    modifier: Modifier = Modifier,
    onClick: (Course) -> Unit = {}
) {
    val base = Color(course.color)
    val themeSettings by AppThemeManager.settings.collectAsState()
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.965f else 1f,
        animationSpec = AppMotion.pressSpring,
        label = "coursePress"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(0.dp))
            .then(
                if (themeSettings.transparentCourseCards) {
                    Modifier
                        .background(
                            StudioCard.copy(
                                alpha = themeSettings.courseCardAlpha.coerceIn(0.15f, 1f)
                            )
                        )
                        .background(base.copy(alpha = 0.10f))
                } else {
                    Modifier.background(
                        base.copy(alpha = 0.10f).compositeOver(StudioCard)
                    )
                }
            )
            .border(1.dp, base.copy(alpha = 0.55f), RoundedCornerShape(0.dp))
            .clickable(
                interactionSource = interaction,
                indication = null
            ) { onClick(course) }
    ) {
        Row(Modifier.fillMaxSize()) {
            // 左侧课程色竖条
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .background(base)
            )
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(horizontal = 6.dp, vertical = 5.dp)
            ) {
                AppText(
                    text = course.name.allowMidWordBreak(),
                    fontSize = 12.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = StudioInk,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                if (course.classroom.isNotEmpty()) {
                    AppText(
                        text = course.classroom.allowMidWordBreak(),
                        fontSize = 9.5.sp,
                        lineHeight = 12.sp,
                        color = StudioInkSoft,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (course.teacher.isNotEmpty()) {
                    AppText(
                        text = course.teacher.allowMidWordBreak(),
                        fontSize = 9.5.sp,
                        lineHeight = 12.sp,
                        color = StudioInkSoft,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

package com.example.a8319schedule.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.a8319schedule.data.CxCourseItem

/**
 * 课程列表页。从首页「我的课程」进入，专门列出全部课程，
 * 首页不再平铺。
 */
@Composable
fun ChaoxingCourseListScreen(
    courses: List<CxCourseItem>,
    isLoading: Boolean,
    onBack: () -> Unit,
    onOpenCourse: (CxCourseItem) -> Unit
) {
    BackHandler(enabled = true) { onBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
    ) {
        

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            items(courses.size) { index ->
                CxCourseRow(
                    course = courses[index],
                    index = index,
                    onClick = { onOpenCourse(courses[index]) }
                )
            }
        }
    }
}

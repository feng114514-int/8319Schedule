package com.example.a8319schedule.data

/** 单个作业条目 */
data class CxWorkItem(
    val name: String,
    /** 未交 / 已完成 */
    val status: String,
    /** 形如「剩余8小时50分钟」，已完成时为空 */
    val remaining: String,
    /** 作业详情地址，带 workId / answerId / enc */
    val url: String
) {
    val finished: Boolean get() = status.contains("已完成") || status.contains("已交")
    val urgent: Boolean get() = remaining.isNotBlank() && !finished
}

package com.example.a8319schedule.data

import org.jsoup.Jsoup
import org.jsoup.nodes.Element

/** 单场考试 */
data class CxExamItem(
    val name: String,
    /** 形如 2026-06-16 15:46 To 2026-06-25 16:46 */
    val timeText: String,
    val startTime: String,
    val endTime: String,
    /** 作答状态文本：未交/已交/已批阅/已过期 */
    val statusText: String,
    val score: String,
    /** 详情/进入考试地址 */
    val url: String
) {
    /** 只有真有分数才算已出分；状态文本写 Finished 但没分数不算 */
    val graded: Boolean get() = score.isNotBlank()
}

/**
 * 全局考试列表解析器。
 *
 * 接口：`mooc1-api.chaoxing.com/exam-ans/exam/test/examcode/examlist`
 * **一次返回全部课程的考试**，不需要逐课遍历（这一点比作业友好）。
 *
 * 结构：
 *   table.dataTable
 *     tr.dataTr
 *       td[0] 序号  td[1] 名称  td[2] 时间  td[3] 时长
 *       td[4] 倒计时 td[5] 考试状态 td[6] 作答状态 td[7] 分数
 *       td[9] 操作（进入/查看）
 *   每个 td 带中文 aria-label，例如「考试名称: xxx」「考试时间: A ;至; B」
 */
object ChaoxingExamParser {

    fun parse(html: String): List<CxExamItem> {
        val doc = Jsoup.parse(html)
        return doc.select("tr.dataTr").mapNotNull { tr ->
            val cells = tr.select("td")
            if (cells.size < 3) return@mapNotNull null

            val name = pickLabel(cells.getOrNull(1), "考试名称") ?: cells.getOrNull(1)?.text()?.trim()
            if (name.isNullOrBlank()) return@mapNotNull null

            // td 文本已是 "2026-06-16 15:46 To 2026-06-25 16:46"，优先用它
            val timeText = cells.getOrNull(2)?.text()?.trim().orEmpty()
            val (start, end) = splitTime(timeText)

            val statusText = pickLabel(cells.getOrNull(6), "作答状态")
                ?: cells.getOrNull(6)?.attr("aria-label")?.substringAfter(":").orEmpty()
                ?: cells.getOrNull(6)?.text()?.trim().orEmpty()

            // 分数只认纯数字，"---" 表示没出成绩
            val rawScore = cells.getOrNull(7)?.text()?.trim().orEmpty()
            val score = rawScore.takeIf { it.matches(Regex("""\d+(\.\d+)?""")) }.orEmpty()

            // 链接是 javascript:void(0)，真实地址在 onclick="go('/exam-ans/...')"
            val onclick = cells.getOrNull(9)?.selectFirst("a")?.attr("onclick").orEmpty()
            val url = Regex("""go\('([^']+)'""").find(onclick)
                ?.groupValues?.getOrNull(1)
                ?.replace("&amp;", "&")
                .orEmpty()

            CxExamItem(
                name = name,
                timeText = timeText,
                startTime = start,
                endTime = end,
                statusText = statusText,
                score = score,
                url = normalize(url)
            )
        }
    }

    /** 从 aria-label 里取冒号后的值 */
    private fun pickLabel(td: Element?, prefix: String): String? {
        val label = td?.attr("aria-label").orEmpty()
        if (!label.contains(prefix)) return null
        return label.substringAfter(":").trim().ifBlank { null }
    }

    /**
     * aria-label 形如：
     *   考试时间: 2026年06月16日15时46分 ;至; 2026年06月25日16时46分
     * 或文本形如：
     *   2026-06-16 15:46 To 2026-06-25 16:46
     */
    private fun splitTime(text: String): Pair<String, String> {
        val src = text
        val parts = when {
            src.contains(";至;") -> src.split(";至;")
            src.contains(" To ") -> src.split(" To ")
            src.contains("至") -> src.split("至")
            else -> return "" to ""
        }
        if (parts.size < 2) return "" to ""
        // 这里已经是纯时间文本（2026-06-16 15:46），不能再 substringAfter(":")
        // 否则会把 15:46 的冒号当成前缀分隔符把前半段吃掉
        return parts[0].trim() to parts[1].trim()
    }

    private fun normalize(path: String): String {
        val p = path.trim()
        return when {
            p.startsWith("http://") || p.startsWith("https://") -> p
            p.startsWith("//") -> "https:$p"
            p.startsWith("/") -> "https://mooc1.chaoxing.com$p"
            p.isBlank() -> ""
            else -> "https://mooc1.chaoxing.com/$p"
        }
    }

    /**
     * 排序：未出分的在前；同组内按截止时间升序（越近越前）。
     * 时间格式固定为 yyyy-MM-dd HH:mm，可直接字符串比较。
     */
    fun sortForDisplay(exams: List<CxExamItem>): List<CxExamItem> =
        // 纯按开考时间倒序：晚开考的排最前，不按出分与否分组
        exams.sortedByDescending { it.startTime.ifBlank { "0000-00-00 00:00" } }
}

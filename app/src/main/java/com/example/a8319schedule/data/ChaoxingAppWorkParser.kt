package com.example.a8319schedule.data

import org.jsoup.Jsoup

/**
 * 学习通 App 端作业列表解析器。
 *
 * 数据来源：`mooc1-api.chaoxing.com/work/task-list?courseId&classId&cpi&pageNum=N`
 * 必须用 App UA + `X-Requested-With: com.chaoxing.mobile` + App token（cx_p_token / p_auth_token）。
 *
 * 结构：
 *   ul.nav > li[data=详情地址][data1=taskrefId]
 *     p             → 作业名称
 *     span          → 未交 / 已完成
 *     span.fr       → 剩余8小时25分钟
 *   input#totalPage → 总页数
 */
object ChaoxingAppWorkParser {

    /** 解析单页；returns 作业项 + 总页数 */
    fun parsePage(html: String): Pair<List<CxWorkItem>, Int> {
        val doc = Jsoup.parse(html)

        val totalPage = doc.selectFirst("input#totalPage")
            ?.attr("value")?.toIntOrNull() ?: 1

        val items = doc.select("ul.nav li[data]").mapNotNull { li ->
            val container = li.selectFirst("div")
            val name = container?.selectFirst("p")?.text()?.trim()
                ?: return@mapNotNull null
            if (name.isBlank()) return@mapNotNull null

            val spans = container.select("span")
            val status = spans.firstOrNull { !it.hasClass("fr") }?.text()?.trim().orEmpty()
            val remaining = container.selectFirst("span.fr")?.text()?.trim().orEmpty()

            val dataUrl = li.attr("data")
            CxWorkItem(
                name = name,
                status = status,
                remaining = remaining,
                url = dataUrl
            )
        }

        return items to totalPage
    }

    /** 「剩余8小时25分钟」→ 秒，用于排序；无剩余时间返回 Long.MAX_VALUE */
    fun parseRemainSeconds(text: String): Long {
        if (text.isBlank()) return Long.MAX_VALUE
        var sec = 0L
        Regex("""(\d+)\s*天""").find(text)?.let { sec += it.groupValues[1].toLong() * 86400 }
        Regex("""(\d+)\s*小时""").find(text)?.let { sec += it.groupValues[1].toLong() * 3600 }
        Regex("""(\d+)\s*分钟""").find(text)?.let { sec += it.groupValues[1].toLong() * 60 }
        return if (sec == 0L) Long.MAX_VALUE else sec
    }

    /**
     * 排序：未完成在前；未完成里按剩余时间升序（最急的在最上）。
     * 已完成排在最后（平台不返回完成时间，保持原顺序）。
     */
    fun sortForDisplay(works: List<Pair<String, CxWorkItem>>): List<Pair<String, CxWorkItem>> =
        works.sortedWith(
            compareBy<Pair<String, CxWorkItem>> { it.second.finished }
                .thenBy { parseRemainSeconds(it.second.remaining) }
        )
}

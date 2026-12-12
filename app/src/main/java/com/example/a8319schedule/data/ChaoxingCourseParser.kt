package com.example.a8319schedule.data

import android.util.Log
import org.jsoup.Jsoup

/** 知识点（任务点） */
/**
 * 知识点。
 *
 * 注意：学习通页面只提供「剩余未完成任务点数」(knowledgeJobCount)，
 * 不提供总数。所以这里记录 unfinished，完成与否就是 unfinished == 0。
 */
data class CxKnowledge(
    val objectId: String,
    val title: String,
    val num: String,
    val unfinished: Int
) {
    val finished: Boolean get() = unfinished <= 0
}

/** 章 */
data class CxChapter(
    val title: String,
    val num: String,
    val points: List<CxKnowledge>
) {
    val unfinished: Int get() = points.sumOf { it.unfinished }
}

/** 课程详情 */
data class CxCourseDetail(
    val title: String,
    val unfinished: Int,
    val enc: String,
    /** 作业列表接口要的 workEnc（课程页隐藏域） */
    val workEnc: String = "",
    val chapters: List<CxChapter>
) {
    val pointCount: Int get() = chapters.sumOf { it.points.size }
}

/**
 * 课程页解析器。
 *
 * 学习通没有移动端 API，章节树只存在于移动页 HTML 里，结构如下：
 *
 *   div.chapter_unit
 *     div.catalog_title.chapter_Thats_bnt  → 章名 / 章号
 *     div.catalog_level
 *       .chapter_item[onclick="toOld('courseId','objectId','clazzId',0)"]  → 知识点
 *           .catalog_sbar        → 编号 1.1
 *           .knowledgeJobCount   → 任务点总数
 *           .catalog_points_yi   → 已完成数
 */
/** 一节里的单个任务点（tab） */
data class CxJobUnit(
    val title: String,
    val cardId: String,
    val index: Int
)

object ChaoxingCourseParser {

    private const val TAG = "CxParser"

    /**
     * 解析整节页面的任务点 tab。
     * 结构：div#prev_tab > ul.prev_ul > li[title][cardid][onclick=changeDisplayContent(n,...)]
     */
    fun parseJobUnits(html: String): List<CxJobUnit> {
        val doc = Jsoup.parse(html)
        return doc.select("#prev_tab .prev_ul li").mapNotNull { li ->
            val title = li.attr("title").trim().ifBlank {
                li.selectFirst(".spanText")?.text()?.trim().orEmpty()
            }
            if (title.isBlank()) return@mapNotNull null
            val index = Regex("""changeDisplayContent\((\d+)""")
                .find(li.attr("onclick"))?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
            CxJobUnit(title = title, cardId = li.attr("cardid"), index = index)
        }
    }

    fun parse(html: String, fallbackTitle: String): CxCourseDetail {
        val doc = Jsoup.parse(html)

        val chapters = doc.select("div.chapter_unit").mapNotNull { unit ->
            val title = unit
                .selectFirst("div.catalog_title.chapter_Thats_bnt div.catalog_name span[title]")
                ?.attr("title")
                ?.trim()
                ?: unit.selectFirst("div.catalog_name")?.text()?.trim().orEmpty()

            if (title.isBlank()) return@mapNotNull null

            val num = unit.selectFirst("div.catalog_num em")?.text()?.trim().orEmpty()

            val points = unit.select("div.catalog_level .chapter_item[onclick]").mapNotNull { item ->
                val onclick = item.attr("onclick")
                val ids = Regex("""'(\d+)'""")
                    .findAll(onclick)
                    .map { it.groupValues[1] }
                    .toList()
                val objectId = ids.getOrNull(1).orEmpty()
                if (objectId.isBlank()) return@mapNotNull null

                val pointNum = item.selectFirst(".catalog_sbar")?.text()?.trim().orEmpty()
                val rawName = item.selectFirst(".catalog_name")?.text()?.trim().orEmpty()
                val name = rawName.removePrefix(pointNum).trim()
                    .ifBlank { item.attr("title") }

                // knowledgeJobCount = 任务点总数；
                // bntHoverTips 形如 "2unfinished"，带 unfinished 即未完成。
                // 注意 catalog_points_yi 是任务点数而非已完成数，不能用它算进度。
                // 用元素原始 HTML 判断，Jsoup 选择器在嵌套结构里不稳
                val raw = item.html()
                // knowledgeJobCount 是剩余未完成数；bntHoverTips 形如 "1unfinished"
                val unfinished = Regex("""class="knowledgeJobCount"[^>]*?value="(\d+)"""")
                    .find(raw)?.groupValues?.getOrNull(1)?.toIntOrNull()
                    ?: Regex("""value="(\d+)"[^>]*?class="knowledgeJobCount"""")
                        .find(raw)?.groupValues?.getOrNull(1)?.toIntOrNull()
                    ?: 0


                CxKnowledge(
                    objectId = objectId,
                    title = name,
                    num = pointNum,
                    unfinished = unfinished
                )
            }

            CxChapter(title = title, num = num, points = points)
        }

        val unfinished = chapters.sumOf { c -> c.unfinished }

        // 任务点地址需要 enc，它是页面 toOld() 里写死的常量（按课程不同）
        val enc = Regex("""var\s+enc\s*=\s*["']([0-9a-fA-F]{16,})["']""")
            .find(html)?.groupValues?.getOrNull(1).orEmpty()

        val pageTitle = doc.title().trim().takeIf {
            it.isNotBlank() && it != "学习通" && it.length <= 60
        } ?: fallbackTitle

        val workEnc = Regex("""id=["']workEnc["'][^>]*value=["']([0-9a-fA-F]{32})["']""")
            .find(html)?.groupValues?.getOrNull(1)
            ?: Regex("""value=["']([0-9a-fA-F]{32})["'][^>]*id=["']workEnc["']""")
                .find(html)?.groupValues?.getOrNull(1)
            ?: ""

        Log.d(TAG, "解析完成：${chapters.size} 章 / ${chapters.sumOf { it.points.size }} 知识点 / 剩余任务点 $unfinished / enc=${if (enc.isBlank()) "空" else "有"} / workEnc=${if (workEnc.isBlank()) "空" else workEnc}")

        return CxCourseDetail(
            title = pageTitle,
            unfinished = unfinished,
            enc = enc,
            workEnc = workEnc,
            chapters = chapters
        )
    }
}

package com.example.a8319schedule

import com.example.a8319schedule.data.TimetableParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 学期理论课表解析器单元测试。
 *
 * 重点验证单双周（不连续周次）不能被塌陷成连续周次：
 * - "1,3,5,7,9-16(周)" 只能生成 1,3,5,7,9,10,...,16 周，不能生成 2,4,6,8 周；
 * - 同一单元格内以 ---------------------- 分隔的多段课程必须分别解析；
 * - 单元格内简略版(kbcontent1)与详细版(kbcontent)两个 div 不能重复生成课程。
 */
class TimetableParserTest {

    // ===== 构造教务系统真实结构 =====

    private fun simpleBlock(name: String, weeks: String, room: String): String =
        "$name<br/><font title='周次(节次)'>$weeks(周)</font><br/><font title='教室'>$room</font><br/>"

    private fun detailBlock(
        name: String,
        teacher: String,
        weeks: String,
        section: String,
        room: String
    ): String =
        "$name<br/><font title='老师'>$teacher</font><br/>" +
            "<font title='周次(节次)'>$weeks(周)[$section]</font><br/>" +
            "<font title='教室'>$room</font><br/>" +
            "<font name='xsks' color='black' style='display:none;'>(讲课)<br/></font>"

    /** 一个单元格：内部同时存在简略版与详细版两个 div（教务系统实际输出） */
    private fun cell(vararg blocks: Pair<String, String>): String {
        val simple = blocks.joinToString("----------------------<br>") { it.first }
        val detail = blocks.joinToString("---------------------<br>") { it.second }
        return "<td width=\"123\" align=\"center\" valign=\"top\">" +
            "<div id=\"s\" class=\"kbcontent1\">$simple</div>" +
            "<div id=\"d\" style=\"display: none;\" class=\"kbcontent\">$detail</div>" +
            "</td>"
    }

    private fun emptyCell(): String =
        "<td width=\"123\" align=\"center\" valign=\"top\">" +
            "<div class=\"kbcontent1\">&nbsp;</div>" +
            "<div class=\"kbcontent\" style=\"display: none;\">&nbsp;</div>" +
            "</td>"

    private fun buildTable(rows: List<List<String>>): String {
        val sb = StringBuilder()
        sb.append("<html><body><table id=\"kbtable\">")
        sb.append("<tr><th>&nbsp;</th>")
        listOf("星期一", "星期二", "星期三", "星期四", "星期五", "星期六", "星期日")
            .forEach { sb.append("<th>$it</th>") }
        sb.append("</tr>")
        rows.forEachIndexed { index, cells ->
            sb.append("<tr><th>第${index + 1}大节&nbsp;<br/>08:30-10:05</th>")
            cells.forEach { sb.append(it) }
            sb.append("</tr>")
        }
        sb.append("</table></body></html>")
        return sb.toString()
    }

    // ===== 真实样本：2026-2027-1 学期理论课表节选 =====

    private val sampleTable = buildTable(
        listOf(
            // 第1大节
            listOf(
                cell(
                    simpleBlock("数据结构", "2-16", "1507") to
                        detailBlock("数据结构", "谭娟", "2-16", "01-02节", "1507")
                ),
                cell(
                    simpleBlock("大学英语(三)", "1,3,5,7,9-16", "2306") to
                        detailBlock("大学英语(三)", "万辉", "1,3,5,7,9-16", "01-02节", "2306"),
                    simpleBlock("大学英语(三)", "2,4,6,8", "1211") to
                        detailBlock("大学英语(三)", "万辉", "2,4,6,8", "01-02节", "1211")
                ),
                emptyCell(),
                cell(
                    simpleBlock("毛泽东思想和中国特色社会主义理论体系概论", "1-16", "1206") to
                        detailBlock("毛泽东思想和中国特色社会主义理论体系概论", "许祖华", "1-16", "01-02节", "1206")
                ),
                cell(
                    simpleBlock("Java程序设计", "1-16", "1401") to
                        detailBlock("Java程序设计", "樊中奎", "1-16", "01-02节", "1401")
                ),
                emptyCell(),
                emptyCell()
            ),
            // 第2大节
            listOf(
                emptyCell(),
                cell(
                    simpleBlock("数据结构", "2,4,6,8,10,12,14,16", "三教3324") to
                        detailBlock("数据结构", "谭娟", "2,4,6,8,10,12,14,16", "03-04节", "三教3324"),
                    simpleBlock("数据结构", "3,5,7,9,11,13,15", "1508") to
                        detailBlock("数据结构", "谭娟", "3,5,7,9,11,13,15", "03-04节", "1508")
                ),
                emptyCell(),
                emptyCell(),
                emptyCell(),
                emptyCell(),
                emptyCell()
            ),
            // 第3大节
            List(7) { emptyCell() },
            // 第4大节
            listOf(
                emptyCell(),
                emptyCell(),
                emptyCell(),
                cell(
                    simpleBlock("Java程序设计", "2,4,6,8,10,12,14,16", "三教3331") to
                        detailBlock("Java程序设计", "樊中奎", "2,4,6,8,10,12,14,16", "07-08节", "三教3331")
                ),
                emptyCell(),
                emptyCell(),
                emptyCell()
            )
        )
    )

    @Test
    fun `单双周 - 大学英语只在不连续周次生成`() {
        val result = TimetableParser.parse(sampleTable)
        assertTrue(result.message, result.success)

        val room2306 = result.courses
            .filter { it.name == "大学英语(三)" && it.classroom == "2306" }
            .map { it.weekNumber }
            .distinct()
            .sorted()
        val room1211 = result.courses
            .filter { it.name == "大学英语(三)" && it.classroom == "1211" }
            .map { it.weekNumber }
            .distinct()
            .sorted()

        assertEquals(listOf(1, 3, 5, 7, 9, 10, 11, 12, 13, 14, 15, 16), room2306)
        assertEquals(listOf(2, 4, 6, 8), room1211)
    }

    @Test
    fun `单双周 - 双周教室的课程不能出现在单周`() {
        val result = TimetableParser.parse(sampleTable)
        assertTrue(result.success)

        assertFalse(
            "第2周不应有 2306 教室的大学英语(三)",
            result.courses.any {
                it.name == "大学英语(三)" && it.classroom == "2306" && it.weekNumber == 2
            }
        )
        assertFalse(
            "第1周不应有 1211 教室的大学英语(三)",
            result.courses.any {
                it.name == "大学英语(三)" && it.classroom == "1211" && it.weekNumber == 1
            }
        )
        assertFalse(
            "第1周不应有任何大学英语(三)以外的双周课程",
            result.courses.any { it.classroom == "三教3324" && it.weekNumber == 1 }
        )
    }

    @Test
    fun `单双周 - 数据结构实验与讲课分别按各自周次生成`() {
        val result = TimetableParser.parse(sampleTable)
        assertTrue(result.success)

        val lab = result.courses
            .filter { it.name == "数据结构" && it.classroom == "三教3324" }
            .map { it.weekNumber }.distinct().sorted()
        val lecture = result.courses
            .filter { it.name == "数据结构" && it.classroom == "1508" }
            .map { it.weekNumber }.distinct().sorted()

        assertEquals(listOf(2, 4, 6, 8, 10, 12, 14, 16), lab)
        assertEquals(listOf(3, 5, 7, 9, 11, 13, 15), lecture)
    }

    @Test
    fun `同一单元格的简略版与详细版div不能重复生成课程`() {
        val result = TimetableParser.parse(sampleTable)
        assertTrue(result.success)

        // 15(数据结构2-16) + 12 + 4(大学英语) + 16(毛概) + 16(Java1-16)
        // + 8 + 7(数据结构第2大节) + 8(Java第4大节) = 86
        assertEquals(86, result.courses.size)

        // 同一个课程实例(组+周次)只能出现一次
        val instanceIds = result.courses.map { it.courseInstanceId }
        assertEquals(instanceIds.size, instanceIds.distinct().size)
    }

    @Test
    fun `课程名 教师 教室 星期 节次解析正确`() {
        val result = TimetableParser.parse(sampleTable)
        assertTrue(result.success)

        val ds = result.courses.first { it.name == "数据结构" && it.classroom == "1507" }
        assertEquals("谭娟", ds.teacher)
        assertEquals(1, ds.dayOfWeek)          // 星期一
        assertEquals(1, ds.startPeriod)        // [01-02节]
        assertEquals(2, ds.endPeriod)

        val java = result.courses.first { it.classroom == "三教3331" }
        assertEquals("Java程序设计", java.name)
        assertEquals("樊中奎", java.teacher)
        assertEquals(4, java.dayOfWeek)        // 星期四
        assertEquals(7, java.startPeriod)      // [07-08节]
        assertEquals(8, java.endPeriod)

        // 不能把教师名当成课程名
        assertTrue(result.courses.none { it.name == "谭娟" || it.name == "万辉" })
    }

    @Test
    fun `周次表达式解析 - 保留单双周`() {
        assertEquals(
            listOf(1, 3, 5, 7, 9, 10, 11, 12, 13, 14, 15, 16),
            TimetableParser.parseWeekExpression("1,3,5,7,9-16(周)")
        )
        assertEquals(
            listOf(2, 4, 6, 8),
            TimetableParser.parseWeekExpression("2,4,6,8(周)[01-02节]")
        )
        assertEquals(
            (2..16).toList(),
            TimetableParser.parseWeekExpression("数据结构 谭娟 2-16(周)[01-02节] 1507 (讲课)")
        )
        assertEquals((1..16).toList(), TimetableParser.parseWeekExpression("第1-16周"))
        assertEquals(listOf(1, 2, 3, 5, 7, 8, 9), TimetableParser.parseWeekExpression("1-3,5,7-9周"))
        assertEquals(listOf(20), TimetableParser.parseWeekExpression("20"))
        assertEquals(emptyList<Int>(), TimetableParser.parseWeekExpression(""))
        assertEquals(emptyList<Int>(), TimetableParser.parseWeekExpression("无周次信息"))
    }

    @Test
    fun `纯文本导入 - 周次字段保留单双周`() {
        val text = buildString {
            append("课程:大学英语(三)\n")
            append("教师:万辉\n")
            append("地点:2306\n")
            append("星期:星期二\n")
            append("节次:1\n")
            append("周次:1,3,5,7,9-16\n")
            append("开始周:1\n")
            append("结束周:16\n")
            append("开始节:1\n")
            append("结束节:2\n")
            append("---\n")
        }
        val result = TimetableParser.parsePlainText(text)
        assertTrue(result.message, result.success)
        assertEquals(
            listOf(1, 3, 5, 7, 9, 10, 11, 12, 13, 14, 15, 16),
            result.courses.map { it.weekNumber }
        )
    }
}

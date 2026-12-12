package com.example.a8319schedule.data

import org.jsoup.Jsoup

/** 课程资料条目（文件或文件夹） */
data class CxMaterialItem(
    val name: String,
    /** 原始 type：zt=文件 / tch-courseware=教师课件 / afolder=文件夹 */
    val type: String,
    val dataId: String,
    val objectId: String,
    val downloadable: Boolean,
    /** 列表缩略图（部分文件有） */
    val thumbUrl: String
) {
    val isFolder: Boolean get() = type == "afolder" || type == "tch-courseware"
    val isCourseware: Boolean get() = type == "tch-courseware"
}

/** 资料浏览的一层（用于返回栈） */
data class MaterialLevel(
    val title: String,
    val items: List<CxMaterialItem>,
    /** 该层对应的文件夹 dataId；根目录为空 */
    val dataId: String = "",
    val dataName: String = ""
)

/**
 * 课程资料解析器。
 *
 * 接口：
 *   mooc2-ans.chaoxing.com/mooc2-ans/coursedata/stu-datalist
 *   ?courseid&clazzid&cpi&ut=s&t={ms}&stuenc={课程页 stuenc}
 *
 * HTML 结构：每个条目是一个 `<ul class="dataBody_td">`，属性里带数据：
 *   dataname="名称" type="zt|afolder|tch-courseware" id="dataId"
 *   isdown="0|1" objectid="云盘objectId" url="缩略图"
 */
object ChaoxingMaterialParser {

    fun parse(html: String): List<CxMaterialItem> {
        val doc = Jsoup.parse(html)
        return doc.select("ul.dataBody_td").mapNotNull { ul ->
            val name = ul.attr("dataname").trim()
            val type = ul.attr("type").trim()
            // 教师课件虚拟夹没有 dataname，从内部链接文本取
            val realName = name.ifBlank {
                ul.selectFirst("a.rename_title")?.text()?.trim().orEmpty()
            }
            if (realName.isBlank()) return@mapNotNull null

            CxMaterialItem(
                name = realName,
                type = type,
                dataId = ul.attr("id").trim(),
                objectId = ul.attr("objectid").trim(),
                downloadable = ul.attr("isdown").trim() == "1",
                thumbUrl = ul.attr("url").trim().replace("&amp;", "&")
            )
        }
    }

    /** 拼下载地址 */
    fun downloadUrl(item: CxMaterialItem, courseId: String, classId: String, cpi: String): String =
        "https://mooc1.chaoxing.com/coursedata/downloadData" +
            "?dataId=${item.dataId}&classId=$classId&cpi=$cpi&courseId=$courseId&ut=s"

    /** 拼预览地址（走官方预览，带签名） */
    fun previewUrl(courseId: String, classId: String, cpi: String, dataId: String): String =
        "https://mooc2-ans.chaoxing.com/mooc2-ans/coursedata/get-preview-url" +
            "?dataId=$dataId&cpi=$cpi&clazzid=$classId&ut=s&courseid=$courseId"

    /** 根目录资料地址 */
    fun rootUrl(courseId: String, classId: String, cpi: String, stuenc: String): String =
        "https://mooc2-ans.chaoxing.com/mooc2-ans/coursedata/stu-datalist" +
            "?courseid=$courseId&clazzid=$classId&cpi=$cpi&ut=s" +
            "&t=${System.currentTimeMillis()}&stuenc=$stuenc"

    /** 子文件夹列表地址 */
    fun folderUrl(
        courseId: String, classId: String, cpi: String,
        dataId: String, dataName: String, stuenc: String
    ): String =
        "https://mooc2-ans.chaoxing.com/mooc2-ans/coursedata/stu-datalist" +
            "?courseid=$courseId&clazzid=$classId&cpi=$cpi&ut=s" +
            "&dataName=${java.net.URLEncoder.encode(dataName, "UTF-8")}" +
            "&dataId=$dataId&type=1&parent=&enc=$stuenc" +
            "&t=${System.currentTimeMillis()}&stuenc=$stuenc"
}

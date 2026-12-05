package com.astelle.app.domain.model

import java.time.LocalDate

/**
 * 心情五档。**不选也能写** —— 这是产品红线（不许拿打卡绑架人）。
 *
 * 枚举名就是落库的值（`DiaryEntryEntity.mood` 存 `name`）。
 * 中文名与 emoji 属于展示层，放 UI 那边映射，别把文案焊在领域层。
 */
enum class DiaryMood {
    HAPPY,
    OK,
    CALM,
    SAD,
    ANGRY,
    ;

    companion object {
        /** 库里存的是 name；脏数据（改名/手改库）一律当成「没选」，不让一条坏数据搞崩页面 */
        fun fromStorage(raw: String?): DiaryMood? =
            raw?.let { value -> entries.firstOrNull { it.name == value } }
    }
}

/**
 * 日记：一天一页。日期是主键语义 —— 同一天只有一条。
 *
 * [content] 是 **Markdown 源码**：编辑态写它，阅读态渲染它。
 */
data class DiaryEntry(
    val id: String,
    val date: LocalDate,
    val title: String = "",
    val content: String = "",
    val mood: DiaryMood? = null,
    val createdAt: Long,
    val updatedAt: Long,
) {
    /** 有没有「落字」。只有标题也算没写（日历格子表达的是那天有没有落字） */
    val isWritten: Boolean get() = content.isNotBlank()

    val displayTitle: String
        get() = title.trim().ifBlank {
            content.trim().lineSequence().firstOrNull().orEmpty().take(20)
        }
}

/**
 * 月报的两个数。口径统一在 SQL 里：只数「正文非空白」的天。
 */
data class DiaryMonthStats(
    val days: Int = 0,
    val chars: Int = 0,
)

/**
 * 日记的轻量投影（列表 / 方格用），**不含正文全文**。
 */
data class DiarySummary(
    val id: String,
    val date: LocalDate,
    val title: String = "",
    /** 正文开头 120 字 */
    val snippet: String = "",
    val charCount: Int = 0,
    val mood: DiaryMood? = null,
) {
    val displayTitle: String
        get() = title.trim().ifBlank {
            snippet.trim().lineSequence().firstOrNull().orEmpty().take(20)
        }
}

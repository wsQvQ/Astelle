package com.astelle.app.data.local

/**
 * 日记列表/方格用的**轻量投影** —— 和 [NoteSummaryRow] 同一个理由：
 * 正文可能很长，`SELECT *` 把全文读进 CursorWindow（约 2MB）会直接崩。
 * 这里只取开头 120 字当摘要 + 字数。
 */
data class DiarySummaryRow(
    val id: String,
    val epochDay: Long,
    val title: String,
    val snippet: String,
    val charCount: Int,
    val mood: String?,
)

/** 月报的两个数字。`days` 只数「有内容」的天（写完又清空 = 那天等于没写） */
data class DiaryStatsRow(
    val days: Int,
    val chars: Int,
)

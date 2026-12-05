package com.astelle.app.domain.model

/**
 * 回收站里的一条 —— 同样是**轻量投影**，不含正文全文。
 *
 * [deletedAt] 是删除时刻（epoch millis），列表按它倒序排，
 * 剩余天数由 [com.astelle.app.domain.logic.TrashLogic] 算，不在这里做时间运算。
 */
data class TrashSummary(
    val id: String,
    val title: String = "",
    /** 正文开头的一小段，不是全文 */
    val snippet: String = "",
    /** 正文字数（SQL length()，不是摘要长度） */
    val charCount: Int = 0,
    val deletedAt: Long,
) {
    /** 卡片第一行：标题为空时退回正文首行 */
    val displayTitle: String
        get() = title.trim().ifBlank { firstLine().take(24) }

    /** 卡片第二行：正文首行 */
    val preview: String
        get() = firstLine()

    private fun firstLine(): String =
        snippet.trim().lineSequence().firstOrNull().orEmpty()
}

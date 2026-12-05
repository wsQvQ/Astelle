package com.astelle.app.data.local

/**
 * [com.astelle.app.data.local.dao.NoteDao.observeTrash] 的查询结果行。
 *
 * 和 [NoteSummaryRow] 一样是摘要投影，**没有正文全文** —— 回收站列表也可能
 * 一下躺几十篇，`SELECT *` 把长正文读进 CursorWindow（约 2MB）会直接崩。
 *
 * 比普通摘要少了「置顶/收藏/分类」这些列表排序与分组要用的字段：
 * 回收站只按 [deletedAt] 倒序排，用的是它自己的那套。
 */
data class TrashSummaryRow(
    val id: String,
    val title: String,
    val snippet: String,
    val charCount: Int,
    val deletedAt: Long,
)

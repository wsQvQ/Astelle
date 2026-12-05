package com.astelle.app.domain.repository

import com.astelle.app.domain.model.Note
import com.astelle.app.domain.model.NoteSummary
import com.astelle.app.domain.model.TrashSummary
import kotlinx.coroutines.flow.Flow

interface NoteRepository {
    /**
     * 抽屉列表的数据源。只返回摘要投影，**不含正文全文** ——
     * 正文由 [getNote] 在真正打开某篇时才取，避免列表把超大行读进
     * SQLite 的 CursorWindow（约 2MB）直接崩溃。
     *
     * [query] 为空表示不过滤，否则标题或正文命中即算匹配（在 SQL 里做）。
     * 回收站里的笔记**永远不出现在这里**（`deletedAt IS NULL`）。
     */
    fun observeSummaries(query: String = ""): Flow<List<NoteSummary>>
    suspend fun getNote(id: String): Note?
    suspend fun upsert(note: Note)

    /** 移入回收站（软删除）：只打时间戳，不清图片副本 */
    suspend fun delete(id: String)

    /** 真删：删行 + 清图片副本（回收站里点「彻底删除」、以及空白草稿的自动清理） */
    suspend fun deleteForever(id: String)

    /* ── 回收站 ── */

    fun observeTrash(): Flow<List<TrashSummary>>
    fun observeTrashCount(): Flow<Int>

    /** 恢复：清掉时间戳回原位（分类归属一直没动，所以自动回原分类） */
    suspend fun restore(id: String)

    /** 彻底删除回收站里的单条（带二次确认由 UI 负责） */
    suspend fun purge(id: String)

    /** 清空回收站 */
    suspend fun purgeAll()

    /** 清理到期条目，返回清掉的篇数（App 启动与进回收站时各扫一次） */
    suspend fun purgeExpired(now: Long): Int

    /** 翻转置顶 / 收藏。不读全文，一条 UPDATE 搞定 */
    suspend fun togglePinned(id: String)
    suspend fun toggleFavorite(id: String)

    /** 移入 / 移出分类；[folderId] 传 null 即回到「未分类」。同样只走一条 UPDATE */
    suspend fun moveToFolder(id: String, folderId: String?)
}

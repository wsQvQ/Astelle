package com.astelle.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.astelle.app.data.local.NoteSummaryRow
import com.astelle.app.data.local.TrashSummaryRow
import com.astelle.app.data.local.entity.NoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {

    /**
     * 抽屉列表用的轻量投影。
     *
     * 这里**故意不写 `SELECT *`**：正文可能几十万字，把全文读进
     * CursorWindow（约 2MB）会抛 SQLiteBlobTooBigException，打开应用即崩。
     * 列表只需要「标题 + 一小段摘要 + 字数」，所以用 substr / length 在
     * SQL 里就裁掉，全文只在真正打开某篇笔记时才取。
     *
     * 搜索也下推到 SQL：`:query` 为空时不过滤，否则标题或正文命中。
     * （SQLite 的 LIKE 对 ASCII 默认不区分大小写，与原先的
     * `contains(ignoreCase = true)` 行为一致。）
     *
     * `:query` 必须先用 [com.astelle.app.data.local.escapeLikePattern] 转义过，
     * 否则用户输入 `%` 会匹配到所有笔记。`ESCAPE '\'` 与它是一对，别只改一边。
     */
    @Query(
        """
        SELECT id,
               title,
               substr(content, 1, 280) AS snippet,
               length(content) AS charCount,
               createdAt,
               updatedAt,
               mood,
               isPinned,
               isFavorite,
               isArchived,
               folderId
        FROM notes
        WHERE isArchived = 0
          AND deletedAt IS NULL
          AND (
                :query = ''
                OR title LIKE '%' || :query || '%' ESCAPE '\'
                OR content LIKE '%' || :query || '%' ESCAPE '\'
              )
        ORDER BY isPinned DESC, updatedAt DESC
        """
    )
    fun observeSummaries(query: String): Flow<List<NoteSummaryRow>>

    /**
     * 回收站列表：同样是**摘要投影**，绝不 `SELECT *`（正文可能几十万字）。
     * 按删除时间倒序 —— 刚删的排最前，符合「我刚删错了快给我」的直觉。
     */
    @Query(
        """
        SELECT id,
               title,
               substr(content, 1, 280) AS snippet,
               length(content) AS charCount,
               deletedAt
        FROM notes
        WHERE deletedAt IS NOT NULL
        ORDER BY deletedAt DESC
        """
    )
    fun observeTrash(): Flow<List<TrashSummaryRow>>

    /** 回收站里的篇数（设置页那一行的副标用） */
    @Query("SELECT COUNT(*) FROM notes WHERE deletedAt IS NOT NULL")
    fun observeTrashCount(): Flow<Int>

    /**
     * 软删除：只打时间戳，**不动行、不清图**。
     *
     * `deletedAt IS NULL` 这个条件让重复删除变成空操作（幂等）：
     * 已经进回收站的笔记再删一次，删除时间不会被刷新，30 天倒计时也不会被续命。
     */
    @Query("UPDATE notes SET deletedAt = :now WHERE id = :id AND deletedAt IS NULL")
    suspend fun softDelete(id: String, now: Long)

    /** 恢复：清掉时间戳即回原位（`folderId` 一直没动过，所以自动回原分类） */
    @Query("UPDATE notes SET deletedAt = NULL WHERE id = :id")
    suspend fun restore(id: String)

    /** 彻底删除单条（回收站里点「彻底删除」） */
    @Query("DELETE FROM notes WHERE id = :id AND deletedAt IS NOT NULL")
    suspend fun deleteTrashedById(id: String)

    /** 清空回收站 */
    @Query("DELETE FROM notes WHERE deletedAt IS NOT NULL")
    suspend fun deleteAllTrashed()

    /**
     * 到期的 id 列表 —— **只取 id，不取正文**。
     *
     * 到期清理要连带清图片，但算图片路径得看正文。若这里直接返回整行，
     * 一堆长笔记的全文会一起挤进 CursorWindow（约 2MB）→ 崩。
     * 所以分两步：先拿 id，再逐条 [contentOf]（单行读取，和原来删一篇的代价一样）。
     */
    @Query("SELECT id FROM notes WHERE deletedAt IS NOT NULL AND deletedAt < :cutoff")
    suspend fun trashedIdsBefore(cutoff: Long): List<String>

    /** 单条正文（清图用）。单行读取，不构成 CursorWindow 风险 */
    @Query("SELECT content FROM notes WHERE id = :id LIMIT 1")
    suspend fun contentOf(id: String): String?

    /**
     * 只取删除时间戳（不碰正文）。
     *
     * 保存前用来判断这篇是不是正躺在回收站里：`@Insert(REPLACE)` 是整行覆盖，
     * 会把 `deletedAt` 抹成 NULL —— 等于让一篇已删除的笔记凭空复活。
     */
    @Query("SELECT deletedAt FROM notes WHERE id = :id LIMIT 1")
    suspend fun deletedAtOf(id: String): Long?

    @Query("SELECT * FROM notes WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): NoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: NoteEntity)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteById(id: String)

    /**
     * 原地翻转。原先是「getById 读全文 → 取反 → 回写」，
     * 为了一个布尔值把整篇正文搬进内存，既浪费，也让置顶与正文大小无谓地绑在一起。
     *
     * **故意不碰 updatedAt**：它是「内容最后修改时间」。翻个标记就刷新它的话，
     * 排序（`ORDER BY isPinned DESC, updatedAt DESC`）会让笔记凭空跳到最前，
     * 看起来像被置顶了 —— 用户反馈过「点收藏也会置顶」，根因就是这个。
     */
    @Query("UPDATE notes SET isPinned = NOT isPinned WHERE id = :id")
    suspend fun togglePinned(id: String)

    @Query("UPDATE notes SET isFavorite = NOT isFavorite WHERE id = :id")
    suspend fun toggleFavorite(id: String)

    /** 移入 / 移出分类：folderId 传 null 即移出到「未分类」。同样不碰 updatedAt */
    @Query("UPDATE notes SET folderId = :folderId WHERE id = :id")
    suspend fun moveToFolder(id: String, folderId: String?)
}

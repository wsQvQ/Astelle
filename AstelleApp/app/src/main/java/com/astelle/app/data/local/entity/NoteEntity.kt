package com.astelle.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey val id: String,
    val title: String = "",
    val content: String = "",
    val createdAt: Long,
    val updatedAt: Long,
    val mood: String? = null,
    val isPinned: Boolean = false,
    val isFavorite: Boolean = false,
    val isArchived: Boolean = false,
    /** 所属分类；null = 未分类 */
    val folderId: String? = null,
    /**
     * 软删除时间（epoch millis）；null = 正常存活。
     *
     * 有值表示这篇在**回收站**里：所有列表 / 搜索查询都必须把它排除掉
     * （见 `NoteDao.observeSummaries` 的 `deletedAt IS NULL`）。
     * 到期的彻底删除才真的删行 + 清图片副本。
     *
     * ⚠️ 别复用上面的 `isArchived`：那个字段从建库起就没被用过，
     * 「归档」和「删除」是两回事，将来真做归档功能还要用它。
     */
    val deletedAt: Long? = null,
)

package com.astelle.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.astelle.app.data.local.DiaryStatsRow
import com.astelle.app.data.local.DiarySummaryRow
import com.astelle.app.data.local.entity.DiaryEntryEntity
import kotlinx.coroutines.flow.Flow

/**
 * 日记的数据出口。
 *
 * 三条口径贯穿全表，改 SQL 前先看这三条：
 *
 * 1. **列表/方格只取摘要投影**（`substr` + `length`），绝不 `SELECT *` —— 正文可能很长。
 * 2. **「写过」= 正文非空白**（`length(trim(content)) > 0`）。只填了标题不算写过，
 *    因为日历格子要表达的是「那天有没有落字」。
 * 3. 所有区间查询都用 `epochDay BETWEEN`，吃 `epochDay` 上的唯一索引。
 */
@Dao
interface DiaryDao {

    /** 某段日期内的摘要，日记倒序（最近的在最上） */
    @Query(
        """
        SELECT id,
               epochDay,
               title,
               substr(content, 1, 120) AS snippet,
               length(content) AS charCount,
               mood
        FROM diary_entries
        WHERE epochDay BETWEEN :from AND :to
        ORDER BY epochDay DESC
        """
    )
    fun observeRange(from: Long, to: Long): Flow<List<DiarySummaryRow>>

    /**
     * 某段日期里**真的写了字**的那些天（只要 epochDay，不碰正文）。
     * 日历格子、连续天数、月报的「篇数」都从这一条算 —— 口径只在这一个地方定义。
     */
    @Query(
        """
        SELECT epochDay FROM diary_entries
        WHERE epochDay BETWEEN :from AND :to
          AND length(trim(content)) > 0
        ORDER BY epochDay ASC
        """
    )
    fun observeWrittenDays(from: Long, to: Long): Flow<List<Long>>

    /** 月报两个数：篇数 / 字数。同样只数「写了字」的那天 */
    @Query(
        """
        SELECT COUNT(*) AS days, COALESCE(SUM(length(content)), 0) AS chars
        FROM diary_entries
        WHERE epochDay BETWEEN :from AND :to
          AND length(trim(content)) > 0
        """
    )
    fun observeStats(from: Long, to: Long): Flow<DiaryStatsRow>

    @Query("SELECT * FROM diary_entries WHERE epochDay = :epochDay LIMIT 1")
    suspend fun getByDay(epochDay: Long): DiaryEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DiaryEntryEntity)

    @Query("DELETE FROM diary_entries WHERE epochDay = :epochDay")
    suspend fun deleteByDay(epochDay: Long)
}

package com.astelle.app.domain.repository

import com.astelle.app.domain.model.DiaryEntry
import com.astelle.app.domain.model.DiaryMonthStats
import com.astelle.app.domain.model.DiarySummary
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

/**
 * 日记的数据出口。区间都用 `[from, to]` 闭区间（含两端）。
 *
 * 为什么所有查询都要带区间：日记会一直长下去，一次性读全表迟早要命。
 * 日历看当月、列表看最近 60 天、连续天数看当月 —— 每个用途只读自己要的那段。
 */
interface DiaryRepository {

    /** 摘要列表（倒序）。**不含正文全文** */
    fun observeSummaries(from: LocalDate, to: LocalDate): Flow<List<DiarySummary>>

    /** 「真的写了字」的那些天。日历格子、连续天数都吃这一条 */
    fun observeWrittenDays(from: LocalDate, to: LocalDate): Flow<Set<LocalDate>>

    fun observeMonthStats(from: LocalDate, to: LocalDate): Flow<DiaryMonthStats>

    /** 某天的日记（含全文）。没有就返回 null */
    suspend fun getEntry(day: LocalDate): DiaryEntry?

    suspend fun save(entry: DiaryEntry)

    suspend fun delete(day: LocalDate)
}

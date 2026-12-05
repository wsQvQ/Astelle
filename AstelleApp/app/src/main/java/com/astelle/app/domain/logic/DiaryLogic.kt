package com.astelle.app.domain.logic

import com.astelle.app.domain.model.DiaryMood
import java.time.LocalDate

/**
 * 日记页的**纯算术核**：月历范围、连续天数、心情比例。
 *
 * 一行数据库都不碰、一个 Android API 都不碰、也不读系统时钟 —— 全部靠入参推，
 * 这样这些口径能被单测钉死（日历最容易出错的地方就是"这个月多少天""跨月怎么算"）。
 */
object DiaryLogic {

    fun monthStart(date: LocalDate): LocalDate = date.withDayOfMonth(1)

    fun monthEnd(date: LocalDate): LocalDate = monthStart(date).plusMonths(1).minusDays(1)

    /** 这个月的格子要画几个（1~31） */
    fun daysInMonth(date: LocalDate): Int = monthEnd(date).dayOfMonth

    /** 月历第一格前面要空几格（周一为一周第一天，返回 0~6） */
    fun leadingBlanks(date: LocalDate): Int =
        (monthStart(date).dayOfWeek.value + 6) % 7

    /**
     * 未来日期不可写（2026-12-05 定）。日记是「记下今天」，提前写就变成计划了，
     * 和待办页撞车。
     */
    fun isWritable(day: LocalDate, today: LocalDate): Boolean = !day.isAfter(today)

    /**
     * 从这个月的「今天」往回数连续写了几天。
     *
     * 口径：**只在当月内数**（跨月不算 —— "上个月贡献了 8 天"这种数字读不懂）。
     * 今天没写则从昨天起算（还没到晚上，别急着把连胜清零）。
     */
    fun currentStreak(writtenDays: Collection<LocalDate>, today: LocalDate): Int {
        val set = writtenDays.toHashSet()
        val monthStart = monthStart(today)
        var cursor = if (today in set) today else today.minusDays(1)
        var streak = 0
        while (cursor >= monthStart && cursor in set) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    /** 当月最长连续段 */
    fun longestStreak(writtenDays: Collection<LocalDate>): Int {
        if (writtenDays.isEmpty()) return 0
        val sorted = writtenDays.distinct().sorted()
        var best = 1
        var run = 1
        for (i in 1 until sorted.size) {
            run = if (sorted[i].toEpochDay() == sorted[i - 1].toEpochDay() + 1) run + 1 else 1
            if (run > best) best = run
        }
        return best
    }

    /**
     * 心情比例（只统计选了心情的天）。
     * 返回按枚举顺序排列的「心情 → 篇数」，UI 拿它画比例条和图例。
     * 一篇都没有时返回空表 —— 让 UI 自己决定画不画，别在这里造 0 值。
     */
    fun moodCounts(moods: Collection<DiaryMood?>): List<Pair<DiaryMood, Int>> =
        DiaryMood.entries.mapNotNull { mood ->
            val n = moods.count { it == mood }
            if (n == 0) null else mood to n
        }
}

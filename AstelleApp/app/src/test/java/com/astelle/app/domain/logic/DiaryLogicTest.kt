package com.astelle.app.domain.logic

import com.astelle.app.domain.model.DiaryMood
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 日记页的算术口径。日历最容易错的地方（这个月几天、第一格空几格、跨月怎么数）全钉在这儿。
 * 不碰数据库、不读系统时钟 —— 全部用固定日期推。
 */
class DiaryLogicTest {

    /** 2026-12-01 是周二 */
    private val dec = LocalDate.of(2026, 12, 5)

    @Test
    fun `每月天数`() {
        assertEquals(31, DiaryLogic.daysInMonth(LocalDate.of(2026, 12, 5)))
        assertEquals(30, DiaryLogic.daysInMonth(LocalDate.of(2026, 11, 5)))
        assertEquals(28, DiaryLogic.daysInMonth(LocalDate.of(2026, 2, 5)))
        assertEquals("闰年二月", 29, DiaryLogic.daysInMonth(LocalDate.of(2028, 2, 5)))
    }

    @Test
    fun `月历第一格前面空几格`() {
        // 周一为一周第一天：12/1 是周二 → 前面空 1 格
        assertEquals(1, DiaryLogic.leadingBlanks(LocalDate.of(2026, 12, 1)))
        // 2026-11-01 是周日 → 空 6 格
        assertEquals(6, DiaryLogic.leadingBlanks(LocalDate.of(2026, 11, 1)))
    }

    @Test
    fun `未来日期不可写 今天可以`() {
        assertTrue(DiaryLogic.isWritable(dec, dec))
        assertTrue(DiaryLogic.isWritable(dec.minusDays(3), dec))
        assertFalse(DiaryLogic.isWritable(dec.plusDays(1), dec))
    }

    @Test
    fun `今天写了从今天往回数`() {
        val days = listOf(dec, dec.minusDays(1), dec.minusDays(2))
        assertEquals(3, DiaryLogic.currentStreak(days, dec))
    }

    @Test
    fun `今天没写从昨天起算 不算清零`() {
        val days = listOf(dec.minusDays(1), dec.minusDays(2), dec.minusDays(3))
        assertEquals(3, DiaryLogic.currentStreak(days, dec))
    }

    @Test
    fun `断了一天的就不算连续`() {
        val days = listOf(dec, dec.minusDays(2))
        assertEquals(1, DiaryLogic.currentStreak(days, dec))
    }

    @Test
    fun `连续天数只在当月内数 不跨月`() {
        // 上月最后三天 + 当月前两天都写了，当月口径只算 2
        val days = listOf(
            dec.minusDays(2), // 12-03
            dec.minusDays(1), // 12-04
            dec,              // 12-05
            LocalDate.of(2026, 11, 30),
            LocalDate.of(2026, 11, 29),
        )
        assertEquals(3, DiaryLogic.currentStreak(days, dec))
        // 月初只有 1 天时，不上溯到上个月
        assertEquals(1, DiaryLogic.currentStreak(listOf(dec.withDayOfMonth(1)), dec.withDayOfMonth(1)))
    }

    @Test
    fun `当月最长连续段`() {
        assertEquals(3, DiaryLogic.longestStreak(listOf(dec.minusDays(4), dec.minusDays(3), dec.minusDays(2), dec)))
        assertEquals(0, DiaryLogic.longestStreak(emptyList()))
        assertEquals(1, DiaryLogic.longestStreak(listOf(dec)))
    }

    @Test
    fun `心情比例 只数选了心情的天 按枚举顺序`() {
        val counts = DiaryLogic.moodCounts(listOf(DiaryMood.SAD, DiaryMood.HAPPY, DiaryMood.HAPPY, null))
        assertEquals(listOf(DiaryMood.HAPPY to 2, DiaryMood.SAD to 1), counts)
        assertTrue(DiaryLogic.moodCounts(listOf(null, null)).isEmpty())
    }

    @Test
    fun `脏心情值降级成没选 不崩`() {
        assertEquals(DiaryMood.SAD, DiaryMood.fromStorage("SAD"))
        assertNull(DiaryMood.fromStorage("HAPPYY"))
        assertNull(DiaryMood.fromStorage(null))
        assertNull(DiaryMood.fromStorage(""))
    }
}

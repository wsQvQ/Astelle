package com.astelle.app.domain.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 回收站保留期口径。纯算术，不碰数据库与系统时钟 —— 全部用固定的 [NOW] 推。
 *
 * 这些边界值都是「宁可多留，不可早杀」那条规矩的具体化：
 * 差一毫秒不算到期，剩一毫秒也显示「还有 1 天」。
 */
class TrashLogicTest {

    private val day = 24L * 60L * 60L * 1000L

    /** 固定一个时刻，避免测试跟着机器时钟飘 */
    private val now = 1_700_000_000_000L

    @Test
    fun `保留期是 30 天`() {
        assertEquals(30, TrashLogic.RETENTION_DAYS)
        assertEquals(30 * day, TrashLogic.retentionMillis())
    }

    @Test
    fun `刚删除的那一刻显示满 30 天`() {
        assertEquals(30, TrashLogic.remainingDays(now, now))
        assertEquals("还有 30 天", TrashLogic.remainingLabel(now, now))
    }

    @Test
    fun `删除一天后剩 29 天`() {
        assertEquals(29, TrashLogic.remainingDays(now - day, now))
    }

    @Test
    fun `只剩一毫秒也算一天 不显示 0`() {
        // 向上取整：剩 1 毫秒时若显示 0 天，等于提前宣告「没了」
        val almostExpired = now - TrashLogic.retentionMillis() + 1
        assertEquals(1, TrashLogic.remainingDays(almostExpired, now))
        assertFalse(TrashLogic.isExpired(almostExpired, now))
    }

    @Test
    fun `正好满 30 天这一刻还没到期`() {
        // cutoff 是「早于」才算过期，等于不算 —— 边界留给用户多一瞬
        val exactly30 = now - TrashLogic.retentionMillis()
        assertEquals(0, TrashLogic.remainingDays(exactly30, now))
        assertFalse(TrashLogic.isExpired(exactly30, now))
    }

    @Test
    fun `过了 30 天就是到期`() {
        val expired = now - TrashLogic.retentionMillis() - 1
        assertEquals(0, TrashLogic.remainingDays(expired, now))
        assertTrue(TrashLogic.isExpired(expired, now))
        assertEquals("即将清理", TrashLogic.remainingLabel(expired, now))
    }

    @Test
    fun `到期线就是 现在减 30 天`() {
        assertEquals(now - 30 * day, TrashLogic.cutoffMillis(now))
    }

    @Test
    fun `删除时间在未來时也不超过 30 天`() {
        // 用户手动改系统时间可能造出这种值，别让界面显示「还有 285 天」
        assertEquals(30, TrashLogic.remainingDays(now + 10 * day, now))
    }
}

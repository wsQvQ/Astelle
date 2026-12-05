package com.astelle.app.domain.logic

import kotlin.math.ceil

/**
 * 回收站的保留期口径 —— **纯算术，不碰数据库、不碰 Android、不碰时区**。
 *
 * 只做一件事：给定「删除时刻」和「现在」，算出还剩几天、是否已到期。
 * 文案拼接（「10月12日删除」）留给 UI 层，那里才该知道时区。
 *
 * 保留期取 30 天（2026-12-05 用户拍板）：
 * 7 天太短（出趟差回来就没了），永久保留等于把回收站变成垃圾场。
 */
object TrashLogic {

    /** 保留天数。改这里一处，清理和文案一起跟着变 */
    const val RETENTION_DAYS: Int = 30

    private const val DAY_MILLIS: Long = 24L * 60L * 60L * 1000L

    fun retentionMillis(): Long = RETENTION_DAYS.toLong() * DAY_MILLIS

    /**
     * 到期线：`deletedAt` **早于**这个时刻的，就该被彻底清掉。
     *
     * 用「删除时刻 + 保留期 < 现在」而不是按时钟日判断 —— 差一毫秒都算没到期，
     * 宁可多留一会儿，不要提前吞掉用户的东西。
     */
    fun cutoffMillis(now: Long): Long = now - retentionMillis()

    fun isExpired(deletedAt: Long, now: Long): Boolean = deletedAt < cutoffMillis(now)

    /**
     * 还剩几天。
     *
     * 刚删的那一刻给满 [RETENTION_DAYS] 天（不是 29），因为用户看到的应该是
     * 「还能放 30 天」，而不是「你怎么少了一天」。向上取整维持这个直觉：
     * 只剩最后 1 小时也显示「还有 1 天」，显示 0 天等于告诉他没了。
     */
    fun remainingDays(deletedAt: Long, now: Long): Int {
        val remaining = deletedAt + retentionMillis() - now
        if (remaining <= 0L) return 0
        val days = ceil(remaining.toDouble() / DAY_MILLIS).toInt()
        return days.coerceAtMost(RETENTION_DAYS)
    }

    /** 行尾副标的文案：「还有 27 天」/「今天到期」/ 已到期给 0 天那个边界 */
    fun remainingLabel(deletedAt: Long, now: Long): String {
        val days = remainingDays(deletedAt, now)
        return if (days <= 0) "即将清理" else "还有 $days 天"
    }
}

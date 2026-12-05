package com.astelle.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 日记：**一天一页**。
 *
 * 和 `notes` 是两个物种（见 `docs/design/16-diary-plan.md` §1）：
 * 随记是自由收件箱、不认日子；日记的日期是主键语义，一天只能有一条。
 *
 * [epochDay] 上的**唯一索引**不是装饰 —— 它是「一天一页」这条规矩在数据库里的兜底：
 * 万一哪天有人在代码里漏判、重复插入同一天，这一步会直接抛错，而不是悄悄多出一页。
 * （`epochDay` 用 `LocalDate.toEpochDay()`，与时区无关，外面按天比较都靠它。）
 */
@Entity(
    tableName = "diary_entries",
    indices = [Index(value = ["epochDay"], unique = true)],
)
data class DiaryEntryEntity(
    @PrimaryKey val id: String,
    /** 日期序号（LocalDate.toEpochDay）。一天一页，唯一 */
    val epochDay: Long,
    val title: String = "",
    /** Markdown 源码 —— 编辑态写它，阅读态渲染它 */
    val content: String = "",
    /** 心情：HAPPY/OK/CALM/SAD/ANGRY；null = 那天没选（允许） */
    val mood: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)

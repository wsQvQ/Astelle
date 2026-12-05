package com.astelle.app.ui.diary

import androidx.compose.ui.graphics.Color
import com.astelle.app.domain.model.DiaryMood

/**
 * 心情的**展示映射**（emoji / 中文名 / 编码色）。
 *
 * 为什么不放进 `DiaryMood` 枚举：枚举住在领域层，文案和配色属于 UI，
 * 混在一起以后换皮肤就得改数据层。
 *
 * ⚠️ 这几个色**不是主题色**，是「数据编码」（用户 2026-12-05 拍板：格子内染一点
 * 和月报比例条一样的颜色光晕）。所以它们固定不跟随明暗皮肤 ——
 * 深色下用同一组色，靠光晕 alpha 压暗来适配。
 */
private val MoodHappy = Color(0xFFB4651B) // 同 Accent
private val MoodOk = Color(0xFFC99A5F)
private val MoodCalm = Color(0xFFBFAE94)
private val MoodSad = Color(0xFF8FA0AE)
private val MoodAngry = Color(0xFFB4402F) // 同 Danger

val DiaryMood.emoji: String
    get() = when (this) {
        DiaryMood.HAPPY -> "😊"
        DiaryMood.OK -> "🙂"
        DiaryMood.CALM -> "😐"
        DiaryMood.SAD -> "😢"
        DiaryMood.ANGRY -> "😠"
    }

val DiaryMood.label: String
    get() = when (this) {
        DiaryMood.HAPPY -> "开心"
        DiaryMood.OK -> "还行"
        DiaryMood.CALM -> "平淡"
        DiaryMood.SAD -> "难过"
        DiaryMood.ANGRY -> "生气"
    }

/** 编码色：只用来画格子光晕和月报比例条 */
val DiaryMood.tint: Color
    get() = when (this) {
        DiaryMood.HAPPY -> MoodHappy
        DiaryMood.OK -> MoodOk
        DiaryMood.CALM -> MoodCalm
        DiaryMood.SAD -> MoodSad
        DiaryMood.ANGRY -> MoodAngry
    }

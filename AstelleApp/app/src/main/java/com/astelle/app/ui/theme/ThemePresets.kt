package com.astelle.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * 预设主题（2026-12-07）。
 *
 * 每个预设只定义**三个种子色**：纸、墨、强调。其余十一档色全部由它们推导 ——
 * 理由和 `Color.kt` 里 `AccentMist` 一样：**颜色只有一个来源**，
 * 以后调一个预设只需要改三个数，不会漏掉某个派生色。
 *
 * 深色版按"用强调色给黑面染一点色相"生成：暗底不是纯黑，是带该主题性格的近黑。
 * 这样六个预设切到深色不会全变成同一个黑。
 */
data class ThemePreset(
    val id: String,
    val name: String,
    /** 浅色模式的纸 */
    val paper: Color,
    /** 浅色模式的墨 */
    val ink: Color,
    /** 强调（印章/链接/选中） */
    val accent: Color,
) {
    fun colors(dark: Boolean): AstelleColors {
        val p = if (dark) lerp(Color.Black, accent, 0.055f) else paper
        val k = if (dark) lerp(Color.White, paper, 0.05f) else ink
        val a = if (dark) lerp(accent, Color.White, 0.22f) else accent
        return AstelleColors(
            paper = p,
            // 次级面：比纸深一档（深色下则再暗一点）
            paperWarm = if (dark) lerp(p, Color.Black, 0.22f) else lerp(p, k, 0.045f),
            divider = if (dark) lerp(p, k, 0.16f) else lerp(p, k, 0.12f),
            ink = k,
            inkSoft = lerp(k, p, 0.15f),
            muted = lerp(k, p, 0.42f),
            ghost = lerp(k, p, 0.62f),
            accent = a,
            accentBright = a,
            accentFill = lerp(p, a, if (dark) 0.18f else 0.16f),
            accentMist = lerp(p, a, if (dark) 0.14f else 0.08f),
            surfaceFloat = if (dark) lerp(p, k, 0.06f) else lerp(p, Color.White, 0.55f),
            dangerBg = lerp(p, Danger, if (dark) 0.18f else 0.10f),
            danger = Danger,
        )
    }
}

/** `brand` 用的是 `Color.kt` 里那套品牌色，不在这里重复定义 */
const val PRESET_BRAND = "brand"

val ThemePresets: List<ThemePreset> = listOf(
    ThemePreset("blossom", "樱花粉", Color(0xFFFBF2F3), Color(0xFF262022), Color(0xFFC06A7C)),
    ThemePreset("bay", "海湾蓝", Color(0xFFF1F5F8), Color(0xFF1B242B), Color(0xFF3E6E8E)),
    ThemePreset("meadow", "原野绿", Color(0xFFF3F6EC), Color(0xFF1E241B), Color(0xFF5D7A4A)),
    ThemePreset("autumn", "秋黄", Color(0xFFFAF3E4), Color(0xFF262118), Color(0xFFA87A22)),
    ThemePreset("graphite", "中性黑", Color(0xFFF4F4F2), Color(0xFF1B1B1B), Color(0xFF55555A)),
    ThemePreset("plain", "极简白", Color(0xFFFBFBFC), Color(0xFF1A1C20), Color(0xFF5C6B85)),
)

fun presetById(id: String?): ThemePreset? = ThemePresets.firstOrNull { it.id == id }

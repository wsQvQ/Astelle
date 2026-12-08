package com.astelle.app.data.settings

import android.content.Context
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf

/** 颜色模式（设置页「通用设置」，用户 10-10 指定三选项：浅色 / 深色 / 跟随系统） */
enum class ColorMode { LIGHT, DARK, SYSTEM }

/**
 * 偏好存储 v1：`SharedPreferences`（零新依赖 —— 构建离线，别引 DataStore）。
 *
 * 写入时同步 [ThemeModeHolder]，主题**选完即换**，不用重启。
 */
class SettingsStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("astelle_settings", Context.MODE_PRIVATE)

    var colorMode: ColorMode
        get() = runCatching {
            ColorMode.valueOf(prefs.getString(KEY_COLOR_MODE, ColorMode.LIGHT.name).orEmpty())
        }.getOrDefault(ColorMode.LIGHT)
        set(value) {
            prefs.edit().putString(KEY_COLOR_MODE, value.name).apply()
            ThemeModeHolder.mode.value = value
        }

    /**
     * 返回手势开关（10-10：接口先留，设置页的开关行下一批补）。
     * 预测性返回（Predictive Back）的 manifest 开关已就位；
     * 这个偏好以后接「手势返回」的启停。
     */
    var backGestureEnabled: Boolean
        get() = prefs.getBoolean(KEY_BACK_GESTURE, true)
        set(value) {
            prefs.edit().putBoolean(KEY_BACK_GESTURE, value).apply()
        }

    /** 动态取色（莫奈）开关。默认关 = 品牌色；API 31+ 才真的生效 */
    /** 玻璃动效：默认关，先最小试点（抽屉），稳了再谈全站 */
    var glassEffect: Boolean
        get() = prefs.getBoolean(KEY_GLASS, false)
        set(value) {
            prefs.edit().putBoolean(KEY_GLASS, value).apply()
            ThemeModeHolder.glassEffect.value = value
        }

    var themePreset: String
        get() = prefs.getString(KEY_THEME_PRESET, "brand").orEmpty()
        set(value) {
            prefs.edit().putString(KEY_THEME_PRESET, value).apply()
            ThemeModeHolder.themePreset.value = value
        }

    var dynamicColor: Boolean
        get() = prefs.getBoolean(KEY_DYNAMIC_COLOR, false)
        set(value) {
            prefs.edit().putBoolean(KEY_DYNAMIC_COLOR, value).apply()
            ThemeModeHolder.dynamicColor.value = value
        }

    /** 卡片默认密度：true = 默认收起（只留标题+日期） */
    var compactCardsDefault: Boolean
        get() = prefs.getBoolean(KEY_COMPACT_DEFAULT, false)
        set(value) {
            prefs.edit().putBoolean(KEY_COMPACT_DEFAULT, value).apply()
        }

    /** 图片压缩档位（10-10）：标准 / 高质量 / 省空间 */
    var imageQuality: ImageQuality
        get() = runCatching {
            ImageQuality.valueOf(prefs.getString(KEY_IMAGE_QUALITY, ImageQuality.STANDARD.name).orEmpty())
        }.getOrDefault(ImageQuality.STANDARD)
        set(value) {
            prefs.edit().putString(KEY_IMAGE_QUALITY, value.name).apply()
        }

    /**
     * 玻璃材质开关（10-11 归档：`archive/glass-material-20261011`）。
     * 字段留着给将来接回时用；现在设置页的按钮是停用态（点击只弹「开发中」）。
     */
    var glassMenus: Boolean
        get() = prefs.getBoolean(KEY_GLASS_MENUS, false)
        set(value) {
            prefs.edit().putBoolean(KEY_GLASS_MENUS, value).apply()
        }

    private companion object {
        const val KEY_COLOR_MODE = "colorMode"
        const val KEY_BACK_GESTURE = "backGestureEnabled"
        const val KEY_DYNAMIC_COLOR = "dynamicColor"
        const val KEY_THEME_PRESET = "themePreset"
        const val KEY_GLASS = "glassEffect"
        const val KEY_COMPACT_DEFAULT = "compactCardsDefault"
        const val KEY_IMAGE_QUALITY = "imageQuality"
        const val KEY_GLASS_MENUS = "glassMenus"
    }
}

/** 图片压缩档位：max 边长 / JPEG 质量（以「不明显变糊」为准的手感档） */
enum class ImageQuality(val maxDim: Int, val quality: Int) {
    HIGH(2400, 92),
    STANDARD(1600, 85),
    SAVING(1280, 78),
}

/** 全局可观察：MainActivity 启动时播种，设置页改它即实时生效 */
object ThemeModeHolder {
    val mode: MutableState<ColorMode> = mutableStateOf(ColorMode.LIGHT)

    /** 动态取色开关（同上，实时生效） */
    val dynamicColor: MutableState<Boolean> = mutableStateOf(false)

    /** 预设主题 id（同上，实时生效）。`brand` = 品牌原色 */
    val themePreset: MutableState<String> = mutableStateOf("brand")

    /** 玻璃动效开关（同上） */
    val glassEffect: MutableState<Boolean> = mutableStateOf(false)
}

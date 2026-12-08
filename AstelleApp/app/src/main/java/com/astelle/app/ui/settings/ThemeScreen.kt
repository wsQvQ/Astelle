package com.astelle.app.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.astelle.app.data.settings.SettingsStore
import com.astelle.app.data.settings.ThemeModeHolder
import com.astelle.app.ui.theme.AstelleColors
import com.astelle.app.ui.theme.LocalAstelleColors
import com.astelle.app.ui.theme.PRESET_BRAND
import com.astelle.app.ui.theme.ThemePresets
import com.astelle.app.ui.theme.presetById

/** 大屏上限宽，和设置页其它二级屏保持一致 */
private val ThemeContentMaxWidth = 720.dp

/**
 * 主题（2026-12-07，第一版只做「预设」）。
 *
 * 为什么先只做预设：自定义配色要么做成取色器（重，且很难保证对比度），
 * 要么做成"调一个色自动推导整张板"（需要 HCT/对比度约束，见 19 号文档）。
 * 先把**用户能一眼选、选了立刻好看**的那部分做出来，自定义留到下一版。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeScreen(onBack: () -> Unit) {
    val colors = LocalAstelleColors.current
    val context = LocalContext.current
    val store = remember { SettingsStore(context) }
    val current by ThemeModeHolder.themePreset

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.paperWarm)
            .navigationBarsPadding(),
    ) {
        TopAppBar(
            title = {
                Text("主题", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.ink)
            },
            navigationIcon = {
                QuietIconBtn(Icons.AutoMirrored.Outlined.ArrowBack, "返回", onBack)
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = ThemeContentMaxWidth).fillMaxWidth()) {
                SectionLabel("预设主题")
                ThemeGrid(
                    currentId = current,
                    onPick = { id -> store.themePreset = id },
                )
                Spacer(Modifier.height(20.dp))
                Text(
                    "自定义配色（取色器）下一版再做；现在先把能一眼选中的那部分做好。",
                    fontSize = 11.sp,
                    color = colors.muted,
                    modifier = Modifier.padding(bottom = 32.dp),
                )
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        fontSize = 12.sp,
        color = LocalAstelleColors.current.accent,
        modifier = Modifier.padding(top = 10.dp, bottom = 10.dp),
    )
}

/** 三列网格：一屏能看完六个预设 */
@Composable
private fun ThemeGrid(currentId: String, onPick: (String) -> Unit) {
    // 品牌色那一格没有 ThemePreset，单独塞进来
    val items = buildList {
        add(PRESET_BRAND to "默认纸感")
        ThemePresets.forEach { add(it.id to it.name) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { (id, name) ->
                    ThemeCard(
                        id = id,
                        name = name,
                        selected = id == currentId,
                        onPick = { onPick(id) },
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun ThemeCard(
    id: String,
    name: String,
    selected: Boolean,
    onPick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAstelleColors.current
    val interaction = remember { MutableInteractionSource() }
    // 预览色：预设按当前明暗推导；品牌直接用当前色板
    val preview: AstelleColors = remember(id, colors.paper) {
        if (id == PRESET_BRAND) colors else presetById(id)?.colors(false) ?: colors
    }
    val isDark = colors.paper.luminanceLike() < 0.4f
    val shown = if (id == PRESET_BRAND) colors else presetById(id)?.colors(isDark) ?: colors

    Column(
        modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colors.paper)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) colors.accent else colors.divider, RoundedCornerShape(14.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onPick)
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(contentAlignment = Alignment.Center) {
            RingSwatch(shown)
            if (selected) {
                Icon(
                    Icons.Outlined.Check,
                    contentDescription = "已选",
                    tint = shown.accent,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Text(
            name,
            fontSize = 12.sp,
            color = if (selected) colors.accent else colors.inkSoft,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

/** 环形色板：纸做底，墨 / 强调 / 浅强调各占一块扇形 —— 一眼看出这套色的性格 */
@Composable
private fun RingSwatch(c: AstelleColors) {
    Canvas(Modifier.size(46.dp)) {
        val d = size.minDimension
        val topLeft = Offset.Zero
        val sz = Size(d, d)
        drawArc(c.ink.copy(alpha = 0.85f), startAngle = 200f, sweepAngle = 120f, useCenter = true, topLeft = topLeft, size = sz)
        drawArc(c.accent, startAngle = 320f, sweepAngle = 110f, useCenter = true, topLeft = topLeft, size = sz)
        drawArc(c.accentMist, startAngle = 70f, sweepAngle = 130f, useCenter = true, topLeft = topLeft, size = sz)
        drawCircle(color = c.paper, radius = d * 0.30f)
        drawCircle(color = c.divider, radius = d * 0.30f, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1f))
    }
}

/** 粗判明暗：亮度够低就按深色推导预设（不追求色彩学精确，够分流就行） */
private fun Color.luminanceLike(): Float = (0.299f * red + 0.587f * green + 0.114f * blue)

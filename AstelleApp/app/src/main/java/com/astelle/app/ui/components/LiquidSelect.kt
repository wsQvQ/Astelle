package com.astelle.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.astelle.app.ui.theme.Accent
import com.astelle.app.ui.theme.Divider
import com.astelle.app.ui.theme.Ink
import com.astelle.app.ui.theme.LocalAstelleColors
import com.astelle.app.ui.theme.Muted
import com.astelle.app.ui.theme.Paper
import com.astelle.app.ui.theme.PaperWarm

/**
 * 液态选择器（2026-12-08，对标 liquidglass 的 Select）。
 *
 * 站点原话：
 * > The list and its button are **one liquid**:
 * > a neck stretches between them, thins and snaps.
 *
 * ── 这次为什么不会再飞出去 ──
 * 上一版用 `Popup` + 手算 `IntOffset`：Popup 的 offset 是**相对父容器**的，
 * 而我喂的是 `boundsInWindow()` 的窗口坐标，两套坐标系错位 → 控件飞到屏幕外。
 *
 * 这一版**完全不用绝对定位**：按钮、脖子、面板按顺序排在同一列里，
 * 面板靠"高度从 0 长起来"出现。没有任何坐标计算，就不可能错位。
 *
 * 代价：展开时下面的内容会被推下去（站点是浮在内容上的）。
 * 在设置页这种可滚动列表里，这个代价换来的是"绝对不会崩"，值。
 */
/**
 * 整行版本：图标 + 标题/副标题 + 右侧选择器 + 下方展开的面板。
 *
 * 为什么不让面板塞进 `SettingRow` 的 trailing：那会把**行**撑高，
 * 而行是垂直居中排的 —— 标签被顶到中间、面板沉到底，卡片里撑出一个大洞（实拍）。
 * 这里改成整块自上而下排：行高固定，面板接在行下面，整块长高。
 */
@Composable
fun LiquidSelectRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    options: List<String>,
    onPick: (Int) -> Unit,
) {
    val colors = LocalAstelleColors.current
    var open by remember { mutableStateOf(false) }
    val p = remember { Animatable(0f) }
    val rowH = 46.dp

    LaunchedEffect(open) {
        if (open) p.animateTo(1f, spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessLow))
        else p.animateTo(0f, spring(dampingRatio = 0.92f, stiffness = Spring.StiffnessMediumLow))
    }
    val v = p.value
    val panelH = rowH * options.size * v
    val neckFactor = when {
        v < 0.08f -> 0f
        v < 0.72f -> (v - 0.08f) / 0.64f
        else -> ((1f - v) / 0.28f).coerceIn(0f, 1f)
    }

    // 整块包一张纸卡：之前这一行是裸在页面底上的（SettingRow 自带卡片，
    // 换成自定义行后忘了补），实拍一眼就看出来没底
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.paper),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(76.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { open = !open }
                .padding(start = 18.dp, end = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.material3.Icon(
                icon,
                contentDescription = null,
                tint = colors.muted,
                modifier = Modifier.width(24.dp),
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontSize = 15.sp, color = colors.ink)
                Text(subtitle, fontSize = 12.sp, color = colors.muted, modifier = Modifier.padding(top = 3.dp))
            }
            // 箭头要看得见：14sp + 一小块暖底，不然用户不知道这里能点
            Box(
                Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(colors.paperWarm),
                contentAlignment = Alignment.Center,
            ) {
                Text("▾", fontSize = 12.sp, color = colors.muted)
            }
        }

        // 脖子：画在行与面板之间那条缝里
        if (neckFactor > 0.02f) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height((12.dp * neckFactor.coerceAtLeast(0.35f))),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .width((220.dp) * neckFactor)
                        .height((10.dp * neckFactor.coerceAtLeast(0.35f)))
                        .clip(RoundedCornerShape(percent = 50))
                        .background(colors.paper)
                        .border(1.dp, Divider.copy(alpha = 0.45f), RoundedCornerShape(percent = 50)),
                )
            }
        }

        if (panelH > 0.5.dp) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 38.dp, end = 14.dp)
                    .height(panelH)
                    .clip(RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)),
            ) {
                Column(Modifier.fillMaxWidth()) {
                    options.forEachIndexed { i, o ->
                        val selected = o == subtitle
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .height(rowH)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { onPick(i); open = false }
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                o,
                                fontSize = 13.sp,
                                color = if (selected) Accent else Ink,
                                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                            )
                            Spacer(Modifier.weight(1f))
                            if (selected) Text("✓", fontSize = 12.sp, color = Accent)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LiquidSelect(
    label: String,
    options: List<String>,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAstelleColors.current
    var open by remember { mutableStateOf(false) }
    val p = remember { Animatable(0f) }

    val rowH = 42.dp
    val panelWidth = 172.dp

    // 展开慢一档、收起快一档 —— 站点：open ≈590ms / close ≈420ms 的比例
    LaunchedEffect(open) {
        if (open) {
            p.animateTo(1f, spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessLow))
        } else {
            p.animateTo(0f, spring(dampingRatio = 0.92f, stiffness = Spring.StiffnessMediumLow))
        }
    }

    val v = p.value
    val panelH = rowH * options.size * v

    // 脖子：0.08 开始出现，0.72 之后迅速收细到 0 —— 收细那一下就是"断"
    val neckFactor = when {
        v < 0.08f -> 0f
        v < 0.72f -> (v - 0.08f) / 0.64f
        else -> ((1f - v) / 0.28f).coerceIn(0f, 1f)
    }

    Column(modifier, horizontalAlignment = Alignment.End) {
        // ① 按钮（胶囊）。展开时文字淡出，因为它"变成"了列表
        val interaction = remember { MutableInteractionSource() }
        Row(
            Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(PaperWarm)
                .clickable(interactionSource = interaction, indication = null) { open = !open }
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // 不淡出：面板长在按钮**下方**，按钮要一直在（站点里按钮是被菜单取代，
            // 我们不是那种结构，照搬会变成一个空胶囊）
            Text(label, fontSize = 13.sp, color = Ink)
            Spacer(Modifier.width(6.dp))
            Text("▾", fontSize = 10.sp, color = Muted)
        }

        // ② 脖子：一条会变细的连接。宽度随进度收窄，高度只有几 dp
        if (neckFactor > 0.02f) {
            Box(
                Modifier
                    .width((panelWidth * 0.34f) * neckFactor)
                    .height((10.dp * neckFactor.coerceAtLeast(0.3f)))
                    .clip(RoundedCornerShape(percent = 50))
                    .background(colors.paper)
                    .border(1.dp, Divider.copy(alpha = 0.5f), RoundedCornerShape(percent = 50)),
            )
        }

        // ③ 面板：高度从 0 长起来，形状和按钮同一套语言（16dp 圆角）
        if (panelH > 0.5.dp) {
            Box(
                Modifier
                    .width(panelWidth)
                    .height(panelH)
                    // clip 会在高度还不够时把内容裁掉，于是看起来是"长出来"而不是"淡出来"
                    .clip(RoundedCornerShape(16.dp))
                    .background(Paper)
                    .border(1.dp, Divider.copy(alpha = 0.7f), RoundedCornerShape(16.dp)),
            ) {
                Column(Modifier.fillMaxWidth()) {
                    options.forEachIndexed { i, o ->
                        val selected = o == label
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .height(rowH)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    onPick(i)
                                    open = false
                                }
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                o,
                                fontSize = 13.sp,
                                color = if (selected) Accent else Ink,
                                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                            )
                            Spacer(Modifier.weight(1f))
                            if (selected) Text("✓", fontSize = 12.sp, color = Accent)
                        }
                    }
                }
            }
        }
    }
}

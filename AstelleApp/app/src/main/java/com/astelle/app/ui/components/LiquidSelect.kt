package com.astelle.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.astelle.app.ui.theme.Accent
import com.astelle.app.ui.theme.Ink
import com.astelle.app.ui.theme.LocalAstelleColors
import com.astelle.app.ui.theme.Muted
import com.astelle.app.ui.theme.Paper
import com.astelle.app.ui.theme.PaperWarm
import kotlin.math.roundToInt

/**
 * 液态选择器（2026-12-08，对标 liquidglass 的 Select）。
 *
 * 站点原话：「The list and its button are **one liquid**: a neck stretches between them,
 * thins and snaps.」
 *
 * 也就是**按钮和列表不是两个东西**：展开时中间会拉出一条"脖子"，先粗、再细、
 * 最后一刻断开（snap），列表才成为独立的一块。收回时反过来。
 *
 * 这里不画玻璃材质，只复刻**形态与节奏**：
 *  - 一个进度 p（弹簧，会轻微过冲）
 *  - 列表高度 = 行数 × 行高 × p
 *  - 脖子宽度 = 按钮宽 × 收窄曲线（p 到 0.82 之后迅速归零 → 视觉上"断"）
 *  - 按钮与列表用同一个 Path 画，天然是一块
 */
@Composable
fun LiquidSelect(
    label: String,
    options: List<String>,
    onPick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAstelleColors.current
    val density = LocalDensity.current
    var open by remember { mutableStateOf(false) }
    var anchor by remember { mutableStateOf(Rect.Zero) }
    val p = remember { Animatable(0f) }

    val rowH = 44.dp
    val panelW = 168.dp

    // 展开/收起：弹簧带一点过冲，跟站点那种"倒过去"的手感对齐
    LaunchedEffect(open) {
        if (open) {
            p.animateTo(1f, spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow))
        } else {
            p.animateTo(0f, spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMedium))
        }
    }

    Box(modifier) {
        val interaction = remember { MutableInteractionSource() }
        Row(
            Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(PaperWarm)
                .onGloballyPositioned { anchor = it.boundsInWindow() }
                // 展开时按钮"变成"了列表，原来那颗先隐去（popup 里画一模一样的一颗）
                .alpha(if (p.value > 0.02f) 0f else 1f)
                .clickable(interactionSource = interaction, indication = null) { open = true }
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, fontSize = 13.sp, color = Ink)
            Spacer(Modifier.width(6.dp))
            Text("▾", fontSize = 11.sp, color = Muted)
        }

        if (p.value > 0f || open) {
            Popup(
                offset = IntOffset(anchor.left.roundToInt(), anchor.top.roundToInt()),
                properties = PopupProperties(focusable = true),
                onDismissRequest = { open = false },
            ) {
                LiquidSelectSurface(
                    progress = p.value,
                    buttonWidth = anchor.width,
                    buttonHeight = anchor.height,
                    panelWidth = with(density) { panelW.toPx() },
                    rowHeight = with(density) { rowH.toPx() },
                    rows = options.size,
                    label = label,
                    options = options,
                    onPick = { i -> onPick(i); open = false },
                )
            }
        }
    }
}

@Composable
private fun LiquidSelectSurface(
    progress: Float,
    buttonWidth: Float,
    buttonHeight: Float,
    panelWidth: Float,
    rowHeight: Float,
    rows: Int,
    label: String,
    options: List<String>,
    onPick: (Int) -> Unit,
) {
    val colors = LocalAstelleColors.current
    val dens = LocalDensity.current
    fun px2dp(v: Float) = with(dens) { v.toDp() }
    // 列表高度跟着进度长
    val panelH = rowHeight * rows * progress.coerceIn(0f, 1.05f)
    // 脖子：0.12 才开始出现，0.82 之后迅速收细到 0 —— 那一下就是"断"
    val neck = (buttonWidth * 0.42f) * when {
        progress < 0.12f -> 0f
        progress < 0.82f -> ((progress - 0.12f) / 0.70f)
        else -> ((1f - progress) / 0.18f).coerceIn(0f, 1f)
    }

    Box(
        Modifier
            .width(px2dp(panelWidth))
            .height(px2dp(buttonHeight + panelH + 4f)),
    ) {
        Canvas(Modifier.matchParentSize()) {
            val btnW = buttonWidth.coerceAtMost(size.width)
            val btnH = buttonHeight
            val r = btnH / 2f
            // 按钮靠右对齐（和原来那颗 pill 同一位置）
            val btnLeft = size.width - btnW
            val panelTop = btnH - 1f
            val panelLeft = size.width - panelWidth
            val radius = 16.dp.toPx()

            val path = Path()
            // ① 按钮（胶囊）
            path.addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    left = btnLeft, top = 0f, right = btnLeft + btnW, bottom = btnH,
                    radiusX = r, radiusY = r,
                ),
                androidx.compose.ui.graphics.Path.Direction.CounterClockwise,
            )
            // ② 脖子：从按钮底到列表顶的一条"液体桥"，宽度收窄
            if (neck > 0.5f) {
                val cx = size.width - btnW / 2f
                val half = neck / 2f
                path.addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        left = cx - half, top = btnH - 2f, right = cx + half, bottom = panelTop + 2f,
                        radiusX = half, radiusY = half,
                    ),
                    androidx.compose.ui.graphics.Path.Direction.CounterClockwise,
                )
            }
            // ③ 列表主体
            if (panelH > 1f) {
                path.addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        left = panelLeft, top = panelTop, right = panelLeft + panelWidth, bottom = panelTop + panelH,
                        radiusX = radius, radiusY = radius,
                    ),
                    androidx.compose.ui.graphics.Path.Direction.CounterClockwise,
                )
            }
            // 填充：一块液体，所以只画一次（不是三个形状）
            drawPath(path, color = colors.paper, alpha = 1f, style = Fill)
            // 极细高光边，让它有"表面"
            drawPath(
                path,
                color = Color.White.copy(alpha = 0.55f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()),
            )
        }

        // 按钮上的字：只在刚开始时可见，随进度淡出（站点：label softens and goes）
        Text(
            label,
            fontSize = 13.sp,
            color = Ink,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 12.dp, top = px2dp(buttonHeight / 2f - 9f))
                .alpha((1f - progress * 2.4f).coerceIn(0f, 1f)),
        )

        // 列表项：不做位移动画，只淡入（items stay where they are）
        if (panelH > 1f) {
            androidx.compose.foundation.layout.Column(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(top = px2dp(buttonHeight), start = px2dp(panelWidth - buttonWidth.coerceAtMost(panelWidth)))
                    .width(px2dp(panelWidth))
                    .alpha(((progress - 0.55f) / 0.45f).coerceIn(0f, 1f)),
            ) {
                options.forEachIndexed { i, o ->
                    val selected = o == label
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(px2dp(rowHeight))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { onPick(i) }
                            .padding(horizontal = 14.dp),
                    ) {
                        Text(
                            o,
                            fontSize = 13.sp,
                            color = if (selected) Accent else Ink,
                            modifier = Modifier.padding(top = 13.dp),
                        )
                    }
                }
            }
        }
    }
}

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
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.astelle.app.ui.theme.Accent
import com.astelle.app.ui.theme.Divider
import com.astelle.app.ui.theme.Ink
import com.astelle.app.ui.theme.LocalAstelleColors
import com.astelle.app.ui.theme.Muted
import com.astelle.app.ui.theme.Paper
import com.astelle.app.ui.theme.PaperWarm

/**
 * 液态选择器 · 只动按钮（2026-12-08 终版）
 *
 * 站点原文：
 * > The list and its button are **one liquid**: a neck stretches between them, thins and snaps.
 *
 * ── 这次和上几版的区别 ──
 * 上几版让**整行**长高（内容被推下去），那不是这个动效的意思。
 * 真正的行为是：**按钮自己浮起来变成菜单**，底下的内容一动不动。
 *
 * 所以必须用覆盖层。而上一次"崩飞"是因为把 `boundsInWindow()` 的窗口坐标
 * 直接喂给了 `Popup(offset=)`——那个 offset 是**相对父容器**的。
 * 这次用 `PopupPositionProvider`：它拿到的 `anchorBounds` 本身就是窗口坐标，
 * 直接返回同一个点即可，**没有任何手工换算**。
 */
@Composable
fun LiquidSelectRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    options: List<String>,
    onPick: (Int) -> Unit,
) {
    val colors = LocalAstelleColors.current
    var open by remember { mutableStateOf(false) }
    var triggerRect by remember { mutableStateOf(Rect.Zero) }

    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.paper)
            .height(76.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { open = true }
            .padding(start = 18.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = colors.muted, modifier = Modifier.width(24.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, color = colors.ink)
            Text(subtitle, fontSize = 12.sp, color = colors.muted, modifier = Modifier.padding(top = 3.dp))
        }
        // 触发器：一个小胶囊 + 箭头。与页面上其它胶囊同一套尺寸
        // 展开时它"变成"了菜单，所以隐去（下面那层画了一模一样的一颗）
        Box(
            Modifier
                .size(width = 40.dp, height = 28.dp)
                .onGloballyPositioned { triggerRect = it.boundsInWindow() }
                .alpha(if (open) 0f else 1f)
                .clip(RoundedCornerShape(999.dp))
                .background(PaperWarm)
                .border(1.dp, Divider.copy(alpha = 0.6f), RoundedCornerShape(999.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text("▾", fontSize = 12.sp, color = colors.muted)
        }
    }

    if (open && triggerRect != Rect.Zero) {
        Popup(
            // 关键：anchorBounds 就是窗口坐标，原样返回，绝不手算
            popupPositionProvider = remember(triggerRect) {
                object : PopupPositionProvider {
                    override fun calculatePosition(
                        anchorBounds: IntRect,
                        windowSize: IntSize,
                        layoutDirection: LayoutDirection,
                        popupContentSize: IntSize,
                    ): IntOffset = IntOffset(
                        // 右缘对齐：按钮右边 = 菜单右边，之后菜单往左长
                        anchorBounds.right - popupContentSize.width,
                        anchorBounds.top,
                    )
                }
            },
            properties = PopupProperties(focusable = true),
            onDismissRequest = { open = false },
        ) {
            LiquidBubble(
                triggerW = triggerRect.width,
                triggerH = triggerRect.height,
                options = options,
                selected = subtitle,
                onPick = { i -> onPick(i); open = false },
                onClose = { open = false },
            )
        }
    }
}

/**
 * 浮层本体：一颗按钮从原地"长"成菜单。
 *
 * 画法：按钮（胶囊）+ 脖子（宽度收窄）+ 列表（高度随进度长），
 * 三者**画在同一个 Path 里**，是"一块液体"而不是三个形状。
 * 进度走到 0.72 之后脖子迅速归零 —— 那一下就是 snap。
 */
@Composable
private fun LiquidBubble(
    triggerW: Float,
    triggerH: Float,
    options: List<String>,
    selected: String,
    onPick: (Int) -> Unit,
    onClose: () -> Unit,
) {
    val colors = LocalAstelleColors.current
    val density = LocalDensity.current
    val p = remember { Animatable(0f) }
    val panelW: Dp = 196.dp
    val rowH: Dp = 44.dp

    LaunchedEffect(Unit) {
        p.animateTo(1f, spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessLow))
    }

    val v = p.value
    val panelH = rowH * options.size * v
    // 脖子：起来时出现，末段迅速收细到 0（= 断开）
    val neck = when {
        v < 0.10f -> 0f
        v < 0.72f -> (v - 0.10f) / 0.62f
        else -> ((1f - v) / 0.28f).coerceIn(0f, 1f)
    }
    val gapH = 10.dp * neck.coerceAtLeast(0.001f)

    val pw = with(density) { panelW.toPx() }

    Box(
        Modifier
            .width(panelW)
            .height(with(density) { (triggerH + gapH.toPx() + panelH.toPx()).toDp() }),
    ) {
        // 上层画"液体"：按钮 + 脖子 + 面板，一个 Path 一次填充
        androidx.compose.foundation.Canvas(Modifier.matchParentSize()) {
            val r = triggerH / 2f
            // 按钮贴菜单右缘（和原来那颗 pill 同一位置）
            val btnLeft = size.width - triggerW
            val panelLeft = 0f
            val panelTop = triggerH + gapH.toPx()
            val radius = 16.dp.toPx()

            val path = androidx.compose.ui.graphics.Path()
            // ① 按钮
            path.addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    left = btnLeft, top = 0f, right = btnLeft + triggerW, bottom = triggerH,
                    radiusX = r, radiusY = r,
                ),
                androidx.compose.ui.graphics.Path.Direction.CounterClockwise,
            )
            // ② 脖子
            if (neck > 0.03f) {
                val cx = size.width - triggerW / 2f
                val half = (triggerW * 0.34f) * neck / 2f
                path.addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        left = cx - half, top = triggerH - 1f, right = cx + half, bottom = panelTop + 1f,
                        radiusX = half, radiusY = half,
                    ),
                    androidx.compose.ui.graphics.Path.Direction.CounterClockwise,
                )
            }
            // ③ 面板
            if (panelH > 1.dp) {
                path.addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
                        left = panelLeft, top = panelTop, right = panelLeft + size.width, bottom = panelTop + panelH.toPx(),
                        radiusX = radius, radiusY = radius,
                    ),
                    androidx.compose.ui.graphics.Path.Direction.CounterClockwise,
                )
            }
            drawPath(path, color = colors.paper)
            drawPath(
                path,
                color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.6f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()),
            )
        }

        // 列表项：不位移，只淡入（站点：items stay where they are）
        if (panelH > 1.dp) {
            Column(
                Modifier
                    .width(panelW)
                    .padding(top = with(density) { (triggerH + gapH.toPx()).toDp() })
                    .alpha(((v - 0.55f) / 0.45f).coerceIn(0f, 1f)),
            ) {
                options.forEachIndexed { i, o ->
                    val isOn = o == selected
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(rowH)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { onPick(i) }
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            o,
                            fontSize = 13.sp,
                            color = if (isOn) Accent else Ink,
                            fontWeight = if (isOn) FontWeight.Medium else FontWeight.Normal,
                        )
                        Spacer(Modifier.weight(1f))
                        if (isOn) Text("✓", fontSize = 12.sp, color = Accent)
                    }
                }
            }
        }

        // 点外面关
        Box(
            Modifier
                .matchParentSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose,
                ),
        )
    }
}

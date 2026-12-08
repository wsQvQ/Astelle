package com.astelle.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.astelle.app.ui.theme.LocalAstelleColors
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/**
 * 从锚点"长"出来的玻璃菜单（2026-12-08，对标 liquidglass 的 Menu）。
 *
 * 那个站点的原文：
 * > the edge that faces the menu runs ahead and the rest follows,
 * > so the glass pours towards its place instead of scaling up
 *
 * 所以这里**不是整体 scale**，而是**四条边各走各的弹簧**：
 * 朝向菜单的那条边先冲出去（stiffness 高、阻尼低），其余三条跟上来，
 * 玻璃看起来像被"倒"过去。圆角同时从"按钮的半高"过渡到 16dp。
 *
 * 内容不做位移，只在玻璃长到一半后淡入 —— 站点里也是"items stay where they are"。
 *
 * 做不到的部分（诚实说）：边缘折射、色散、镜面高光。那要 AGSL/RenderEffect 采背景，
 * 这里给的是"半透明玻璃 + 高光描边"的近似。
 */
@Composable
fun GlassGrowMenu(
    /** 锚点（按钮在窗口里的矩形）。null = 关着 */
    anchor: Rect?,
    width: Dp = 196.dp,
    itemHeight: Dp = 44.dp,
    itemCount: Int,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val density = LocalDensity.current
    val screenH = LocalConfiguration.current.screenHeightDp.dp
    val colors = LocalAstelleColors.current

    val w = with(density) { width.toPx() }
    val ih = with(density) { itemHeight.toPx() }

    // 四条边各一个动画量。初始 = 锚点矩形
    val left = remember { Animatable(0f) }
    val top = remember { Animatable(0f) }
    val right = remember { Animatable(0f) }
    val bottom = remember { Animatable(0f) }
    val grow = remember { Animatable(0f) }
    var laidOut by remember { mutableStateOf(false) }
    val rows = itemCount

    // 目标矩形：贴在锚点上方（抽屉里空间够），与锚点右缘对齐
    val targetTop = with(density) { (anchor?.top ?: 0f) - (ih * rows) - 8.dp.toPx() }
    val targetBottom = with(density) { (anchor?.top ?: 0f) - 8.dp.toPx() }
    val targetLeft = with(density) { (anchor?.left ?: 0f) + (anchor?.width ?: 0f) - w }

    LaunchedEffect(anchor, itemCount) {
        val a = anchor
        if (a == null) return@LaunchedEffect
        if (itemCount == 0) return@LaunchedEffect
        if (!laidOut) {
            // 第一次：直接落在锚点上，不要从 (0,0) 扑过来
            left.snapTo(a.left); top.snapTo(a.top); right.snapTo(a.right); bottom.snapTo(a.bottom)
            grow.snapTo(0f)
            laidOut = true
        }
        // 近边（上边）先走：stiffness 高、阻尼低 —— 会轻微过冲，像被抽出去
        val lead = spring<Float>(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow * 1.9f)
        val follow = spring<Float>(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)

        kotlinx.coroutines.coroutineScope {
            launch { top.animateTo(targetTop, lead) }
            launch { bottom.animateTo(targetBottom, lead) }
            launch { left.animateTo(targetLeft, follow) }
            launch { right.animateTo(targetLeft + w, follow) }
            launch { grow.animateTo(1f, tween(220, delayMillis = 40, easing = FastOutSlowInEasing)) }
        }
    }

    if (anchor == null || itemCount == 0) return

    val curW = (right.value - left.value).coerceAtLeast(1f)
    val curH = (bottom.value - top.value).coerceAtLeast(1f)
    val cornerPx = with(density) { 16.dp.toPx() } // 圆角：从"胶囊半高"过渡到纸卡
    val pillCorner = minOf(curW, curH) / 2f
    val corner = pillCorner + (cornerPx - pillCorner) * grow.value
    val shape = RoundedCornerShape(with(density) { corner.toDp() })

    Box(Modifier.fillMaxSize()) {
        // 轻遮罩：只为让点击外部能关，不做压暗（玻璃感靠玻璃本身）
        Box(
            Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        )
        Box(
            Modifier
                .offset { IntOffset(left.value.roundToInt(), top.value.roundToInt()) }
                .size(with(density) { curW.toDp() }, with(density) { curH.toDp() })
                .shadow(18.dp, shape, clip = false, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            colors.paper.copy(alpha = 0.90f),
                            colors.paper.copy(alpha = 0.80f),
                        ),
                    ),
                )
                .border(1.dp, Color.White.copy(alpha = 0.85f), shape)
                .padding(vertical = 6.dp),
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .alpha((grow.value - 0.35f).coerceIn(0f, 1f) / 0.65f),
            ) {
                content()
            }
        }
    }
}

/** 菜单里的一行：与 GlassMenu 的 MenuRow 视觉一致 */
@Composable
fun GlassGrowRow(label: String, onClick: () -> Unit) {
    val colors = LocalAstelleColors.current
    Box(
        Modifier
            .fillMaxSize()
            .height(44.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp),
    ) {
        androidx.compose.material3.Text(
            label,
            color = colors.ink,
            fontSize = 15.sp,
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}

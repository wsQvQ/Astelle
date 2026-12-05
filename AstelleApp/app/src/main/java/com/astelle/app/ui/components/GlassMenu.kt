package com.astelle.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import com.astelle.app.ui.theme.Divider
import com.astelle.app.ui.theme.Ink
import com.astelle.app.ui.theme.Muted
import com.astelle.app.ui.theme.SurfaceFloat

private val MenuShape = RoundedCornerShape(14.dp)
private val DialogShape = RoundedCornerShape(20.dp)

/**
 * 菜单弹层的窗口参数。
 *
 * ⚠️ 2026-12-05 的**教训**（改了三轮才稳定，别再动这个值）：
 *
 * - 为了治展开卡顿，我曾把它改成 `focusable = false`（去掉窗口焦点切换）。流畅是流畅了，
 *   但**菜单从此不拦截外面的点击** —— 点菜单外面时，菜单会收，可那一击同时也穿到下层：
 *   卡片被点开、抽屉被关掉。用户原话「点击屏幕任何地方都应该**仅**收回这个小菜单」。
 * - 所以这里必须保持 `focusable = true`：它才是让菜单"吃掉"外面那一击的开关。
 *   卡顿要靠别的手段治（下一步是窗口内浮层，完全不用 Popup），不是靠关焦点。
 */
private val MenuPopupProperties = PopupProperties(
    focusable = true,
    dismissOnClickOutside = true,
    dismissOnBackPress = true,
)

/**
 * 浮层菜单（MenuChrome 一贯口径：纸白 + 一圈描边 + 圆角 14dp）。
 *
 * ⚠️ 10-11：玻璃材质整条链**归档退役**（实验代码见分支
 * `archive/glass-material-20261011`，还有 bug，以后有空慢慢修）。
 * 这里只保留同名壳子——调用点零改动，产品里只剩原有材质。
 */
@Composable
fun GlassMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    properties: PopupProperties = MenuPopupProperties,
    content: @Composable ColumnScope.() -> Unit,
) {
    // `dismissOnBackPress = true` 已在窗口层接了返回键，这里不再自己挂 BackHandler
    // （两处都挂会互相抢，返回键第一次只关一半）。
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        shape = MenuShape,
        containerColor = SurfaceFloat,
        border = BorderStroke(1.dp, Divider),
        tonalElevation = 0.dp,
        // ⚠️ 0dp 而不是 8dp（2026-12-05）：展开动画期间每一帧都要重算一次 elevation 阴影，
        // 低端机第一帧就掉（坑账 27「逐帧 shadowElevation = 卡顿元凶」）。
        // 菜单本来就靠「纸白 + 1dp 描边」立起来，阴影不是它的语言，去掉反而更干净。
        shadowElevation = 0.dp,
        properties = properties,
        content = content,
    )
}

/**
 * 确认对话框（M3 AlertDialog 原味）。玻璃版同在
 * `archive/glass-material-20261011`。
 */
@Composable
fun GlassAlertDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    text: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable (() -> Unit)? = null,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        title = title,
        text = text,
        confirmButton = confirmButton,
        dismissButton = dismissButton ?: {},
        containerColor = SurfaceFloat,
        titleContentColor = Ink,
        textContentColor = Muted,
        shape = DialogShape,
        tonalElevation = 0.dp,
    )
}

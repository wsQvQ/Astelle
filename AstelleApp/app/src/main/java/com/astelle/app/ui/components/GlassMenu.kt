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
 * 菜单弹层的窗口参数：**不要焦点**。
 *
 * 2026-12-05：长按菜单弹出那一下一直卡。把 `shadowElevation` 归零没用，说明元凶不在阴影 ——
 * 在**窗口**。`focusable = true` 的 Popup 每次展开都要新建窗口 + 抢焦点，
 * 这一下是同步 IPC，低端机上就是一次看得见的顿。
 * 关掉焦点就没有这次切换；点外面关闭由 `dismissOnClickOutside` 负责（它走
 * FLAG_WATCH_OUTSIDE_TOUCH，与焦点无关），返回键由 [GlassMenu] 内部的 BackHandler 接。
 *
 * ⚠️ 如果哪天发现「点外面关不掉」，先怀疑这里 —— 那说明这台机器的
 * WATCH_OUTSIDE_TOUCH 没生效，把它改回 `focusable = true` 即可（只损失流畅度）。
 */
private val MenuPopupProperties = PopupProperties(
    focusable = false,
    dismissOnClickOutside = true,
    dismissOnBackPress = false,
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
    // 焦点式为 false 之后，返回键不再由 Popup 自己处理（Compose 的约定：
    // dismissOnBackPress 只对 focusable 的弹层生效）。所以这里自己接一条，
    // 注册晚于页面级 BackHandler，天然优先。
    if (expanded) {
        androidx.activity.compose.BackHandler { onDismissRequest() }
    }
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

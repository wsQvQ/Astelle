@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.astelle.app.ui.common

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * 让输入框把**光标所在的那一行**请求进可视区。
 *
 * 为什么需要它（2026-12-07 定位到的根因）：
 * - Compose 的输入框只在**光标移动**时自己滚；
 * - 输入法弹起只是**缩小视口**，不产生任何"光标移动"事件；
 * - 于是「点一个比键盘低的位置 → 键盘升起 → 光标立刻被盖住」这条路径上，
 *   没有任何人去请求滚动。之前只在每次按键时"碰巧"被带走，所以看着像修好了。
 *
 * 这个 holder 补的就是这一条：**视口变了（IME 出现）也主动 bringIntoView**，
 * 并且只请求"光标那一行附近"，不是整个字段 —— 字段比视口高时，请求整块只会对齐顶部，
 * 光标仍在下面（这也是上一版没修透的原因）。
 *
 * 前提：字段必须放在**可滚动的祖先**里（`verticalScroll` / `LazyColumn`），否则请求无处生效。
 */
@Stable
class CaretBringIntoView internal constructor() {
    internal val requester = BringIntoViewRequester()
    internal val layout = mutableStateOf<TextLayoutResult?>(null)

    /** 挂在输入框的 modifier 上 */
    val modifier: Modifier = Modifier.bringIntoViewRequester(requester)

    /** 交给输入框的 `onTextLayout` */
    fun onTextLayout(result: TextLayoutResult) {
        layout.value = result
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun rememberCaretBringIntoView(
    selection: TextRange,
    /**
     * 视口底部被**浮层**占掉的高度（首页那条浮动工具栏约 66dp）。
     * 不加这个值，光标会被滚到"视口底边"——正好藏在工具栏底下：
     * 用户 2026-12-07 实测「输入法不挡了，工具栏挡着了」。
     */
    bottomReserve: androidx.compose.ui.unit.Dp = 0.dp,
): CaretBringIntoView {
    val holder = remember { CaretBringIntoView() }
    val imeVisible = WindowInsets.isImeVisible
    val reservePx = with(androidx.compose.ui.platform.LocalDensity.current) { bottomReserve.toPx() }

    // 两个触发条件缺一不可：
    //  ① imeVisible —— 治疗「先点低位、再弹键盘」
    //  ② selection —— 治疗「一直打字往下沉」
    LaunchedEffect(imeVisible, selection.max) {
        val lr = holder.layout.value ?: return@LaunchedEffect
        // 键盘动画有 200ms 上下，等它落定再滚，否则滚的是旧高度
        if (imeVisible) delay(90)
        val offset = selection.max.coerceIn(0, lr.layoutInput.text.length)
        val caret = lr.getCursorRect(offset)
        val lineHeight = lr.multiParagraph.getLineHeight(lr.getLineForOffset(offset)).toFloat()
        holder.requester.bringIntoView(
            Rect(
                left = 0f,
                top = (caret.top - lineHeight).coerceAtLeast(0f),
                right = 0f,
                bottom = caret.bottom + lineHeight + reservePx,
            ),
        )
    }
    return holder
}

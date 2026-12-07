package com.astelle.app.ui.home

import android.text.Selection
import android.text.Spannable
import android.text.Spanned
import android.widget.TextView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import com.astelle.app.data.image.ImageLinks
import com.astelle.app.data.markdown.MarkdownAutoLink
import com.astelle.app.data.markdown.MarkdownCompat
import com.astelle.app.ui.theme.Accent
import com.astelle.app.ui.theme.Ink
import com.astelle.app.ui.theme.PaperWarm
import dev.jeziellago.compose.markdowntext.MarkdownText
import io.noties.markwon.ext.tables.TableRowSpan
import io.noties.markwon.image.AsyncDrawable
import io.noties.markwon.image.AsyncDrawableSpan

/**
 * 正文的真 Markdown 渲染。编辑器预览与导出图片共用这一份配置 ——
 * 导出的图长得和预览一模一样，是「所见即所得」的一部分。
 *
 * 规格：正文 16sp / 行高 1.75（docs/ui/01-home-screen.md §2.2）
 *
 * 三个刻意的选择：
 *  - linkColor = Accent
 *      链接用品牌橙。下划线保留库默认的开启状态：只靠颜色区分链接，
 *      对色盲用户不友好。
 *  - syntaxHighlightColor
 *      这个参数名有误导性，它实际就是 codeBackgroundColor
 *      （见库的 MardownCorePlugin.configureTheme）。库默认浅灰，
 *      和暖纸色板打架，故换成 PaperWarm。
 *  - enableSoftBreakAddsNewLine
 *      保持库默认的 true。笔记里按一次回车就该换行；若为 false，
 *      多行正文会被 Markdown 规则并成一整段。
 */
@Composable
internal fun MarkdownBody(
    markdown: String,
    modifier: Modifier = Modifier,
    /** 预览模式下可选中复制（用户要的「选中哪段复制哪段」）；导出画布用不到，关掉省事 */
    selectable: Boolean = false,
    /** 递增一次就清掉选区（用户：打开侧边栏时选中不该留着） */
    clearSelectionTick: Int = 0,
    /** 把图片 drawable 交出去：导出抓图前要等它们全部就绪（⑫，异步加载） */
    onImageDrawables: (List<AsyncDrawable>) -> Unit = {},
) {
    // 拿住底层 TextView：清选区要直接对它操作（MarkdownText 只给 set 的钩子）
    val textView = remember { mutableStateOf<TextView?>(null) }
    // 图片渲染（⑫）：compose-markdown 内部挂 CoilImagesPlugin；本地图片先解析成 file:// 再喂给它
    val context = LocalContext.current
    val imageLoader = remember(context) { ImageLoader.Builder(context).build() }
    LaunchedEffect(clearSelectionTick) {
        if (clearSelectionTick > 0) {
            val tv = textView.value ?: return@LaunchedEffect
            (tv.text as? Spanned)?.let { Selection.removeSelection(it as Spannable) }
            tv.clearFocus()
        }
    }
    MarkdownText(
        // 先过兼容性修补（表格前补空行之类）+ 图片路径解析，只影响显示、不动原文
        markdown = MarkdownCompat.render(
            // 裸网址 → [显示文本](网址)：Markwon 不认裸链接，且长网址会撑爆整行。
            // 只在渲染前这一步做，写进库的正文不受影响（2026-12-07）
            MarkdownAutoLink.apply(
                ImageLinks.resolveForDisplay(markdown, context.filesDir.absolutePath),
            ),
        ),
        modifier = modifier.fillMaxWidth(),
        linkColor = Accent,
        imageLoader = imageLoader,
        style = TextStyle(
            color = Ink,
            fontSize = 16.sp,
            lineHeight = 28.sp,
        ),
        syntaxHighlightColor = PaperWarm,
        isTextSelectable = selectable,
        beforeSetMarkdown = { tv, spanned ->
            textView.value = tv
            fixTableRelayout(tv, spanned)
            onImageDrawables(
                spanned.getSpans(0, spanned.length, AsyncDrawableSpan::class.java)
                    .map { it.drawable },
            )
        },
    )
}

/**
 * Markwon 表格（`markwon-ext-tables`）的行高 bug：`TableRowSpan` 的单元格排版
 * 在 `draw()` 里才创建，而行高在 `getSize()`（测量阶段）里取 —— 首轮测量时
 * `layouts` 还是空的，行高按**单行**算，单元格一换行就整行叠字（真机上
 * 「费用估算」那张表的说明列就是这么糊的）。
 *
 * 它自带的 `invalidator` 只调 `invalidate()`（重绘）而不 `requestLayout()`（重测），
 * 于是永远停在错误的行高上。这里把 invalidator 换成 `requestLayout()`：
 * 首轮绘制后触发第二轮测量，此时单元格排版已就绪，行高就正了；
 * 第二轮的 `height == maxHeight`，不会再触发，稳定不循环。
 */
private fun fixTableRelayout(textView: android.widget.TextView, spanned: android.text.Spanned) {
    spanned.getSpans(0, spanned.length, TableRowSpan::class.java).forEach { span ->
        span.invalidator { textView.requestLayout() }
    }
}

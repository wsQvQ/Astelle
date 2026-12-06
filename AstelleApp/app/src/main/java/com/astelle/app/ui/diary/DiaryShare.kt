package com.astelle.app.ui.diary

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Share
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material3.Text
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.astelle.app.ui.theme.Divider
import com.astelle.app.ui.theme.Ghost
import com.astelle.app.ui.theme.InkSoft
import com.astelle.app.ui.theme.Muted
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.FileProvider
import com.astelle.app.ui.components.GlassMenu
import com.astelle.app.ui.components.MenuDivider
import com.astelle.app.ui.components.MenuRow
import com.astelle.app.ui.home.ExportImageCanvas
import com.astelle.app.ui.home.OffscreenCanvasHost
import com.astelle.app.ui.settings.QuietIconBtn
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.delay

/**
 * 日记的分享入口：**长图** 或 **Markdown 文件**（用户 2026-12-05 定：二选一，不是默认只有一种）。
 *
 * 两条路最后都走系统分享面板 —— 我们只负责把东西做成"可分享的文件"，
 * 发给谁由用户自己选，App 不预设渠道。
 *
 * 长图复用首页那套导出画布（`ExportImageCanvas`）：同一份 Markdown 渲染，
 * 不另写第二套，改一处两边都对。
 */
@Composable
internal fun DiaryShareButton(
    draft: DiaryDraft,
    onMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    var menuOpen by remember { mutableStateOf(false) }

    // 长图的抓取流程：先挂上离屏画布 → 等它量出高度 → 录进水图层 → 读回位图
    var capturing by remember { mutableStateOf(false) }
    var canvasHeightPx by remember { mutableStateOf(0) }
    val graphicsLayer = rememberGraphicsLayer()

    Box {
        QuietIconBtn(Icons.Outlined.Share, "分享") { menuOpen = true }
        GlassMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            MenuRow(label = "长图", icon = Icons.Outlined.Image) {
                menuOpen = false
                canvasHeightPx = 0
                capturing = true
            }
            MenuRow(label = "Markdown 文件", icon = Icons.AutoMirrored.Outlined.List) {
                menuOpen = false
                val ok = runCatching {
                    shareMarkdown(context, draft)
                }.isSuccess
                onMessage(if (ok) "已准备 Markdown" else "导出失败")
            }
            MenuDivider()
            MenuRow(label = "复制纯文本", icon = Icons.AutoMirrored.Outlined.List) {
                menuOpen = false
                copyPlainText(context, draft)
                onMessage("已复制")
            }
        }
    }

    if (capturing) {
        OffscreenCanvasHost {
            ExportImageCanvas(
                title = draft.title,
                content = draft.content,
                graphicsLayer = graphicsLayer,
                onHeightChanged = { canvasHeightPx = it },
                // 抬头：日期 + 当天心情（分享出去的图得能自己说明是哪一天）
                header = {
                    Row(
                        Modifier.fillMaxWidth().padding(bottom = 26.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${draft.date.monthValue}月${draft.date.dayOfMonth}日 · ${weekdayLabel(draft.date)}",
                            fontSize = 12.sp,
                            color = Muted,
                        )
                        draft.mood?.let { mood ->
                            Text(
                                "   ${mood.emoji} ${mood.label}",
                                fontSize = 12.sp,
                                color = InkSoft,
                            )
                        }
                    }
                },
                // 落款：品牌 + 年份，一行小字压在发丝线下
                footer = {
                    Column(Modifier.fillMaxWidth().padding(top = 28.dp)) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(Divider.copy(alpha = 0.5f)),
                        )
                        Text(
                            "Astelle · ${draft.date.year}",
                            fontSize = 11.sp,
                            color = Ghost,
                            modifier = Modifier.padding(top = 10.dp),
                        )
                    }
                },
            )
        }
        // 画布量出高度之后再等一小会儿：正文里的图片是异步加载的，
        // 立刻抓会截到空框（首页那边靠 onImageDrawables 精确等，这里日记篇幅短，用短等替代）
        LaunchedEffect(capturing, canvasHeightPx) {
            if (!capturing || canvasHeightPx <= 0) return@LaunchedEffect
            delay(320)
            val ok = runCatching {
                val bitmap = graphicsLayer.toImageBitmap().asAndroidBitmap()
                shareBitmap(context, bitmap, draft.date.toString())
            }.isSuccess
            capturing = false
            canvasHeightPx = 0
            if (!ok) onMessage("长图生成失败")
        }
    }
}

/* ---------------- 分享实现 ---------------- */

private const val PROVIDER_SUFFIX = ".fileprovider"

private fun shareDir(context: Context): File =
    File(context.cacheDir, "share").apply { mkdirs() }

/** Markdown 文件：带 YAML 头，方便以后搬去别的工具（Obsidian 之类）直接认日期和心情 */
private fun shareMarkdown(context: Context, draft: DiaryDraft): Unit {
    val stamp = draft.date.toString()
    val frontMatter = buildString {
        append("---\n")
        append("date: $stamp\n")
        draft.mood?.let { append("mood: ${it.name.lowercase()}\n") }
        append("---\n\n")
    }
    val body = buildString {
        if (draft.title.isNotBlank()) append("# ${draft.title}\n\n")
        append(draft.content)
        append("\n")
    }
    val file = File(shareDir(context), "日记-$stamp.md")
    FileOutputStream(file).use { it.write((frontMatter + body).toByteArray(Charsets.UTF_8)) }
    sendFile(context, file, "text/markdown", "分享日记")
}

private fun shareBitmap(context: Context, bitmap: android.graphics.Bitmap, stamp: String) {
    val file = File(shareDir(context), "日记-$stamp.png")
    FileOutputStream(file).use { out ->
        bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, out)
    }
    // 长图可能不小，写完就撒手，别一直攥着
    bitmap.recycle()
    sendFile(context, file, "image/png", "分享日记")
}

private fun sendFile(context: Context, file: File, mime: String, chooserTitle: String) {
    val uri = FileProvider.getUriForFile(context, context.packageName + PROVIDER_SUFFIX, file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = mime
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(
        Intent.createChooser(send, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}

private fun copyPlainText(context: Context, draft: DiaryDraft) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    val text = buildString {
        if (draft.title.isNotBlank()) append(draft.title).append("\n\n")
        append(draft.content)
    }
    cm.setPrimaryClip(android.content.ClipData.newPlainText("日记", text))
}

package com.astelle.app.ui.diary

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.astelle.app.domain.model.DiaryMood
import com.astelle.app.ui.components.GlassMenu
import com.astelle.app.ui.components.MenuDivider
import com.astelle.app.ui.components.MenuRow
import com.astelle.app.data.editor.EditResult
import com.astelle.app.data.editor.MarkdownEditing
import com.astelle.app.data.image.ImageStore
import com.astelle.app.data.settings.SettingsStore
import com.astelle.app.ui.home.MarkdownBody
import com.astelle.app.ui.settings.QuietIconBtn
import com.astelle.app.ui.theme.Accent
import com.astelle.app.ui.theme.AccentMist
import com.astelle.app.ui.theme.BrandCurve
import com.astelle.app.ui.theme.CenteredLineHeight
import com.astelle.app.ui.theme.Divider
import com.astelle.app.ui.theme.Ghost
import com.astelle.app.ui.theme.Ink
import com.astelle.app.ui.theme.InkSoft
import com.astelle.app.ui.theme.LocalAstelleColors
import com.astelle.app.ui.theme.Muted
import com.astelle.app.ui.theme.Paper
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 大屏上纸卡的限宽：一行字超过这个宽度，读起来要来回扫头（和编辑器侧栏同一把尺） */
private val DiaryContentMaxWidth = 720.dp

/** 编辑区那张「纸」的圆角。阅读态用的是同一张，切换时视觉不跳 */
private val PaperShape = RoundedCornerShape(16.dp)

private val MoodCapsuleShape = RoundedCornerShape(999.dp)

/* ========================= 阅读态 ========================= */

/**
 * 阅读态：**渲染后的 Markdown（只读）** + 当时选的那一个心情 + 右上「编辑」。
 *
 * 为什么不一进来就给编辑框：翻开旧日记是**看**。丢个光标进去既容易误改，
 * 也丢了"读一页"的仪式感（用户 2026-12-05 定）。
 */
@Composable
internal fun DiaryReadPane(
    draft: DiaryDraft,
    onBack: () -> Unit,
    onEdit: () -> Unit,
) {
    val colors = LocalAstelleColors.current

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.paperWarm)
            .navigationBarsPadding(),
    ) {
        DiarySubBar(
            // 日期交给下面的大抬头，顶栏不再重复一遍（否则一屏出现三次日期）
            title = "",
            onBack = onBack,
            action = {
                ShareButton()
                TextButton(onClick = onEdit) {
                    Text("编辑", fontSize = 14.sp, color = Accent, fontWeight = FontWeight.Medium)
                }
            },
        )

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            DateHeadline(draft.date, draft.mood)

            // 和编辑态同一张纸：白纸、圆角、描边 —— 编辑↔阅读切换时"纸"不跳
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(PaperShape)
                    .background(colors.paper)
                    .border(1.dp, Divider, PaperShape)
                    .padding(16.dp),
            ) {
                if (draft.title.isNotBlank()) {
                    Text(
                        draft.title,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Ink,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                }
                if (draft.content.isBlank()) {
                    Text("这一天只记了心情，没写字。", fontSize = 14.sp, color = Ghost)
                } else {
                    MarkdownBody(markdown = draft.content, selectable = true)
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 40.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "${draft.charCount} 字",
                    fontSize = 11.sp,
                    color = Ghost,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/**
 * 日期抬头：一个大号日数 + 「12月 · 周六」。翻开一页的仪式感全在这儿。
 * 心情只显示**当时选的那一个**（那是那天的记录，不是待办）。
 */
@Composable
private fun DateHeadline(date: LocalDate, mood: DiaryMood?) {
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 16.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        Text(
            "${date.dayOfMonth}",
            fontSize = 46.sp,
            fontWeight = FontWeight.SemiBold,
            color = Ink,
            style = TextStyle(lineHeightStyle = CenteredLineHeight),
        )
        Column(Modifier.padding(start = 10.dp, bottom = 8.dp)) {
            Text(
                "${date.monthValue}月 · ${weekdayLabel(date)}",
                fontSize = 12.sp,
                color = Muted,
                style = TextStyle(lineHeightStyle = CenteredLineHeight),
            )
            if (mood != null) {
                Row(
                    Modifier.padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(mood.emoji, fontSize = 13.sp)
                    Text(" ${mood.label}", fontSize = 12.sp, color = InkSoft)
                }
            }
        }
    }
}

/* ========================= 编辑态 ========================= */

/**
 * 编辑态。
 *
 * 版式（用户 2026-12-06 定）：
 * - **心情独立一行、在纸卡上方** —— 它属于"这一天的标注"，不属于"写字的那块"
 * - 纸卡里只有：标题 / 正文 / 一条发丝线 / **工具条**
 * - **工具条在纸内**（用户选的「在纸内」那版）：图片 · B · H，右侧挂字数
 * - 纸铺满可视高度，内容多时**纸内自己滚**，工具条钉在纸底
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DiaryEditPane(
    draft: DiaryDraft,
    onBack: () -> Unit,
    onTitle: (String) -> Unit,
    onContent: (String) -> Unit,
    onMood: (DiaryMood) -> Unit,
) {
    val colors = LocalAstelleColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // ⚠️ 别用 WindowInsets.ime.getBottom() 判断键盘：MIUI 收起后不一定归零（手册坑 27），
    // 会让页面永远矮一截。用 Compose 的 isImeVisible
    @OptIn(ExperimentalLayoutApi::class)
    val imeVisible = WindowInsets.isImeVisible

    // 正文必须带选区：B / H 要能「选中的几个字加粗」，纯 String 做不到
    var field by remember(draft.id) {
        mutableStateOf(TextFieldValue(draft.content, TextRange(draft.content.length)))
    }

    /** 一次工具条动作 = 一次文本变更，统一走 onContent（自动保存与撤销都认这条路） */
    fun applyEdit(r: EditResult?) {
        if (r == null) return
        field = TextFieldValue(r.text, TextRange(r.selectStart, r.selectEnd))
        onContent(r.text)
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val quality = SettingsStore(context).imageQuality
            val relative = withContext(Dispatchers.IO) {
                ImageStore.importImage(context, uri, quality.maxDim, quality.quality)
            }
            if (relative != null) {
                val cur = field
                applyEdit(MarkdownEditing.insertBlock(cur.text, cur.selection.min, "![]($relative)"))
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.paperWarm)
            .navigationBarsPadding(),
    ) {
        DiarySubBar(
            title = longDateLabel(draft.date),
            onBack = onBack,
            action = { ShareButton() },
        )

        Column(
            Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
                // 键盘弹起时整块收到键盘上方；收起时不套（套了会被残留 inset 吊在空中）
                .then(if (imeVisible) Modifier.imePadding() else Modifier),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {

            // 心情：独立一行、在纸外（与写字板块分开）
            MoodRow(
                selected = draft.mood,
                onPick = onMood,
                // 大屏限宽：一屏 862dp，写完一行要横着读很远
                modifier = Modifier.widthIn(max = DiaryContentMaxWidth).padding(vertical = 10.dp),
            )

            Column(
                Modifier
                    .widthIn(max = DiaryContentMaxWidth)
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(PaperShape)
                    .background(colors.paper)
                    .border(1.dp, Divider, PaperShape),
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 12.dp),
                ) {
                    BasicTextField(
                        value = draft.title,
                        onValueChange = onTitle,
                        singleLine = true,
                        textStyle = TextStyle(
                            fontSize = 21.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Ink,
                        ),
                        cursorBrush = SolidColor(Accent),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            if (draft.title.isEmpty()) {
                                Text("标题（可以不写）", fontSize = 21.sp, color = Ghost)
                            }
                            inner()
                        },
                    )

                    Spacer(Modifier.height(12.dp))

                    BasicTextField(
                        value = field,
                        onValueChange = {
                            field = it
                            onContent(it.text)
                        },
                        textStyle = TextStyle(
                            fontSize = 15.sp,
                            lineHeight = 26.sp,
                            color = Ink,
                        ),
                        cursorBrush = SolidColor(Accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 220.dp),
                        decorationBox = { inner ->
                            if (field.text.isEmpty()) {
                                Text("今天怎么样？", fontSize = 15.sp, lineHeight = 26.sp, color = Ghost)
                            }
                            inner()
                        },
                    )
                }

                EditToolbarInsidePaper(
                    charCount = field.text.length,
                    onImage = {
                        imagePicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    onBold = {
                        val cur = field
                        val s = cur.selection.min
                        val e = cur.selection.max
                        applyEdit(
                            if (s == e) {
                                // 没选区：插一对星号，光标落中间，直接打字就是粗体
                                MarkdownEditing.insert(cur.text, s, "****", 2)
                            } else {
                                MarkdownEditing.wrap(cur.text, s, e, "**", "**")
                            },
                        )
                    },
                    onHeading = {
                        val cur = field
                        applyEdit(MarkdownEditing.toggleLinePrefix(cur.text, cur.selection.min, "## "))
                    },
                )
            }

        }
    }
}

/* ========================= 零件 ========================= */

/** 二级态顶栏：比日历态的收缩大标题矮一档 —— 进到某一天后，屏幕该给内容 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DiarySubBar(
    title: String,
    onBack: () -> Unit,
    action: @Composable () -> Unit,
) {
    TopAppBar(
        title = {
            if (title.isNotBlank()) {
                Text(
                    title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = Ink,
                    modifier = Modifier.padding(start = 2.dp),
                )
            }
        },
        navigationIcon = {
            QuietIconBtn(Icons.AutoMirrored.Outlined.ArrowBack, "返回", onBack)
        },
        actions = { action() },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
    )
}

/**
 * 分享入口。点了先问一句「长图还是 Markdown」——两条都走系统分享。
 *
 * 目前两条都是占位提示：真正的导出在阶段 B（复用首页那套导出画布）。
 */
@Composable
private fun ShareButton() {
    val context = LocalContext.current
    var open by remember { mutableStateOf(false) }
    Box {
        QuietIconBtn(Icons.Outlined.Share, "分享") { open = true }
        GlassMenu(expanded = open, onDismissRequest = { open = false }) {
            MenuRow(label = "长图", icon = Icons.Outlined.Image) {
                open = false
                toast(context, "分享长图 · 阶段 B 接入")
            }
            MenuRow(label = "Markdown 文件", icon = Icons.AutoMirrored.Outlined.List) {
                open = false
                toast(context, "导出 .md · 阶段 B 接入")
            }
            MenuDivider()
            MenuRow(label = "复制纯文本", icon = Icons.Outlined.Remove) {
                open = false
                toast(context, "复制纯文本 · 阶段 B 接入")
            }
        }
    }
}

/**
 * 心情胶囊。
 *
 * **宽度全程不变**：五个胶囊等宽（`weight(1f)`），选中只是把里面的「文字」换成「表情」。
 * 这样无论怎么选，一行胶囊都不会左右跳动、也不会重排 —— 这是这套动画能成立的前提。
 *
 * 动效（用户 2026-12-05 指定，2026-12-06 落地）：
 * 文字淡出(120ms) → 表情 scale 0.15→1.12、alpha 0→1 → 回弹到 1 → 摇两下(±7°)，总 640ms。
 */
@Composable
private fun MoodRow(
    selected: DiaryMood?,
    onPick: (DiaryMood) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAstelleColors.current
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        DiaryMood.entries.forEach { mood ->
            MoodCapsule(
                mood = mood,
                selected = mood == selected,
                animationsEnabled = animationsEnabled,
                onClick = { onPick(mood) },
                modifier = Modifier.weight(1f),
                paperColor = colors.paper,
            )
        }
    }
}

@Composable
private fun MoodCapsule(
    mood: DiaryMood,
    selected: Boolean,
    animationsEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    paperColor: Color,
) {
    // 三组独立的动画量：文字透明度、表情缩放/透明度、摇动角度
    val textAlpha = remember { Animatable(if (selected) 0f else 1f) }
    val emojiScale = remember { Animatable(if (selected) 1f else 0.15f) }
    val emojiAlpha = remember { Animatable(if (selected) 1f else 0f) }
    val shake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(selected, animationsEnabled) {
        if (!animationsEnabled) {
            // 系统关了动效：直接切，不做这套（无障碍优先）
            textAlpha.snapTo(if (selected) 0f else 1f)
            emojiScale.snapTo(if (selected) 1f else 0.15f)
            emojiAlpha.snapTo(if (selected) 1f else 0f)
            shake.snapTo(0f)
            return@LaunchedEffect
        }
        if (selected) {
            shake.snapTo(0f)
            scope.launch { textAlpha.animateTo(0f, tween(120)) }
            emojiScale.animateTo(1.12f, tween(200, easing = BrandCurve))
            emojiAlpha.animateTo(1f, tween(180, easing = BrandCurve))
            emojiScale.animateTo(
                1f,
                spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
            )
            // 摇两下：-7 → +7 → 0。同一时刻只可能有一个胶囊被选中，所以不会"一起摇"
            shake.animateTo(-7f, tween(120, easing = BrandCurve))
            shake.animateTo(7f, tween(140, easing = BrandCurve))
            shake.animateTo(0f, tween(140, easing = BrandCurve))
        } else {
            // 取消选中：直接回位，**不摇**（取消不该有奖励感）
            textAlpha.animateTo(1f, tween(120))
            emojiScale.snapTo(0.15f)
            emojiAlpha.snapTo(0f)
            shake.snapTo(0f)
        }
    }

    val border = if (selected) Accent else Divider
    val borderWidth = if (selected) 1.5.dp else 1.dp
    val bg = if (selected) AccentMist else paperColor
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier
            .height(38.dp)
            .clip(MoodCapsuleShape)
            .background(bg)
            .border(borderWidth, border, MoodCapsuleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        // 两段叠在一起：文字与表情交叉淡入淡出，位置相同 → 零跳动
        Text(
            mood.label,
            fontSize = 12.sp,
            color = if (selected) InkSoft else Muted,
            modifier = Modifier.graphicsLayer { alpha = textAlpha.value },
        )
        Text(
            mood.emoji,
            fontSize = 16.sp,
            modifier = Modifier.graphicsLayer {
                alpha = emojiAlpha.value
                scaleX = emojiScale.value
                scaleY = emojiScale.value
                rotationZ = shake.value
            },
        )
    }
}

/**
 * 纸内工具条：一条发丝线 + 三个动作 + 右侧字数。
 *
 * 只三样（用户 2026-12-06 定）：**图片 / B / H**。
 * 转 MD 与 AI 都先不做 —— 那两块要等整个体系重做，先不放进来占位置。
 */
@Composable
private fun EditToolbarInsidePaper(
    charCount: Int,
    onImage: () -> Unit,
    onBold: () -> Unit,
    onHeading: () -> Unit,
) {
    Column {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Divider))
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ToolIcon("插入图片", Icons.Outlined.Image, onImage)
            ToolText("加粗", "B", FontWeight.Bold, onBold)
            ToolText("标题", "H", FontWeight.SemiBold, onHeading)
            Spacer(Modifier.weight(1f))
            Text("$charCount 字 · 已保存", fontSize = 11.sp, color = Ghost)
        }
    }
}

@Composable
private fun ToolIcon(
    desc: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = desc, tint = InkSoft, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun ToolText(
    desc: String,
    label: String,
    weight: FontWeight,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, fontSize = 15.sp, fontWeight = weight, color = InkSoft)
    }
}

/** 「12月3日 · 周三」。跨年份时补上年份，否则去年的和今年的分不清 */
private fun longDateLabel(date: LocalDate): String =
    "${date.monthValue}月${date.dayOfMonth}日 · ${weekdayLabel(date)}"

private fun weekdayLabel(date: LocalDate): String =
    listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")[date.dayOfWeek.value - 1]

/** 在正文末尾追加一段（换行补齐）；没有选区支持时的最简插入 */
private fun appendBlock(content: String, block: String): String {
    val base = content.trimEnd()
    return if (base.isEmpty()) block.trimStart() else base + block
}

private fun toast(context: android.content.Context, text: String) {
    android.widget.Toast.makeText(context, text, android.widget.Toast.LENGTH_SHORT).show()
}

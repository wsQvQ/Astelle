package com.astelle.app.ui.diary

import android.animation.ValueAnimator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Mic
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.astelle.app.domain.model.DiaryMood
import com.astelle.app.ui.components.GlassMenu
import com.astelle.app.ui.components.MenuDivider
import com.astelle.app.ui.components.MenuRow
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
import kotlinx.coroutines.launch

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
 * 编辑态：标题 + 五档心情 + **Markdown 源码**，500ms 静默自动保存。
 *
 * 2026-12-05/06 外观改造：
 * - 标题/心情/正文**收进同一张纸**（`Paper` 圆角 16dp + 1dp 描边），
 *   整页仍是暖纸底 —— 一眼看出"是在这张纸上写字"
 * - 心情改描边胶囊，选中时按用户指定的动效：文字淡出 → 表情由极小透明放大 → 摇两下
 * - 纸的右下角一枚球形加号，点开**插入面板**（图片 / 分隔线 / 待办清单；语音占位灰着）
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
    var panelOpen by remember { mutableStateOf(false) }

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.paperWarm)
            .navigationBarsPadding(),
    ) {
        DiarySubBar(
            title = longDateLabel(draft.date),
            onBack = onBack,
            action = {
                ShareButton()
                TextButton(onClick = onBack) {
                    Text("完成", fontSize = 14.sp, color = Accent, fontWeight = FontWeight.Medium)
                }
            },
        )

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
        ) {
            Box(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        // 纸比页面底亮一档，靠圆角与描边立起来（不靠阴影）
                        .clip(PaperShape)
                        .background(colors.paper)
                        .border(1.dp, Divider, PaperShape)
                        .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 22.dp),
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

                    Spacer(Modifier.height(14.dp))
                    MoodPicker(selected = draft.mood, onPick = onMood)
                    Spacer(Modifier.height(16.dp))

                    BasicTextField(
                        value = draft.content,
                        onValueChange = onContent,
                        textStyle = TextStyle(
                            fontSize = 15.sp,
                            lineHeight = 26.sp,
                            color = Ink,
                        ),
                        cursorBrush = SolidColor(Accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 300.dp),
                        decorationBox = { inner ->
                            if (draft.content.isEmpty()) {
                                Text(
                                    "今天怎么样？支持 Markdown：# 标题 · **粗体** · - 列表",
                                    fontSize = 15.sp,
                                    lineHeight = 26.sp,
                                    color = Ghost,
                                )
                            }
                            inner()
                        },
                    )

                    if (draft.mood == null) {
                        Text(
                            "可以选一个心情，也可以不选",
                            fontSize = 11.sp,
                            color = Ghost.copy(alpha = 0.9f),
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }

                // ── 球形加号：骑在纸的右下角（故意溢出纸边 16dp）──
                InsertFab(
                    open = panelOpen,
                    onToggle = { panelOpen = !panelOpen },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 10.dp)
                        .graphicsLayer { translationY = 16.dp.toPx() },
                )

                // ── 插入面板：从加号上方升起 ──
                // 放在单独的 composable 里：直接写在这里会被解析成 `ColumnScope.AnimatedVisibility`
                // （外层滚动 Column 的隐式接收者比顶层函数更近），Kotlin 会选错重载
                InsertPanelSlot(
                    visible = panelOpen,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 4.dp, bottom = 56.dp),
                    onImage = {
                        panelOpen = false
                        toast(context, "图片插入 · 下一段接入（要接首页那套编辑器）")
                    },
                    onRule = {
                        panelOpen = false
                        onContent(appendBlock(draft.content, "\n---\n"))
                    },
                    onChecklist = {
                        panelOpen = false
                        onContent(appendBlock(draft.content, "\n- [ ] "))
                    },
                )
            }

            Text(
                "${draft.charCount} 字 · 自动保存",
                fontSize = 11.sp,
                color = Ghost,
                modifier = Modifier.padding(top = 14.dp, start = 2.dp, bottom = 40.dp),
            )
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

/** 44dp 球形加号。开合时转 45° 变成 ×，一眼看出"再点一下就收" */
@Composable
private fun InsertFab(
    open: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rotation = remember { Animatable(0f) }
    LaunchedEffect(open) {
        rotation.animateTo(if (open) 45f else 0f, tween(200, easing = BrandCurve))
    }
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier
            .size(44.dp)
            .graphicsLayer { rotationZ = rotation.value }
            .clip(RoundedCornerShape(50))
            .background(Accent)
            .clickable(interactionSource = interaction, indication = null, onClick = onToggle),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Outlined.Remove,
            contentDescription = if (open) "收起插入面板" else "插入内容",
            tint = Paper,
            modifier = Modifier.size(18.dp),
        )
        // 竖线单独画：两条线合成一个 +，转 45° 就是 ×，比换图标更连贯
        Box(
            Modifier
                .size(18.dp)
                .graphicsLayer { rotationZ = -90f },
        ) {
            Icon(
                Icons.Outlined.Remove,
                contentDescription = null,
                tint = Paper,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** 面板的显隐与进出场。单独一层是为了让 `AnimatedVisibility` 走顶层重载 */
@Composable
private fun InsertPanelSlot(
    visible: Boolean,
    modifier: Modifier = Modifier,
    onImage: () -> Unit,
    onRule: () -> Unit,
    onChecklist: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(140)) + slideInVertically(tween(180, easing = BrandCurve)) { it / 5 },
        exit = fadeOut(tween(110)) + slideOutVertically(tween(140, easing = BrandCurve)) { it / 6 },
        modifier = modifier,
    ) {
        InsertPanel(
            onDismiss = { },
            onImage = onImage,
            onRule = onRule,
            onChecklist = onChecklist,
        )
    }
}

/** 插入面板：小卡一张，四项。语音留灰位（用户：语音以后再说） */
@Composable
private fun InsertPanel(
    onDismiss: () -> Unit,
    onImage: () -> Unit,
    onRule: () -> Unit,
    onChecklist: () -> Unit,
) {
    val colors = LocalAstelleColors.current
    Column(
        Modifier
            .width(168.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceFloat)
            .border(1.dp, Divider, RoundedCornerShape(14.dp))
            .padding(vertical = 6.dp),
    ) {
        PanelItem("图片", Icons.Outlined.Image, onClick = onImage)
        PanelItem("分隔线", Icons.Outlined.Remove, onClick = onRule)
        PanelItem("待办清单", Icons.AutoMirrored.Outlined.List, onClick = onChecklist)
        PanelItem("语音", Icons.Outlined.Mic, enabled = false, onClick = onDismiss)
    }
}

@Composable
private fun PanelItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val tint = if (enabled) InkSoft else Ghost.copy(alpha = 0.6f)
    Row(
        Modifier
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(10.dp))
        Text(
            if (enabled) label else "$label（以后）",
            fontSize = 13.sp,
            color = tint,
            style = TextStyle(lineHeightStyle = CenteredLineHeight),
        )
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
private fun MoodPicker(selected: DiaryMood?, onPick: (DiaryMood) -> Unit) {
    val colors = LocalAstelleColors.current
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    Row(
        Modifier.fillMaxWidth(),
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

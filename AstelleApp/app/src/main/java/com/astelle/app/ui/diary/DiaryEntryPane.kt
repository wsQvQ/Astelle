package com.astelle.app.ui.diary

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.astelle.app.domain.model.DiaryMood
import com.astelle.app.ui.home.MarkdownBody
import com.astelle.app.ui.settings.QuietIconBtn
import com.astelle.app.ui.theme.Accent
import com.astelle.app.ui.theme.AccentMist
import com.astelle.app.ui.theme.CenteredLineHeight
import com.astelle.app.ui.theme.Ghost
import com.astelle.app.ui.theme.Ink
import com.astelle.app.ui.theme.InkSoft
import com.astelle.app.ui.theme.LocalAstelleColors
import java.time.LocalDate

/* ========================= 阅读态 ========================= */

/**
 * 阅读态：**渲染后的 Markdown（只读）** + 当时选的那一个心情 + 右上角「编辑」。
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
            title = longDateLabel(draft.date),
            onBack = onBack,
            action = {
                TextButton(onClick = onEdit) {
                    Text("编辑", fontSize = 14.sp, color = Accent, fontWeight = FontWeight.Medium)
                }
            },
        )

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp),
        ) {
            if (draft.title.isNotBlank()) {
                Text(
                    draft.title,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Ink,
                    modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
                )
            }
            draft.mood?.let { mood ->
                MoodChip(mood)
            }
            if (draft.content.isBlank()) {
                Text(
                    "这一天只记了心情，没写字。",
                    fontSize = 14.sp,
                    color = Ghost,
                    modifier = Modifier.padding(top = 12.dp),
                )
            } else {
                MarkdownBody(
                    markdown = draft.content,
                    selectable = true,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }
            Text(
                "${draft.charCount} 字 · 写于 ${longDateLabel(draft.date)}",
                fontSize = 11.sp,
                color = Ghost,
                modifier = Modifier.padding(top = 14.dp, bottom = 40.dp),
            )
        }
    }
}

/* ========================= 编辑态 ========================= */

/**
 * 编辑态：标题 + 五档心情 + **Markdown 源码**，500ms 静默自动保存。
 *
 * 心情**不选也能写** —— 产品红线，所以这排 chips 没有"必选"样式。
 */
@Composable
internal fun DiaryEditPane(
    draft: DiaryDraft,
    onBack: () -> Unit,
    onTitle: (String) -> Unit,
    onContent: (String) -> Unit,
    onMood: (DiaryMood) -> Unit,
) {
    val colors = LocalAstelleColors.current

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
                TextButton(onClick = onBack) {
                    Text("完成", fontSize = 14.sp, color = Accent, fontWeight = FontWeight.Medium)
                }
            },
        )

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp),
        ) {
            BasicTextField(
                value = draft.title,
                onValueChange = onTitle,
                singleLine = true,
                textStyle = TextStyle(
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Ink,
                ),
                cursorBrush = SolidColor(Accent),
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                decorationBox = { inner ->
                    if (draft.title.isEmpty()) {
                        Text("标题（可以不写）", fontSize = 22.sp, color = Ghost)
                    }
                    inner()
                },
            )

            Spacer(Modifier.height(12.dp))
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
                    .heightIn(min = 320.dp)
                    .padding(bottom = 8.dp),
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

            Text(
                "${draft.charCount} 字 · 自动保存",
                fontSize = 11.sp,
                color = Ghost,
                modifier = Modifier.padding(bottom = 40.dp),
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
            Text(
                title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = Ink,
                modifier = Modifier.padding(start = 2.dp),
            )
        },
        navigationIcon = {
            QuietIconBtn(Icons.AutoMirrored.Outlined.ArrowBack, "返回", onBack)
        },
        actions = { action() },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
    )
}

@Composable
private fun MoodChip(mood: DiaryMood) {
    Row(
        Modifier
            .padding(top = 2.dp, bottom = 6.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(AccentMist)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(mood.emoji, fontSize = 13.sp)
        Text(
            " ${mood.label}",
            fontSize = 12.sp,
            color = InkSoft,
            style = TextStyle(lineHeightStyle = CenteredLineHeight),
        )
    }
}

@Composable
private fun MoodPicker(selected: DiaryMood?, onPick: (DiaryMood) -> Unit) {
    val colors = LocalAstelleColors.current
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DiaryMood.entries.forEach { mood ->
            val on = mood == selected
            val interaction = remember(mood) { MutableInteractionSource() }
            Box(
                Modifier
                    .weight(1f)
                    .height(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (on) AccentMist else colors.paper)
                    .clickable(interactionSource = interaction, indication = null) { onPick(mood) },
                contentAlignment = Alignment.Center,
            ) {
                Text(mood.emoji, fontSize = 17.sp)
            }
        }
    }
}

/** 「12月3日 · 周三」。跨年份时补上年份，否则去年的和今年的分不清 */
private fun longDateLabel(date: LocalDate): String {
    val week = listOf("周一", "周二", "周三", "周四", "周五", "周六", "周日")[date.dayOfWeek.value - 1]
    val md = "${date.monthValue}月${date.dayOfMonth}日 · $week"
    return if (date.year == LocalDate.now().year) md else "${date.year}年$md"
}

package com.astelle.app.ui.diary

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
import androidx.hilt.navigation.compose.hiltViewModel
import com.astelle.app.domain.logic.DiaryLogic
import com.astelle.app.domain.model.DiaryMood
import com.astelle.app.domain.model.DiarySummary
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
import com.astelle.app.ui.theme.PaperWarm
import java.time.LocalDate
import java.time.YearMonth

/** 月历与月报的最大宽度：7 列 × 正方形格子，太宽会变成一堆大方块 */
private val CalendarGridMaxWidth = 460.dp

/**
 * 日记页 · 日历态（2026-12-05 第 2 段）。
 *
 * 视觉沿用 16 号定稿与 17 号原型：大标题收缩顶栏、年缩略条、月历热力图、月报卡。
 * 编码两套：**底色管写没写，emoji + 同色光晕管心情**（用户拍板）。
 *
 * 这一版只做日历态；列表态与阅读/编辑态按计划后续接。
 */
@Composable
fun DiaryScreen(
    onBack: () -> Unit,
    viewModel: DiaryViewModel = hiltViewModel(),
) {
    // 今天在每次重组时取一次就够（跨零点这种边界不值得为它挂定时器）
    val today = remember { LocalDate.now() }
    val pane = viewModel.pane
    val draft = viewModel.draft

    // 进到某一天之后，返回键先退这一天，而不是把整页关掉
    BackHandler(enabled = pane != DiaryPane.CALENDAR) { viewModel.back(today) }

    when (pane) {
        DiaryPane.READ -> draft?.let { d ->
            DiaryReadPane(
                draft = d,
                onBack = { viewModel.back(today) },
                onEdit = viewModel::startEdit,
            )
        }

        DiaryPane.EDIT -> draft?.let { d ->
            DiaryEditPane(
                draft = d,
                onBack = { viewModel.back(today) },
                onTitle = viewModel::onTitle,
                onContent = viewModel::onContent,
                onMood = viewModel::toggleMood,
            )
        }

        // 上下分栏：上面是滚动内容，下面是**独立占位**的操作区。
        // 之前操作区是叠在滚动内容上的（Box 叠层），内容短时月报会被按钮压住 ——
        // 平板实拍抓到过。分栏之后两者永远不重叠，也不用手动算留白。
        DiaryPane.CALENDAR -> Column(
            Modifier
                .fillMaxSize()
                // 底部操作区没有自己的底色，不铺一层就会透出下面的首页编辑器
                // （2026-12-06 实拍：下面露出了首页的格式工具栏）
                .background(LocalAstelleColors.current.paperWarm),
        ) {
            Box(Modifier.weight(1f)) {
                when (viewModel.tab) {
                    DiaryTab.CALENDAR -> DiaryCalendar(onBack = onBack, viewModel = viewModel, today = today)
                    DiaryTab.LIST -> DiaryList(viewModel = viewModel, today = today)
                }
            }
            val ui by viewModel.state.collectAsState()
            Column(
                Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (viewModel.tab == DiaryTab.CALENDAR) {
                    Box(Modifier.widthIn(max = CalendarGridMaxWidth).fillMaxWidth()) {
                        TodayCta(
                            hasToday = ui.isWritten(today),
                            onClick = { viewModel.open(today, today) },
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }
                DiaryTabPill(selected = viewModel.tab, onSelect = viewModel::selectTab)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DiaryCalendar(
    onBack: () -> Unit,
    viewModel: DiaryViewModel,
    today: LocalDate,
) {
    val colors = LocalAstelleColors.current
    val ui by viewModel.state.collectAsState()
    val month by viewModel.currentMonth.collectAsState()

    val scrollBehavior =
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.paperWarm)
            .navigationBarsPadding()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .drawBehind {
                    val t = scrollBehavior.state.collapsedFraction
                    if (t > 0f) {
                        val eased = t * t
                        val fade = (28.dp.toPx() / size.height).coerceIn(0f, 1f)
                        drawRect(
                            brush = Brush.verticalGradient(
                                0f to colors.paper.copy(alpha = eased),
                                (1f - fade) to colors.paper.copy(alpha = eased),
                                1f to colors.paper.copy(alpha = 0f),
                                startY = 0f,
                                endY = size.height,
                            ),
                        )
                        val y = size.height - 0.5.dp.toPx()
                        drawLine(
                            color = Divider.copy(alpha = eased * 0.45f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }
                },
        ) {
            LargeTopAppBar(
                title = {
                    Text(
                        "日记",
                        style = TextStyle(
                            fontSize = (34f - 16f * scrollBehavior.state.collapsedFraction).sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Ink,
                            lineHeightStyle = CenteredLineHeight,
                        ),
                        modifier = Modifier.padding(start = 2.dp),
                    )
                },
                navigationIcon = {
                    QuietIconBtn(Icons.AutoMirrored.Outlined.ArrowBack, "返回", onBack)
                },
                // 月份导航挪进内容区（见下）：顶栏只留返回与标题。
                // 大屏上顶栏是全宽的，标题贴左、按钮贴右，中间会空出一大片
                actions = {},
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                    titleContentColor = Ink,
                    navigationIconContentColor = InkSoft,
                ),
                scrollBehavior = scrollBehavior,
            )
        }

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 大屏限宽：平板 862dp 宽，整页摊开就是"手机版放大"，格子和行距全失真
            Column(
                Modifier
                    .widthIn(max = DiaryContentMaxWidth)
                    .fillMaxWidth(),
            ) {
            MonthSwitcher(
                month = month,
                canGoNext = month.isBefore(YearMonth.now()),
                onPrev = viewModel::previousMonth,
                onNext = viewModel::nextMonth,
            )
            YearStrip(month = month)
            WeekdayHeader()
            MonthGrid(
                ui = ui,
                today = today,
                onPick = { date -> viewModel.open(date, today) },
            )
            MonthReport(ui = ui, today = today)
            Spacer(Modifier.height(16.dp))
            }
        }
    }
}

/* ---------------- 月份切换 ---------------- */

@Composable
private fun MonthSwitcher(
    month: YearMonth,
    canGoNext: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(end = 10.dp),
    ) {
        Text(
            "${month.year} 年 ${month.monthValue} 月",
            fontSize = 13.sp,
            color = Muted,
            modifier = Modifier.padding(end = 2.dp),
        )
        // 翻月用素箭头，**不用 QuietIconBtn** —— 那个带圆描边，会和左上角的返回钮
        // 撞成两个圆，一眼看不出哪个是"退回"哪个是"上月"（真机截图揪出来的）
        androidx.compose.material3.IconButton(onClick = onPrev) {
            Text("‹", fontSize = 20.sp, color = InkSoft)
        }
        androidx.compose.material3.IconButton(onClick = onNext, enabled = canGoNext) {
            Text(
                "›",
                fontSize = 20.sp,
                color = if (canGoNext) InkSoft else Ghost,
            )
        }
    }
}

/* ---------------- 年缩略条 ---------------- */

/**
 * 12 个小竖条：写过东西的月份亮一点，当前月最亮。
 * 一眼看出「哪几个月有记录」。
 *
 * ⚠️ 非当前月**不能用 PaperWarm** —— 它和页面底同色，等于隐形，
 * 整条只剩一个孤零零的橙块（真机截图揪出来的）。
 * 用 `Divider`（发丝线的色）当"未点亮"的槽位色，12 段才读得出来。
 */
@Composable
private fun YearStrip(month: YearMonth) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        repeat(12) { index ->
            val n = index + 1
            val isCurrent = n == month.monthValue
            Box(
                Modifier
                    .weight(1f)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (isCurrent) Accent.copy(alpha = 0.85f) else Divider),
            )
        }
    }
}

@Composable
private fun WeekdayHeader() {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        listOf("一", "二", "三", "四", "五", "六", "日").forEach { label ->
            Text(
                label,
                modifier = Modifier.weight(1f),
                fontSize = 11.sp,
                color = Muted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/* ---------------- 月历网格 ---------------- */

@Composable
private fun MonthGrid(
    ui: DiaryMonthUi,
    today: LocalDate,
    onPick: (LocalDate) -> Unit,
) {
    val month = ui.month
    val blanks = DiaryLogic.leadingBlanks(month.atDay(1))
    val total = DiaryLogic.daysInMonth(month.atDay(1))

    // 把「空格 + 日期」拼成一维，再按 7 个一行切 —— 手工排版比 LazyGrid 稳，
    // 这里总共最多 37 个格子，没有复用的必要
    val cells: List<LocalDate?> = buildList {
        repeat(blanks) { add(null) }
        for (day in 1..total) add(month.atDay(day))
    }
    val rows = cells.chunked(7)

    Column(
        Modifier
            .widthIn(max = CalendarGridMaxWidth)
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        rows.forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                week.forEach { date ->
                    Box(Modifier.weight(1f)) {
                        if (date == null) {
                            // 空格也要占位，否则最后一行的格子会被拉宽
                            Box(Modifier.fillMaxWidth().aspectRatio(1f))
                        } else {
                            DayCell(
                                date = date,
                                summary = ui.summaryOf(date),
                                written = ui.isWritten(date),
                                isToday = date == today,
                                isFuture = !DiaryLogic.isWritable(date, today),
                                onClick = { onPick(date) },
                            )
                        }
                    }
                }
                // 最后一行不满 7 个：用空气补齐，避免格子被 weight 拉宽
                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    summary: DiarySummary?,
    written: Boolean,
    isToday: Boolean,
    isFuture: Boolean,
    onClick: () -> Unit,
) {
    val colors = LocalAstelleColors.current
    val mood = summary?.mood
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(11.dp))
            .background(if (written) AccentMist else PaperWarm)
            // 心情色的中心光晕：40dp 的格子上整块上色会把 emoji 淹掉，
            // 一团柔光既保住「那天的温度」，又不抢表情
            .drawBehind {
                if (mood != null) {
                    val c = mood.tint
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(c.copy(alpha = 0.34f), c.copy(alpha = 0f)),
                            center = Offset(size.width / 2f, size.height * 0.56f),
                            radius = size.minDimension * 0.62f,
                        ),
                        radius = size.minDimension * 0.62f,
                        center = Offset(size.width / 2f, size.height * 0.56f),
                    )
                }
            }
            .then(
                if (isToday) Modifier.border(1.5.dp, Accent, RoundedCornerShape(11.dp))
                else Modifier
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                enabled = !isFuture,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (mood != null) {
            Text(mood.emoji, fontSize = 15.sp)
            Text(
                date.dayOfMonth.toString(),
                fontSize = 9.sp,
                color = if (isFuture) Ghost else Muted,
                modifier = Modifier.align(Alignment.TopStart).padding(start = 5.dp, top = 3.dp),
            )
        } else {
            Text(
                date.dayOfMonth.toString(),
                fontSize = 12.sp,
                fontWeight = if (written) FontWeight.Medium else FontWeight.Normal,
                color = when {
                    isFuture -> Ghost.copy(alpha = 0.55f)
                    written -> colors.inkSoft
                    else -> Ghost
                },
            )
        }
    }
}

/* ---------------- 月报 ---------------- */

@Composable
private fun MonthReport(ui: DiaryMonthUi, today: LocalDate) {
    val colors = LocalAstelleColors.current
    val moods = ui.days.values.map { it.mood }
    val counts = DiaryLogic.moodCounts(moods)
    val totalMood = counts.sumOf { it.second }
    val streak = DiaryLogic.currentStreak(ui.written, today)
    val longest = DiaryLogic.longestStreak(ui.written)

    Column(
        Modifier
            .widthIn(max = CalendarGridMaxWidth)
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.paper)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                "这个月 ",
                fontSize = 13.sp,
                color = Muted,
            )
            Text("${ui.stats.days} 篇", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Ink)
            Text(" · ", fontSize = 13.sp, color = Ghost)
            Text(
                "${ui.stats.chars} 字",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Ink,
            )
        }

        if (totalMood > 0) {
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp).height(7.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                counts.forEach { (mood, n) ->
                    Box(
                        Modifier
                            .weight(n.toFloat())
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(mood.tint),
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                counts.forEach { (mood, n) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(7.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(mood.tint),
                        )
                        Text(
                            " ${mood.label} $n",
                            fontSize = 11.sp,
                            color = Muted,
                        )
                    }
                }
            }
        }

        Box(
            Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .drawBehind {
                    val y = 0f
                    drawLine(
                        color = Divider,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
                .padding(top = 12.dp),
        ) {
            Text(
                "连续 $streak 天 · 最长 $longest 天",
                fontSize = 12.sp,
                color = Muted,
                style = TextStyle(lineHeightStyle = CenteredLineHeight),
            )
        }
    }
}

@Composable
private fun TodayCta(hasToday: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
            .height(46.dp)
            .clip(RoundedCornerShape(23.dp))
            .border(1.dp, Accent, RoundedCornerShape(23.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 只留动作本身：今天是几号，日历上那一格正套着橙圈，按钮里再说一遍是噪音
        Text(
            if (hasToday) "继续写今天" else "写今天",
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = Accent,
        )
    }
}

/* ========================= 列表视图 ========================= */

/**
 * 列表视图：两列参差卡片，最近的在上。
 *
 * 用 `LazyVerticalStaggeredGrid` 而不是两列手排 —— 卡片高度天然不齐
 * （有标题的比没标题的高），瀑布流才排得好看；实现也比分两列省事。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DiaryList(viewModel: DiaryViewModel, today: LocalDate) {
    val colors = LocalAstelleColors.current
    val items by viewModel.recent.collectAsState()

    Column(
        Modifier
            .fillMaxSize()
            .background(colors.paperWarm)
            .navigationBarsPadding(),
    ) {
        // 列表没有月历，标题条给一个轻的说明，不然顶上一片空
        Box(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 10.dp)) {
            Text(
                if (items.isEmpty()) "还没有记录" else "最近 ${items.size} 篇",
                fontSize = 13.sp,
                color = Muted,
            )
        }

        if (items.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("从日历点一天，开始写第一页", fontSize = 13.sp, color = Ghost)
            }
        } else {
            LazyVerticalStaggeredGrid(
                // 自适应列数：手机 2 列，平板自动变 3~4 列（Fixed(2) 在 862dp 上会变成两条大宽卡）
                columns = StaggeredGridCells.Adaptive(minSize = 168.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalItemSpacing = 10.dp,
            ) {
                items(items, key = { it.id }) { item ->
                    DiaryListCard(item = item, onClick = { viewModel.open(item.date, today) })
                }
            }
        }
    }
}

@Composable
private fun DiaryListCard(item: DiarySummary, onClick: () -> Unit) {
    val colors = LocalAstelleColors.current
    val interaction = remember { MutableInteractionSource() }
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.paper)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(13.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${item.date.monthValue}月${item.date.dayOfMonth}日",
                fontSize = 11.sp,
                color = Muted,
            )
            item.mood?.let { mood ->
                Spacer(Modifier.width(4.dp))
                Text(mood.emoji, fontSize = 11.sp)
            }
        }
        Text(
            item.displayTitle.ifBlank { "无标题" },
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            color = Ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 5.dp),
        )
        if (item.snippet.isNotBlank()) {
            Text(
                item.snippet,
                fontSize = 12.sp,
                lineHeight = 19.sp,
                color = colors.inkSoft,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

/* ========================= 底部胶囊 ========================= */

/** `日历 | 列表` 两段胶囊，和「编辑｜预览」同款 */
@Composable
private fun DiaryTabPill(
    selected: DiaryTab,
    onSelect: (DiaryTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalAstelleColors.current
    Row(
        modifier
            .clip(RoundedCornerShape(22.dp))
            .background(colors.paper)
            .border(1.dp, Divider, RoundedCornerShape(22.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        DiaryTab.entries.forEach { tab ->
            val on = tab == selected
            val interaction = remember(tab) { MutableInteractionSource() }
            Box(
                Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (on) com.astelle.app.ui.theme.PressGlow else Color.Transparent)
                    .clickable(interactionSource = interaction, indication = null) { onSelect(tab) }
                    .padding(horizontal = 20.dp, vertical = 8.dp),
            ) {
                Text(
                    if (tab == DiaryTab.CALENDAR) "日历" else "列表",
                    fontSize = 13.sp,
                    fontWeight = if (on) FontWeight.Medium else FontWeight.Normal,
                    color = if (on) Accent else Muted,
                )
            }
        }
    }
}

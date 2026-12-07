package com.astelle.app.ui.diary

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.astelle.app.domain.logic.DiaryLogic
import com.astelle.app.domain.model.DiaryEntry
import com.astelle.app.domain.model.DiaryMonthStats
import com.astelle.app.domain.model.DiaryMood
import com.astelle.app.domain.model.DiarySummary
import com.astelle.app.domain.repository.DiaryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * 一个月的日记视图状态。
 *
 * [days] 是「日期序号 → 摘要」，日历格子靠它拿心情和有没有写；
 * [written] 只放「真的写了字」的那些天，连续天数与月报都吃它。
 */
data class DiaryMonthUi(
    val month: YearMonth,
    /** key = epochDay */
    val days: Map<Long, DiarySummary> = emptyMap(),
    val written: Set<LocalDate> = emptySet(),
    val stats: DiaryMonthStats = DiaryMonthStats(),
) {
    fun summaryOf(date: LocalDate): DiarySummary? = days[date.toEpochDay()]

    fun isWritten(date: LocalDate): Boolean = date in written
}

/** 日记页三个态 */
enum class DiaryPane { CALENDAR, READ, EDIT }

/** 日历态里的两个视图（底部胶囊切换） */
enum class DiaryTab { CALENDAR, LIST }

/**
 * 正在看/写的那一天。
 *
 * [existed] 记的是「打开时那一行在不在库里」—— 用来判断空白时要不要建行：
 * 新的一天一个字都没写就退出，不该在库里留空壳；而本来有内容、被清空的那天
 * 行要留着（正文空 = 那天等于没写，统计自然不算它）。
 */
data class DiaryDraft(
    val date: LocalDate,
    val id: String,
    val title: String = "",
    val content: String = "",
    val mood: DiaryMood? = null,
    val createdAt: Long,
    val existed: Boolean,
) {
    val charCount: Int get() = content.length
    val isBlank: Boolean get() = title.isBlank() && content.isBlank()
}

/** 自动保存静默时长：和首页编辑器同一条口径，边打字边写库太耗 */
private const val SAVE_DEBOUNCE_MS = 500L

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DiaryViewModel @Inject constructor(
    private val repo: DiaryRepository,
) : ViewModel() {

    /* ---------------- 日历态 ---------------- */

    private val month = MutableStateFlow(YearMonth.now())

    val currentMonth: StateFlow<YearMonth> = month

    /**
     * 翻月用 `flatMapLatest`：旧月份那三条查询会被取消，不会在后台继续读没人在看的月份。
     * 区间一律「当月第一天 ~ 最后一天」，日历之外的月份不读。
     */
    val state: StateFlow<DiaryMonthUi> = month.flatMapLatest { ym ->
        val from = ym.atDay(1)
        val to = ym.atEndOfMonth()
        combine(
            repo.observeSummaries(from, to),
            repo.observeWrittenDays(from, to),
            repo.observeMonthStats(from, to),
        ) { summaries, written, stats ->
            DiaryMonthUi(
                month = ym,
                days = summaries.associateBy { it.date.toEpochDay() },
                written = written,
                stats = stats,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DiaryMonthUi(YearMonth.now()),
    )

    /* ---------------- 列表视图 ---------------- */

    var tab by mutableStateOf(DiaryTab.CALENDAR)
        private set

    fun selectTab(next: DiaryTab) {
        tab = next
    }

    /**
     * 列表视图的数据：**最近 90 天**，倒序。
     *
     * 为什么不按「当前月」取：列表是用来「翻最近写了什么」的，卡在月份边界上会让人
     * 以为上个月底的东西丢了。90 天也是一个上限 —— 日记会一直长，不设窗口迟早要命。
     */
    val recent: StateFlow<List<DiarySummary>> = run {
        val today = LocalDate.now()
        repo.observeSummaries(today.minusDays(89), today)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    }

    fun previousMonth() {
        month.value = month.value.minusMonths(1)
    }

    /** 不允许翻到未来 —— 未来的日子本来也不可写 */
    fun nextMonth() {
        val next = month.value.plusMonths(1)
        if (!next.isAfter(YearMonth.now())) month.value = next
    }

    /* ---------------- 阅读 / 编辑态 ---------------- */

    var pane by mutableStateOf(DiaryPane.CALENDAR)
        private set

    var draft by mutableStateOf<DiaryDraft?>(null)
        private set

    private var saveJob: Job? = null

    /**
     * 打开某一天（16 号文档 §2 的三条进入方式）：
     * 空白的一天 → 直接编辑；今天 → 继续编辑；过去的日子 → 先给阅读态。
     */
    /**
     * 删掉某一天的日记（硬删）。
     *
     * 日记**不进回收站**：`diary_entries` 没有 deletedAt 列（见 20 号方案 §2 的取舍），
     * 所以 UI 那侧必须把"删了就找不回来"写进确认弹窗。
     */
    fun deleteDay(date: LocalDate) {
        viewModelScope.launch {
            repo.delete(date)
        }
    }

    fun open(date: LocalDate, today: LocalDate) {
        if (!DiaryLogic.isWritable(date, today)) return
        viewModelScope.launch {
            val entry = repo.getEntry(date)
            draft = entry?.toDraft() ?: DiaryDraft(
                date = date,
                id = UUID.randomUUID().toString(),
                createdAt = System.currentTimeMillis(),
                existed = false,
            )
            pane = when {
                entry == null -> DiaryPane.EDIT
                date == today -> DiaryPane.EDIT
                else -> DiaryPane.READ
            }
        }
    }

    fun startEdit() {
        if (draft != null) pane = DiaryPane.EDIT
    }

    /** 返回：编辑态先落盘再退；退出方向按「有没有东西可读」决定 */
    fun back(today: LocalDate) {
        when (pane) {
            DiaryPane.EDIT -> {
                flushSave()
                val d = draft
                pane = if (d != null && d.existed && !d.isBlank && d.date != today) {
                    DiaryPane.READ
                } else {
                    draft = null
                    DiaryPane.CALENDAR
                }
            }
            DiaryPane.READ -> {
                draft = null
                pane = DiaryPane.CALENDAR
            }
            DiaryPane.CALENDAR -> Unit
        }
    }

    fun onTitle(text: String) {
        draft = draft?.copy(title = text)
        scheduleSave()
    }

    fun onContent(text: String) {
        draft = draft?.copy(content = text)
        scheduleSave()
    }

    /** 再点一次已选的心情 = 取消。**不选也能写**（产品红线） */
    fun toggleMood(mood: DiaryMood) {
        val d = draft ?: return
        draft = d.copy(mood = if (d.mood == mood) null else mood)
        scheduleSave()
    }

    fun flushSave() {
        saveJob?.cancel()
        viewModelScope.launch { persistDraft() }
    }

    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(SAVE_DEBOUNCE_MS)
            persistDraft()
        }
    }

    private suspend fun persistDraft() {
        val d = draft ?: return
        // 新的一天、一个字都没写 → 不建行（别在库里留空壳）
        if (!d.existed && d.isBlank) return
        repo.save(
            DiaryEntry(
                id = d.id,
                date = d.date,
                title = d.title,
                content = d.content,
                mood = d.mood,
                createdAt = d.createdAt,
                updatedAt = System.currentTimeMillis(),
            ),
        )
        // 存过一次就算「存在过」了，之后清空走更新而不是删行
        draft = d.copy(existed = true)
    }

    private fun DiaryEntry.toDraft() = DiaryDraft(
        date = date,
        id = id,
        title = title,
        content = content,
        mood = mood,
        createdAt = createdAt,
        existed = true,
    )
}

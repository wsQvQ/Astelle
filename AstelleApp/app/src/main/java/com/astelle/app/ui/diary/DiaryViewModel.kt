package com.astelle.app.ui.diary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.astelle.app.domain.logic.DiaryLogic
import com.astelle.app.domain.model.DiaryMonthStats
import com.astelle.app.domain.model.DiarySummary
import com.astelle.app.domain.repository.DiaryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

/**
 * 一个月的日记视图状态。
 *
 * [days] 是「日期 → 摘要」，日历格子靠它拿心情和有没有写；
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

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DiaryViewModel @Inject constructor(
    private val repo: DiaryRepository,
) : ViewModel() {

    /** 当前看的月份。默认这个月 */
    private val month = MutableStateFlow(YearMonth.now())

    val currentMonth: StateFlow<YearMonth> = month

    /**
     * 翻月用 `flatMapLatest`：旧月份那三条查询会被取消，不会在后台继续读没有人在看的月份。
     * 区间一律是「当月第一天 ~ 当月最后一天」，日历之外的月份不读。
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

    fun previousMonth() {
        month.value = month.value.minusMonths(1)
    }

    /** 不允许翻到未来 —— 未来的日子本来也不可写 */
    fun nextMonth() {
        val next = month.value.plusMonths(1)
        if (!next.isAfter(YearMonth.now())) month.value = next
    }

    fun goToMonth(target: YearMonth) {
        if (!target.isAfter(YearMonth.now())) month.value = target
    }

    /** 连续天数只在**当前看的这个月**内数（口径见 DiaryLogic） */
    fun streakOf(ui: DiaryMonthUi, today: LocalDate): Int =
        DiaryLogic.currentStreak(ui.written, today)
}

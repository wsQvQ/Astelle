package com.astelle.app.data.repository

import com.astelle.app.data.local.dao.DiaryDao
import com.astelle.app.data.local.toDomain
import com.astelle.app.data.local.toEntity
import com.astelle.app.domain.model.DiaryEntry
import com.astelle.app.domain.model.DiaryMonthStats
import com.astelle.app.domain.model.DiarySummary
import com.astelle.app.domain.repository.DiaryRepository
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class DiaryRepositoryImpl @Inject constructor(
    private val dao: DiaryDao,
) : DiaryRepository {

    override fun observeSummaries(from: LocalDate, to: LocalDate): Flow<List<DiarySummary>> =
        dao.observeRange(from.toEpochDay(), to.toEpochDay()).map { rows ->
            rows.map { it.toDomain() }
        }

    override fun observeWrittenDays(from: LocalDate, to: LocalDate): Flow<Set<LocalDate>> =
        dao.observeWrittenDays(from.toEpochDay(), to.toEpochDay()).map { list ->
            // 中转成 Set：上面（日历、连续天数）要的都是「这一天在不在」，不是顺序
            list.mapTo(HashSet()) { LocalDate.ofEpochDay(it) }
        }

    override fun observeMonthStats(from: LocalDate, to: LocalDate): Flow<DiaryMonthStats> =
        dao.observeStats(from.toEpochDay(), to.toEpochDay()).map { it.toDomain() }

    override suspend fun getEntry(day: LocalDate): DiaryEntry? =
        dao.getByDay(day.toEpochDay())?.toDomain()

    override suspend fun save(entry: DiaryEntry) {
        dao.upsert(entry.toEntity())
    }

    override suspend fun delete(day: LocalDate) {
        dao.deleteByDay(day.toEpochDay())
    }
}

package com.astelle.app.ui.home

import com.astelle.app.domain.logic.TrashLogic
import com.astelle.app.domain.model.Folder
import com.astelle.app.domain.model.Note
import com.astelle.app.domain.model.NoteSummary
import com.astelle.app.domain.model.TrashSummary
import com.astelle.app.domain.repository.FolderRepository
import com.astelle.app.domain.repository.NoteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/*
 * ViewModel 测试用的内存仓库。放在单独文件里，几个测试类共用，
 * 免得每加一处仓储方法就要在多个副本里同步改一遍。
 */

internal class FakeNoteRepository : NoteRepository {

    val stored = LinkedHashMap<String, Note>()

    /** id → 删除时刻。和真实库的 `deletedAt` 语义一致：有值 = 在回收站里 */
    val trashed = LinkedHashMap<String, Long>()

    private val summaries = MutableStateFlow<List<NoteSummary>>(emptyList())
    private val trashFlow = MutableStateFlow<List<TrashSummary>>(emptyList())

    private fun publish() {
        // 回收站里的不进气（和 SQL 的 deletedAt IS NULL 同一个口径）
        summaries.value = stored.values.filter { it.id !in trashed }.map { it.toSummary() }
        trashFlow.value = trashed.entries
            .sortedByDescending { it.value }
            .mapNotNull { (id, at) ->
                stored[id]?.toSummary()?.let {
                    TrashSummary(
                        id = it.id,
                        title = it.title,
                        snippet = it.snippet,
                        charCount = it.charCount,
                        deletedAt = at,
                    )
                }
            }
    }

    override fun observeSummaries(query: String): Flow<List<NoteSummary>> =
        if (query.isBlank()) {
            summaries
        } else {
            summaries.map { list ->
                list.filter {
                    it.title.contains(query, ignoreCase = true) ||
                        it.snippet.contains(query, ignoreCase = true)
                }
            }
        }

    override suspend fun getNote(id: String): Note? = stored[id]

    override suspend fun upsert(note: Note) {
        stored[note.id] = note
        publish()
    }

    override suspend fun delete(id: String) {
        // 软删：幂等，已删除的不刷新时间戳（和 SQL 里 deletedAt IS NULL 守卫一致）
        if (id in stored && id !in trashed) {
            trashed[id] = System.currentTimeMillis()
            publish()
        }
    }

    override suspend fun deleteForever(id: String) {
        stored.remove(id)
        trashed.remove(id)
        publish()
    }

    override fun observeTrash(): Flow<List<TrashSummary>> = trashFlow

    override fun observeTrashCount(): Flow<Int> = trashFlow.map { it.size }

    override suspend fun restore(id: String) {
        if (trashed.remove(id) != null) publish()
    }

    override suspend fun purge(id: String) {
        if (trashed.remove(id) != null) {
            stored.remove(id)
            publish()
        }
    }

    override suspend fun purgeAll() {
        trashed.keys.toList().forEach { stored.remove(it) }
        trashed.clear()
        publish()
    }

    override suspend fun purgeExpired(now: Long): Int {
        val cutoff = TrashLogic.cutoffMillis(now)
        val expired = trashed.filterValues { it < cutoff }.keys.toList()
        expired.forEach {
            stored.remove(it)
            trashed.remove(it)
        }
        if (expired.isNotEmpty()) publish()
        return expired.size
    }

    override suspend fun togglePinned(id: String) {
        stored[id]?.let { stored[id] = it.copy(isPinned = !it.isPinned); publish() }
    }

    override suspend fun toggleFavorite(id: String) {
        stored[id]?.let { stored[id] = it.copy(isFavorite = !it.isFavorite); publish() }
    }

    override suspend fun moveToFolder(id: String, folderId: String?) {
        stored[id]?.let { stored[id] = it.copy(folderId = folderId); publish() }
    }
}

internal class FakeFolderRepository : FolderRepository {

    val stored = LinkedHashMap<String, Folder>()
    private val flow = MutableStateFlow<List<Folder>>(emptyList())

    private fun publish() {
        // 和 DAO 同一把排序尺：置顶最前，其余按 sortOrder、createdAt
        flow.value = stored.values.sortedWith(
            compareByDescending<Folder> { it.isPinned }.thenBy { it.sortOrder }.thenBy { it.createdAt },
        )
    }

    override fun observeFolders(): Flow<List<Folder>> = flow

    override suspend fun upsert(folder: Folder) {
        stored[folder.id] = folder
        publish()
    }

    override suspend fun rename(id: String, name: String) {
        stored[id]?.let { stored[id] = it.copy(name = name); publish() }
    }

    override suspend fun togglePinned(id: String) {
        stored[id]?.let { stored[id] = it.copy(isPinned = !it.isPinned); publish() }
    }

    override suspend fun nextSortOrder(): Int =
        (stored.values.maxOfOrNull { it.sortOrder } ?: -1) + 1

    override suspend fun delete(id: String) {
        // 只删分类本身。真实实现还会顺手把笔记 detach 到未分类，
        // 但那是 NoteDao 的活 —— 这里故意不做，好让「ViewModel 有没有
        // 同步内存副本」这件事在测试里真的暴露出来
        stored.remove(id)
        publish()
    }
}

/** 与 NoteDao.observeSummaries 的投影保持一致，便于测试聚焦在 ViewModel 行为上 */
internal fun Note.toSummary() = NoteSummary(
    id = id,
    title = title,
    snippet = content.take(280),
    charCount = content.length,
    createdAt = createdAt,
    updatedAt = updatedAt,
    mood = mood,
    isPinned = isPinned,
    isFavorite = isFavorite,
    isArchived = isArchived,
    folderId = folderId,
)

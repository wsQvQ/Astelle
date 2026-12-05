package com.astelle.app.data.repository

import android.content.Context
import com.astelle.app.data.image.ImageLinks
import com.astelle.app.data.image.ImageStore
import com.astelle.app.data.local.dao.NoteDao
import com.astelle.app.data.local.escapeLikePattern
import com.astelle.app.data.local.toDomain
import com.astelle.app.data.local.toEntity
import com.astelle.app.domain.logic.TrashLogic
import com.astelle.app.domain.model.Note
import com.astelle.app.domain.model.NoteSummary
import com.astelle.app.domain.model.TrashSummary
import com.astelle.app.domain.repository.NoteRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Singleton
class NoteRepositoryImpl @Inject constructor(
    private val noteDao: NoteDao,
    // 删笔记清图要用私有目录（⑫）；Context 住在数据层，ViewModel 不碰 Android
    @ApplicationContext private val appContext: Context,
) : NoteRepository {

    override fun observeSummaries(query: String): Flow<List<NoteSummary>> =
        // 转义放在这里：DAO 的 SQL 只管拿一个安全的模式去 LIKE
        noteDao.observeSummaries(escapeLikePattern(query)).map { list -> list.map { it.toDomain() } }

    override suspend fun getNote(id: String): Note? = noteDao.getById(id)?.toDomain()

    override suspend fun upsert(note: Note) {
        // ⚠️ 别把回收站里的笔记「写活」：`@Insert(REPLACE)` 是整行覆盖，
        // 会把 deletedAt 抹成 NULL。查一列时间戳（不碰正文，代价很小）挡掉这条路。
        val existingDeletedAt = noteDao.deletedAtOf(note.id)
        noteDao.upsert(note.toEntity().copy(deletedAt = existingDeletedAt))
    }

    /**
     * 软删除：只打 `deletedAt` 时间戳。
     *
     * **故意不清图片** —— 清了图，从回收站恢复回来的正文里
     * `![](images/xxx.png)` 就全是坏链。清图要等到彻底删除。
     * 重复删除由 SQL 的 `deletedAt IS NULL` 兜住，不会刷新倒计时。
     */
    override suspend fun delete(id: String) {
        noteDao.softDelete(id, System.currentTimeMillis())
    }

    /**
     * 真删：删行 + 清图片副本。
     *
     * 图片路径必须在删行**前**拿，删完就取不到了。
     * **只删 app 私有副本**，绝不动系统相册（产品红线）。
     * ⚠️ 已知边界：两篇笔记粘贴共用同一张图时，删一篇会带走图。
     */
    override suspend fun deleteForever(id: String) {
        val images = imagesOf(id)
        noteDao.deleteById(id)
        clearImages(images)
    }

    /* ── 回收站 ── */

    override fun observeTrash(): Flow<List<TrashSummary>> =
        noteDao.observeTrash().map { rows -> rows.map { it.toDomain() } }

    override fun observeTrashCount(): Flow<Int> = noteDao.observeTrashCount()

    override suspend fun restore(id: String) {
        // 分类归属一直躺在行里没动过，所以清掉时间戳就等于「回原位」。
        // **不碰 updatedAt**：它是「内容最后修改时间」，恢复不算改内容（产品红线）。
        noteDao.restore(id)
    }

    override suspend fun purge(id: String) {
        val images = imagesOf(id)
        // 带 deletedAt 守卫：万一 UI 传了篇活笔记进来，这里什么都不会发生
        noteDao.deleteTrashedById(id)
        clearImages(images)
    }

    override suspend fun purgeAll() {
        // 先逐个拿正文算图片路径，最后一次性删行 —— 顺序反了图就成孤儿
        val ids = noteDao.trashedIdsBefore(Long.MAX_VALUE)
        val images = ids.flatMap { imagesOf(it) }
        noteDao.deleteAllTrashed()
        clearImages(images)
    }

    override suspend fun purgeExpired(now: Long): Int {
        val ids = noteDao.trashedIdsBefore(TrashLogic.cutoffMillis(now))
        if (ids.isEmpty()) return 0
        val images = ids.flatMap { imagesOf(it) }
        ids.forEach { noteDao.deleteTrashedById(it) }
        clearImages(images)
        return ids.size
    }

    /** 单条计算它引用的图片相对路径（单行读正文，不构成 CursorWindow 风险） */
    private suspend fun imagesOf(id: String): List<String> =
        noteDao.contentOf(id)?.let { ImageLinks.referencedPaths(it) }.orEmpty()

    private suspend fun clearImages(paths: List<String>) {
        if (paths.isEmpty()) return
        withContext(Dispatchers.IO) { ImageStore.deleteImages(appContext, paths) }
    }

    override suspend fun togglePinned(id: String) {
        noteDao.togglePinned(id)
    }

    override suspend fun toggleFavorite(id: String) {
        noteDao.toggleFavorite(id)
    }

    override suspend fun moveToFolder(id: String, folderId: String?) {
        // 不碰 updatedAt：它是「内容最后修改时间」。挪个位置不算改内容，
        // 刷了它笔记会凭空跳到那一组最前，看着像被置顶了。
        // 「移到哪儿了」的反馈交给 UI 层的 Toast
        noteDao.moveToFolder(id, folderId)
    }
}

package com.astelle.app.data.local

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.astelle.app.data.local.dao.NoteDao
import com.astelle.app.data.local.entity.NoteEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * 回收站的 SQL 口径验证 —— 跑在**真机的真 SQLite** 上，内存库。
 *
 * 为什么这条非得插桩：`deletedAt IS NULL` 是写在 SQL 里的，JVM 单测（Robolectric 也没有）
 * 根本碰不到。而这条过滤一旦写漏，回收站里的笔记会重新出现在抽屉列表和搜索结果里，
 * 单测和编译都不会报错 —— 只能靠真库验。
 *
 * 不需要 INJECT_EVENTS，也不需要 Hilt：直接建一个内存 Room 库。
 */
@RunWith(AndroidJUnit4::class)
class NoteTrashDaoTest {

    private lateinit var db: AstelleDatabase
    private lateinit var dao: NoteDao

    private val day = 24L * 60L * 60L * 1000L

    @Before
    fun setUp() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, AstelleDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.noteDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    private fun note(id: String, title: String = "笔记 $id", deletedAt: Long? = null) = NoteEntity(
        id = id,
        title = title,
        content = "正文 $id",
        createdAt = 1_700_000_000_000,
        updatedAt = 1_700_000_000_000,
        deletedAt = deletedAt,
    )

    @Test
    fun 软删除后列表不再返回_但出现在回收站() = runBlocking {
        dao.upsert(note("a"))
        dao.upsert(note("b"))
        assertEquals(2, dao.observeSummaries("").first().size)

        dao.softDelete("a", 1_700_000_100_000)

        val alive = dao.observeSummaries("").first()
        assertEquals("软删的那篇必须从抽屉里消失", 1, alive.size)
        assertEquals("b", alive.single().id)

        val trash = dao.observeTrash().first()
        assertEquals(1, trash.size)
        assertEquals("a", trash.single().id)
        assertEquals(1, dao.observeTrashCount().first())
    }

    @Test
    fun 搜索也搜不到回收站里的笔记() = runBlocking {
        dao.upsert(note("a", title = "圣诞计划"))
        dao.softDelete("a", 1_700_000_100_000)

        // 搜索走的是同一个摘要查询，所以过滤必须一起生效
        assertEquals(0, dao.observeSummaries("圣诞").first().size)
    }

    @Test
    fun 恢复之后回到列表且分类归属没丢() = runBlocking {
        dao.upsert(note("a").copy(folderId = "f1", isPinned = true))
        dao.softDelete("a", 1_700_000_100_000)
        assertEquals(0, dao.observeSummaries("").first().size)

        dao.restore("a")

        val alive = dao.observeSummaries("").first().single()
        assertEquals("软删除不该动分类", "f1", alive.folderId)
        assertEquals("软删除不该动置顶", true, alive.isPinned)
        assertEquals(0, dao.observeTrash().first().size)
    }

    @Test
    fun 重复软删除不刷新倒计时() = runBlocking {
        dao.upsert(note("a"))
        val first = 1_700_000_100_000
        dao.softDelete("a", first)
        // 再删一次（比如用户在抽屉里又点了一遍删除）
        dao.softDelete("a", first + 20 * day)

        assertEquals(
            "已经在回收站里的，时间戳不能被后来那次覆盖 —— 否则 30 天倒计时被无限续命",
            first,
            dao.deletedAtOf("a"),
        )
    }

    @Test
    fun 到期清理只清过期的_不清还在期内的() = runBlocking {
        val now = 1_700_000_000_000
        dao.upsert(note("old", deletedAt = now - 31 * day))
        dao.upsert(note("fresh", deletedAt = now - 3 * day))
        dao.upsert(note("alive"))

        val ids = dao.trashedIdsBefore(now - 30 * day)
        assertEquals(listOf("old"), ids)

        ids.forEach { dao.deleteTrashedById(it) }
        assertEquals(1, dao.observeTrash().first().size)
        assertEquals("fresh", dao.observeTrash().first().single().id)
        assertNull("活着的笔记不能被清理", dao.deletedAtOf("alive"))
        assertNotNull(dao.getById("alive"))
    }

    @Test
    fun 彻底删除带守卫_传活笔记进来不会误删() = runBlocking {
        dao.upsert(note("alive"))

        // UI 万一传错，SQL 的 deletedAt IS NOT NULL 守卫要让这次调用变成空操作
        dao.deleteTrashedById("alive")

        assertNotNull("活笔记必须还在", dao.getById("alive"))
        assertEquals(1, dao.observeSummaries("").first().size)
    }

    @Test
    fun 清空回收站只清回收站() = runBlocking {
        dao.upsert(note("a"))
        dao.upsert(note("b"))
        dao.softDelete("a", 1_700_000_100_000)

        dao.deleteAllTrashed()

        assertEquals(1, dao.observeSummaries("").first().size)
        assertEquals("b", dao.observeSummaries("").first().single().id)
        assertEquals(0, dao.observeTrash().first().size)
    }
}

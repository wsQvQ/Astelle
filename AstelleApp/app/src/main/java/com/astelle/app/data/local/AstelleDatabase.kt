package com.astelle.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.astelle.app.data.local.dao.DiaryDao
import com.astelle.app.data.local.dao.FolderDao
import com.astelle.app.data.local.dao.HistoryDao
import com.astelle.app.data.local.dao.NoteDao
import com.astelle.app.data.local.dao.TodoDao
import com.astelle.app.data.local.entity.DiaryEntryEntity
import com.astelle.app.data.local.entity.FolderEntity
import com.astelle.app.data.local.entity.HistoryEntity
import com.astelle.app.data.local.entity.NoteEntity
import com.astelle.app.data.local.entity.TodoEntity

@Database(
    entities = [
        NoteEntity::class,
        FolderEntity::class,
        TodoEntity::class,
        HistoryEntity::class,
        DiaryEntryEntity::class,
    ],
    // v4：新增 folders 表 + notes.folderId。
    // v5：folders.isPinned（文件夹置顶，④）。
    // v6：todos 重建（去 planDayId 外键，加 note/parentId 母子项）+ 新增 histories（历史正计时）
    //     —— 14 号计划。**真 Migration**，从 v5 起就不允许清库（数据是用户的）。
    // v7：notes.deletedAt（回收站软删除）。只加一列，不动任何数据。
    // v8：新增 diary_entries（日记，一天一页，epochDay 唯一索引）。只建表。
    version = 8,
    exportSchema = false,
)
abstract class AstelleDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun folderDao(): FolderDao
    abstract fun todoDao(): TodoDao
    abstract fun historyDao(): HistoryDao
    abstract fun diaryDao(): DiaryDao

    companion object {
        const val NAME = "astelle.db"

        /** v4→5：folders 加 isPinned。只加列不动数据 —— 数据是用户的（产品红线） */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE folders ADD COLUMN isPinned INTEGER NOT NULL DEFAULT 0")
            }
        }

        /**
         * v5→v6：todos 换代（去 planDayId 外键、加 note/parentId），新增 histories，
         * 顺手清掉从没露出过 UI 的 plan_days 旧概念。
         * ⚠️ 换表用「建新表 + 搬数据 + 换名」三步走 —— SQLite 的 DROP COLUMN 老版本不支持。
         */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `todos_new` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `title` TEXT NOT NULL,
                        `note` TEXT NOT NULL DEFAULT '',
                        `isDone` INTEGER NOT NULL DEFAULT 0,
                        `dueEpochDay` INTEGER,
                        `parentId` TEXT,
                        `createdAt` INTEGER NOT NULL DEFAULT 0,
                        `doneAt` INTEGER,
                        `sortOrder` INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO todos_new (id, title, note, isDone, dueEpochDay, parentId, createdAt, doneAt, sortOrder)
                    SELECT id, title, '', isDone, dueEpochDay, NULL, createdAt, doneAt, sortOrder FROM todos
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE todos")
                db.execSQL("ALTER TABLE todos_new RENAME TO todos")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_todos_dueEpochDay` ON `todos` (`dueEpochDay`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_todos_isDone` ON `todos` (`isDone`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_todos_parentId` ON `todos` (`parentId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `histories` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `title` TEXT NOT NULL,
                        `note` TEXT NOT NULL DEFAULT '',
                        `startEpochDay` INTEGER NOT NULL,
                        `isPinned` INTEGER NOT NULL DEFAULT 0,
                        `sortOrder` INTEGER NOT NULL DEFAULT 0
                    )
                    """.trimIndent()
                )

                // plan_days：从 v4 存在但从未有 UI 入口（无用户数据可言），随 v6 退场
                db.execSQL("DROP TABLE IF EXISTS plan_days")
            }
        }

        /**
         * v6→v7：notes 加 `deletedAt`（回收站）。
         *
         * 只加一列、可空、不动现有行 —— 老笔记的 `deletedAt` 自动是 NULL，
         * 也就是「全部正常存活」，这正是想要的结果。
         */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE notes ADD COLUMN deletedAt INTEGER")
            }
        }

        /**
         * v7→v8：建 `diary_entries`（日记）。
         *
         * 只建表建索引，**不碰任何现有表** —— 老笔记/分类/待办/历史一行都不动。
         * `epochDay` 的唯一索引就是「一天一页」这条规矩的数据库级兜底。
         * 列的顺序/类型要和 Room 生成的建表语句完全一致，否则打开时校验会失败。
         */
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `diary_entries` (" +
                        "`id` TEXT NOT NULL, " +
                        "`epochDay` INTEGER NOT NULL, " +
                        "`title` TEXT NOT NULL, " +
                        "`content` TEXT NOT NULL, " +
                        "`mood` TEXT, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "`updatedAt` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`id`))",
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS " +
                        "`index_diary_entries_epochDay` ON `diary_entries` (`epochDay`)",
                )
            }
        }
    }
}

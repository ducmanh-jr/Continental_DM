package com.dayspace.app.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TaskEntity::class,
        DailyJournalEntity::class,
        FeedPostEntity::class,
        GoalEntity::class,
        HabitEntity::class,
        HabitRecordEntity::class,
        CalendarEventEntity::class,
        CollectionEntity::class,
        CollectionImageEntity::class,
        NoteEntity::class,
        ExpenseEntity::class,
        AppSettingsEntity::class,
        FeedPostFtsEntity::class,
        TaskFtsEntity::class,
        DailyJournalFtsEntity::class,
        NoteFtsEntity::class,
        GoalFtsEntity::class,
        ExpenseFtsEntity::class,
        CollectionImageFtsEntity::class
    ],
    version = 12,
    exportSchema = false
)
abstract class DaySpaceDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun dailyJournalDao(): DailyJournalDao
    abstract fun feedPostDao(): FeedPostDao
    abstract fun goalDao(): GoalDao
    abstract fun habitDao(): HabitDao
    abstract fun calendarEventDao(): CalendarEventDao
    abstract fun collectionDao(): CollectionDao
    abstract fun noteDao(): NoteDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun appSettingsDao(): AppSettingsDao

    companion object {
        @Volatile
        private var INSTANCE: DaySpaceDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `feed_posts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `content` TEXT NOT NULL,
                        `imagePaths` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_feed_posts_createdAt` ON `feed_posts` (`createdAt`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_journals_new` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateKey` TEXT NOT NULL,
                        `completedSummary` TEXT NOT NULL,
                        `achievements` TEXT NOT NULL,
                        `unfinishedSummary` TEXT NOT NULL,
                        `difficulties` TEXT NOT NULL,
                        `lessonsLearned` TEXT NOT NULL,
                        `tomorrowGoal1` TEXT NOT NULL,
                        `tomorrowGoal2` TEXT NOT NULL,
                        `tomorrowGoal3` TEXT NOT NULL,
                        `freeNotes` TEXT NOT NULL,
                        `attachedImagePaths` TEXT NOT NULL,
                        `rating` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `daily_journals_new` (
                        `id`, `dateKey`, `completedSummary`, `achievements`, `unfinishedSummary`,
                        `difficulties`, `lessonsLearned`, `tomorrowGoal1`, `tomorrowGoal2`, `tomorrowGoal3`,
                        `freeNotes`, `attachedImagePaths`, `rating`, `createdAt`, `updatedAt`
                    )
                    SELECT
                        `id`, `dateKey`, `completedSummary`, `achievements`, `unfinishedSummary`,
                        `difficulties`, `lessonsLearned`, `tomorrowGoal1`, `tomorrowGoal2`, `tomorrowGoal3`,
                        `freeNotes`, `attachedImagePaths`, `rating`, `updatedAt`, `updatedAt`
                    FROM `daily_journals`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `daily_journals`")
                db.execSQL("ALTER TABLE `daily_journals_new` RENAME TO `daily_journals`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_daily_journals_dateKey` ON `daily_journals` (`dateKey`)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `goals` ADD COLUMN `createdAt` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE `goals` SET `createdAt` = `updatedAt` WHERE `createdAt` = 0")

                db.execSQL("ALTER TABLE `calendar_events` ADD COLUMN `createdAt` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE `calendar_events` SET `createdAt` = `startMillis` WHERE `createdAt` = 0")

                db.execSQL("ALTER TABLE `notes` ADD COLUMN `createdAt` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE `notes` SET `createdAt` = `updatedAt` WHERE `createdAt` = 0")

                db.execSQL("ALTER TABLE `expenses` ADD COLUMN `createdAt` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE `expenses` SET `createdAt` = `dateMillis` WHERE `createdAt` = 0")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `collection_images` ADD COLUMN `isPinned` INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `reviewRating` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `reviewComment` TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `focusMinutes` INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `feed_posts` ADD COLUMN `spaceId` INTEGER NOT NULL DEFAULT 1")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `habits` ADD COLUMN `chartScope` TEXT NOT NULL DEFAULT 'WEEK'")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `app_settings` ADD COLUMN `inspirationEnabled` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `app_settings` ADD COLUMN `inspirationIntervalMinutes` INTEGER NOT NULL DEFAULT 120")
                db.execSQL("ALTER TABLE `app_settings` ADD COLUMN `inspirationContentMode` TEXT NOT NULL DEFAULT 'BOTH'")
                db.execSQL("ALTER TABLE `app_settings` ADD COLUMN `inspirationSoundMode` TEXT NOT NULL DEFAULT 'SOUND_VIBRATE'")
                db.execSQL("ALTER TABLE `app_settings` ADD COLUMN `inspirationQuietHoursEnabled` INTEGER NOT NULL DEFAULT 1")
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `app_settings` ADD COLUMN `journalPinCode` TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tasks_isImportant_updatedAt` ON `tasks` (`isImportant`, `updatedAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_feed_posts_spaceId_createdAt` ON `feed_posts` (`spaceId`, `createdAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_goals_isStarred_updatedAt` ON `goals` (`isStarred`, `updatedAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_habit_records_dateKey` ON `habit_records` (`dateKey`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_collection_images_createdAt` ON `collection_images` (`createdAt`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_isTrashed_isStarred_updatedAt` ON `notes` (`isTrashed`, `isStarred`, `updatedAt`)")
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS `feed_posts_fts` USING FTS4(`content` TEXT NOT NULL, tokenize=unicode61, content=`feed_posts`)")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_feed_posts_fts_BEFORE_UPDATE BEFORE UPDATE ON `feed_posts` BEGIN DELETE FROM `feed_posts_fts` WHERE `docid`=OLD.`rowid`; END")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_feed_posts_fts_BEFORE_DELETE BEFORE DELETE ON `feed_posts` BEGIN DELETE FROM `feed_posts_fts` WHERE `docid`=OLD.`rowid`; END")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_feed_posts_fts_AFTER_UPDATE AFTER UPDATE ON `feed_posts` BEGIN INSERT INTO `feed_posts_fts`(`docid`, `content`) VALUES (NEW.`rowid`, NEW.`content`); END")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_feed_posts_fts_AFTER_INSERT AFTER INSERT ON `feed_posts` BEGIN INSERT INTO `feed_posts_fts`(`docid`, `content`) VALUES (NEW.`rowid`, NEW.`content`); END")

                db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS `tasks_fts` USING FTS4(`title` TEXT NOT NULL, `category` TEXT NOT NULL, `description` TEXT NOT NULL, `tags` TEXT NOT NULL, tokenize=unicode61, content=`tasks`)")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_tasks_fts_BEFORE_UPDATE BEFORE UPDATE ON `tasks` BEGIN DELETE FROM `tasks_fts` WHERE `docid`=OLD.`rowid`; END")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_tasks_fts_BEFORE_DELETE BEFORE DELETE ON `tasks` BEGIN DELETE FROM `tasks_fts` WHERE `docid`=OLD.`rowid`; END")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_tasks_fts_AFTER_UPDATE AFTER UPDATE ON `tasks` BEGIN INSERT INTO `tasks_fts`(`docid`, `title`, `category`, `description`, `tags`) VALUES (NEW.`rowid`, NEW.`title`, NEW.`category`, NEW.`description`, NEW.`tags`); END")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_tasks_fts_AFTER_INSERT AFTER INSERT ON `tasks` BEGIN INSERT INTO `tasks_fts`(`docid`, `title`, `category`, `description`, `tags`) VALUES (NEW.`rowid`, NEW.`title`, NEW.`category`, NEW.`description`, NEW.`tags`); END")

                db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS `daily_journals_fts` USING FTS4(`dateKey` TEXT NOT NULL, `completedSummary` TEXT NOT NULL, `freeNotes` TEXT NOT NULL, `lessonsLearned` TEXT NOT NULL, `tomorrowGoal1` TEXT NOT NULL, tokenize=unicode61, content=`daily_journals`)")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_daily_journals_fts_BEFORE_UPDATE BEFORE UPDATE ON `daily_journals` BEGIN DELETE FROM `daily_journals_fts` WHERE `docid`=OLD.`rowid`; END")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_daily_journals_fts_BEFORE_DELETE BEFORE DELETE ON `daily_journals` BEGIN DELETE FROM `daily_journals_fts` WHERE `docid`=OLD.`rowid`; END")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_daily_journals_fts_AFTER_UPDATE AFTER UPDATE ON `daily_journals` BEGIN INSERT INTO `daily_journals_fts`(`docid`, `dateKey`, `completedSummary`, `freeNotes`, `lessonsLearned`, `tomorrowGoal1`) VALUES (NEW.`rowid`, NEW.`dateKey`, NEW.`completedSummary`, NEW.`freeNotes`, NEW.`lessonsLearned`, NEW.`tomorrowGoal1`); END")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_daily_journals_fts_AFTER_INSERT AFTER INSERT ON `daily_journals` BEGIN INSERT INTO `daily_journals_fts`(`docid`, `dateKey`, `completedSummary`, `freeNotes`, `lessonsLearned`, `tomorrowGoal1`) VALUES (NEW.`rowid`, NEW.`dateKey`, NEW.`completedSummary`, NEW.`freeNotes`, NEW.`lessonsLearned`, NEW.`tomorrowGoal1`); END")

                db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS `notes_fts` USING FTS4(`title` TEXT NOT NULL, `content` TEXT NOT NULL, `tags` TEXT NOT NULL, `folderName` TEXT NOT NULL, tokenize=unicode61, content=`notes`)")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_notes_fts_BEFORE_UPDATE BEFORE UPDATE ON `notes` BEGIN DELETE FROM `notes_fts` WHERE `docid`=OLD.`rowid`; END")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_notes_fts_BEFORE_DELETE BEFORE DELETE ON `notes` BEGIN DELETE FROM `notes_fts` WHERE `docid`=OLD.`rowid`; END")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_notes_fts_AFTER_UPDATE AFTER UPDATE ON `notes` BEGIN INSERT INTO `notes_fts`(`docid`, `title`, `content`, `tags`, `folderName`) VALUES (NEW.`rowid`, NEW.`title`, NEW.`content`, NEW.`tags`, NEW.`folderName`); END")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_notes_fts_AFTER_INSERT AFTER INSERT ON `notes` BEGIN INSERT INTO `notes_fts`(`docid`, `title`, `content`, `tags`, `folderName`) VALUES (NEW.`rowid`, NEW.`title`, NEW.`content`, NEW.`tags`, NEW.`folderName`); END")

                db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS `goals_fts` USING FTS4(`title` TEXT NOT NULL, `description` TEXT NOT NULL, tokenize=unicode61, content=`goals`)")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_goals_fts_BEFORE_UPDATE BEFORE UPDATE ON `goals` BEGIN DELETE FROM `goals_fts` WHERE `docid`=OLD.`rowid`; END")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_goals_fts_BEFORE_DELETE BEFORE DELETE ON `goals` BEGIN DELETE FROM `goals_fts` WHERE `docid`=OLD.`rowid`; END")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_goals_fts_AFTER_UPDATE AFTER UPDATE ON `goals` BEGIN INSERT INTO `goals_fts`(`docid`, `title`, `description`) VALUES (NEW.`rowid`, NEW.`title`, NEW.`description`); END")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_goals_fts_AFTER_INSERT AFTER INSERT ON `goals` BEGIN INSERT INTO `goals_fts`(`docid`, `title`, `description`) VALUES (NEW.`rowid`, NEW.`title`, NEW.`description`); END")

                db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS `expenses_fts` USING FTS4(`title` TEXT NOT NULL, `category` TEXT NOT NULL, `note` TEXT NOT NULL, tokenize=unicode61, content=`expenses`)")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_expenses_fts_BEFORE_UPDATE BEFORE UPDATE ON `expenses` BEGIN DELETE FROM `expenses_fts` WHERE `docid`=OLD.`rowid`; END")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_expenses_fts_BEFORE_DELETE BEFORE DELETE ON `expenses` BEGIN DELETE FROM `expenses_fts` WHERE `docid`=OLD.`rowid`; END")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_expenses_fts_AFTER_UPDATE AFTER UPDATE ON `expenses` BEGIN INSERT INTO `expenses_fts`(`docid`, `title`, `category`, `note`) VALUES (NEW.`rowid`, NEW.`title`, NEW.`category`, NEW.`note`); END")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_expenses_fts_AFTER_INSERT AFTER INSERT ON `expenses` BEGIN INSERT INTO `expenses_fts`(`docid`, `title`, `category`, `note`) VALUES (NEW.`rowid`, NEW.`title`, NEW.`category`, NEW.`note`); END")

                db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS `collection_images_fts` USING FTS4(`title` TEXT NOT NULL, `tags` TEXT NOT NULL, `description` TEXT NOT NULL, tokenize=unicode61, content=`collection_images`)")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_collection_images_fts_BEFORE_UPDATE BEFORE UPDATE ON `collection_images` BEGIN DELETE FROM `collection_images_fts` WHERE `docid`=OLD.`rowid`; END")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_collection_images_fts_BEFORE_DELETE BEFORE DELETE ON `collection_images` BEGIN DELETE FROM `collection_images_fts` WHERE `docid`=OLD.`rowid`; END")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_collection_images_fts_AFTER_UPDATE AFTER UPDATE ON `collection_images` BEGIN INSERT INTO `collection_images_fts`(`docid`, `title`, `tags`, `description`) VALUES (NEW.`rowid`, NEW.`title`, NEW.`tags`, NEW.`description`); END")
                db.execSQL("CREATE TRIGGER IF NOT EXISTS room_fts_content_sync_collection_images_fts_AFTER_INSERT AFTER INSERT ON `collection_images` BEGIN INSERT INTO `collection_images_fts`(`docid`, `title`, `tags`, `description`) VALUES (NEW.`rowid`, NEW.`title`, NEW.`tags`, NEW.`description`); END")

                db.execSQL("INSERT INTO `feed_posts_fts`(`feed_posts_fts`) VALUES('rebuild')")
                db.execSQL("INSERT INTO `tasks_fts`(`tasks_fts`) VALUES('rebuild')")
                db.execSQL("INSERT INTO `daily_journals_fts`(`daily_journals_fts`) VALUES('rebuild')")
                db.execSQL("INSERT INTO `notes_fts`(`notes_fts`) VALUES('rebuild')")
                db.execSQL("INSERT INTO `goals_fts`(`goals_fts`) VALUES('rebuild')")
                db.execSQL("INSERT INTO `expenses_fts`(`expenses_fts`) VALUES('rebuild')")
                db.execSQL("INSERT INTO `collection_images_fts`(`collection_images_fts`) VALUES('rebuild')")
            }
        }

        fun getInstance(context: Context): DaySpaceDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DaySpaceDatabase::class.java,
                    "dayspace.db"
                )
                    .addMigrations(
                        MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4,
                        MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7,
                        MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10,
                        MIGRATION_10_11, MIGRATION_11_12
                    )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

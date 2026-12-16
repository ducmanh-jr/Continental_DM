package com.dayspace.app.data.database

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Fts4
import androidx.room.FtsOptions
import androidx.room.Index
import androidx.room.PrimaryKey
import com.dayspace.app.domain.model.AppLanguage
import com.dayspace.app.domain.model.AppThemeMode
import com.dayspace.app.domain.model.GoalScope
import com.dayspace.app.domain.model.TaskPriority
import com.dayspace.app.domain.model.TaskStatus

@Entity(
    tableName = "tasks",
    indices = [Index("status"), Index("dueDate"), Index("priority"), Index(value = ["isImportant", "updatedAt"])]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val startDate: Long? = null,
    val dueDate: Long? = null,
    val priority: String = TaskPriority.MEDIUM.name,
    val status: String = TaskStatus.TODO.name,
    val category: String = "Cá nhân",
    val tags: String = "",
    val isImportant: Boolean = false,
    val reviewRating: Int = 0,
    val reviewComment: String = "",
    val focusMinutes: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "daily_journals",
    indices = [Index(value = ["dateKey"])]
)
data class DailyJournalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String, // YYYY-MM-DD
    val completedSummary: String = "",
    val achievements: String = "",
    val unfinishedSummary: String = "",
    val difficulties: String = "",
    val lessonsLearned: String = "",
    val tomorrowGoal1: String = "",
    val tomorrowGoal2: String = "",
    val tomorrowGoal3: String = "",
    val freeNotes: String = "",
    val attachedImagePaths: String = "",
    val rating: Int = 0, // 0..5
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "feed_posts",
    indices = [Index("createdAt"), Index(value = ["spaceId", "createdAt"])]
)
data class FeedPostEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val content: String = "",
    val imagePaths: String = "", // |-separated local file paths
    val spaceId: Int = 1, // 1 = Trang chủ 1, 2 = Trang chủ 2 (Quotes), 3 = Trang chủ 3 (Markdown/ChatGPT)
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "goals",
    indices = [Index("scope"), Index("isStarred"), Index(value = ["isStarred", "updatedAt"])]
)
data class GoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val scope: String = GoalScope.MONTHLY.name,
    val startDate: Long = System.currentTimeMillis(),
    val endDate: Long? = null,
    val priority: String = TaskPriority.MEDIUM.name,
    val progressPercent: Int = 0, // 0..100
    val stepsJson: String = "[]", // JSON array of steps {title, done}
    val status: String = TaskStatus.IN_PROGRESS.name,
    val imagePath: String? = null,
    val isStarred: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val frequencyDays: String = "1,2,3,4,5,6,7", // 1=Mon..7=Sun
    val chartScope: String = "WEEK", // DAY, WEEK, MONTH, YEAR
    val colorHex: Long = 0xFF0F6CBD,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "habit_records",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("habitId"), Index(value = ["habitId", "dateKey"], unique = true), Index("dateKey")]
)
data class HabitRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val dateKey: String, // YYYY-MM-DD
    val completed: Boolean = true,
    val completedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "calendar_events",
    indices = [Index("startMillis")]
)
data class CalendarEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val category: String = "Cá nhân", // Học tập, Làm việc, Sự kiện, Nhắc nhở
    val startMillis: Long,
    val endMillis: Long,
    val location: String = "",
    val colorHex: Long = 0xFF0F6CBD,
    val reminderMinutesBefore: Int = 15,
    val isAllDay: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "collections")
data class CollectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "collection_images",
    foreignKeys = [
        ForeignKey(
            entity = CollectionEntity::class,
            parentColumns = ["id"],
            childColumns = ["collectionId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("collectionId"), Index("isFavorite"), Index("createdAt")]
)
data class CollectionImageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val collectionId: Long? = null,
    val extraCollectionIds: String = "", // comma-separated IDs for multi-group support
    val localFilePath: String,
    val title: String = "",
    val description: String = "",
    val tags: String = "",
    val aspectRatio: Float = 0.8f,
    val isFavorite: Boolean = false,
    val isPinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "notes",
    indices = [Index("folderName"), Index("noteType"), Index("isStarred"), Index(value = ["isTrashed", "isStarred", "updatedAt"])]
)
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String = "",
    val noteType: String = "NOTE", // NOTE, SHOPPING, REMINDER, DOCUMENT
    val folderName: String = "Ghi chú",
    val tags: String = "",
    val isStarred: Boolean = false,
    val isTrashed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "expenses",
    indices = [Index("dateMillis"), Index("category")]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amount: Double,
    val isIncome: Boolean = false,
    val category: String = "Ăn uống",
    val note: String = "",
    val dateMillis: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val displayName: String = "Bạn",
    val subtitleEmail: String = "Không gian cá nhân · Offline",
    val birthDate: String = "",
    val avatarPath: String = "",
    val language: String = AppLanguage.VI.code,
    val themeMode: String = AppThemeMode.SYSTEM.name,
    val dailyReminderEnabled: Boolean = true,
    val dailyReminderHour: Int = 20,
    val dailyReminderMinute: Int = 30,
    val dailyReminderDays: String = "1,2,3,4,5,6,7",
    val dailyReminderText: String = "Hôm nay bạn đã làm được gì? Mục tiêu cho ngày mai là gì?",
    val morningReminderEnabled: Boolean = false,
    val morningReminderHour: Int = 7,
    val morningReminderMinute: Int = 30,
    val pinCode: String = "",
    val journalPinCode: String = "",
    val homeWidgetsOrder: String = "JOURNAL,RECENT,TASKS,PHOTOS",
    val inspirationEnabled: Boolean = true,
    val inspirationIntervalMinutes: Int = 60, // 0 = 3 fixed daily slots; 15,30,45,60,120,180,240,360
    val inspirationContentMode: String = "BOTH", // QUOTES, REFLECTION, BOTH
    val inspirationSoundMode: String = "SOUND_VIBRATE", // SOUND_VIBRATE, VIBRATE_ONLY, SILENT
    val inspirationQuietHoursEnabled: Boolean = true
)

@Fts4(contentEntity = FeedPostEntity::class, tokenizer = FtsOptions.TOKENIZER_UNICODE61)
@Entity(tableName = "feed_posts_fts")
data class FeedPostFtsEntity(
    val content: String
)

@Fts4(contentEntity = TaskEntity::class, tokenizer = FtsOptions.TOKENIZER_UNICODE61)
@Entity(tableName = "tasks_fts")
data class TaskFtsEntity(
    val title: String,
    val category: String,
    val description: String,
    val tags: String
)

@Fts4(contentEntity = DailyJournalEntity::class, tokenizer = FtsOptions.TOKENIZER_UNICODE61)
@Entity(tableName = "daily_journals_fts")
data class DailyJournalFtsEntity(
    val dateKey: String,
    val completedSummary: String,
    val freeNotes: String,
    val lessonsLearned: String,
    val tomorrowGoal1: String
)

@Fts4(contentEntity = NoteEntity::class, tokenizer = FtsOptions.TOKENIZER_UNICODE61)
@Entity(tableName = "notes_fts")
data class NoteFtsEntity(
    val title: String,
    val content: String,
    val tags: String,
    val folderName: String
)

@Fts4(contentEntity = GoalEntity::class, tokenizer = FtsOptions.TOKENIZER_UNICODE61)
@Entity(tableName = "goals_fts")
data class GoalFtsEntity(
    val title: String,
    val description: String
)

@Fts4(contentEntity = ExpenseEntity::class, tokenizer = FtsOptions.TOKENIZER_UNICODE61)
@Entity(tableName = "expenses_fts")
data class ExpenseFtsEntity(
    val title: String,
    val category: String,
    val note: String
)

@Fts4(contentEntity = CollectionImageEntity::class, tokenizer = FtsOptions.TOKENIZER_UNICODE61)
@Entity(tableName = "collection_images_fts")
data class CollectionImageFtsEntity(
    val title: String,
    val tags: String,
    val description: String
)

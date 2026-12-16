package com.dayspace.app.data.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY isImportant DESC, updatedAt DESC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY updatedAt DESC")
    suspend fun getAllOnce(): List<TaskEntity>

    @Query("SELECT tasks.* FROM tasks JOIN tasks_fts ON tasks.id = tasks_fts.rowid WHERE tasks_fts MATCH :ftsQuery ORDER BY tasks.isImportant DESC, tasks.updatedAt DESC LIMIT :limit")
    suspend fun searchFts(ftsQuery: String, limit: Int): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE title LIKE :pattern OR category LIKE :pattern OR description LIKE :pattern OR tags LIKE :pattern ORDER BY isImportant DESC, updatedAt DESC LIMIT :limit")
    suspend fun searchLike(pattern: String, limit: Int): List<TaskEntity>

    @Query("SELECT * FROM tasks ORDER BY isImportant DESC, updatedAt DESC LIMIT :limit")
    suspend fun getRecentForSearch(limit: Int): List<TaskEntity>

    @Upsert
    suspend fun upsert(task: TaskEntity): Long

    @Delete
    suspend fun delete(task: TaskEntity)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE tasks SET focusMinutes = focusMinutes + :addedMinutes, updatedAt = :updatedAt WHERE id = :taskId")
    suspend fun addFocusMinutes(taskId: Long, addedMinutes: Int, updatedAt: Long)

    @Query("DELETE FROM tasks")
    suspend fun clearAll()
}

@Dao
interface DailyJournalDao {
    @Query("SELECT * FROM daily_journals ORDER BY dateKey DESC, createdAt DESC")
    fun observeAll(): Flow<List<DailyJournalEntity>>

    @Query("SELECT * FROM daily_journals WHERE dateKey = :dateKey ORDER BY createdAt DESC")
    fun observeByDate(dateKey: String): Flow<List<DailyJournalEntity>>

    @Query("SELECT * FROM daily_journals WHERE dateKey = :dateKey ORDER BY createdAt DESC LIMIT 1")
    suspend fun getByDateOnce(dateKey: String): DailyJournalEntity?

    @Query("SELECT * FROM daily_journals ORDER BY dateKey DESC, createdAt DESC")
    suspend fun getAllOnce(): List<DailyJournalEntity>

    @Query("SELECT daily_journals.* FROM daily_journals JOIN daily_journals_fts ON daily_journals.id = daily_journals_fts.rowid WHERE daily_journals_fts MATCH :ftsQuery ORDER BY daily_journals.dateKey DESC, daily_journals.createdAt DESC LIMIT :limit")
    suspend fun searchFts(ftsQuery: String, limit: Int): List<DailyJournalEntity>

    @Query("SELECT * FROM daily_journals WHERE dateKey LIKE :pattern OR completedSummary LIKE :pattern OR freeNotes LIKE :pattern OR lessonsLearned LIKE :pattern OR tomorrowGoal1 LIKE :pattern ORDER BY dateKey DESC, createdAt DESC LIMIT :limit")
    suspend fun searchLike(pattern: String, limit: Int): List<DailyJournalEntity>

    @Query("SELECT * FROM daily_journals ORDER BY dateKey DESC, createdAt DESC LIMIT :limit")
    suspend fun getRecentForSearch(limit: Int): List<DailyJournalEntity>

    @Upsert
    suspend fun upsert(journal: DailyJournalEntity): Long

    @Delete
    suspend fun delete(journal: DailyJournalEntity)

    @Query("DELETE FROM daily_journals")
    suspend fun clearAll()
}

@Dao
interface FeedPostDao {
    @Query("SELECT * FROM feed_posts ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<FeedPostEntity>>

    @Query("SELECT * FROM feed_posts ORDER BY createdAt DESC LIMIT :limit")
    fun observePage(limit: Int): Flow<List<FeedPostEntity>>

    @Query("SELECT COUNT(*) FROM feed_posts")
    fun observeCount(): Flow<Int>

    @Query("SELECT * FROM feed_posts ORDER BY createdAt DESC")
    suspend fun getAllOnce(): List<FeedPostEntity>

    @Query("SELECT feed_posts.* FROM feed_posts JOIN feed_posts_fts ON feed_posts.id = feed_posts_fts.rowid WHERE feed_posts_fts MATCH :ftsQuery ORDER BY feed_posts.createdAt DESC LIMIT :limit")
    suspend fun searchFts(ftsQuery: String, limit: Int): List<FeedPostEntity>

    @Query("SELECT * FROM feed_posts WHERE content LIKE :pattern ORDER BY createdAt DESC LIMIT :limit")
    suspend fun searchLike(pattern: String, limit: Int): List<FeedPostEntity>

    @Query("SELECT * FROM feed_posts ORDER BY createdAt DESC LIMIT :limit")
    suspend fun getRecentForSearch(limit: Int): List<FeedPostEntity>

    @Upsert
    suspend fun upsert(post: FeedPostEntity): Long

    @Delete
    suspend fun delete(post: FeedPostEntity)

    @Query("DELETE FROM feed_posts")
    suspend fun clearAll()
}

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals ORDER BY isStarred DESC, updatedAt DESC")
    fun observeAll(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals ORDER BY updatedAt DESC")
    suspend fun getAllOnce(): List<GoalEntity>

    @Query("SELECT goals.* FROM goals JOIN goals_fts ON goals.id = goals_fts.rowid WHERE goals_fts MATCH :ftsQuery ORDER BY goals.isStarred DESC, goals.updatedAt DESC LIMIT :limit")
    suspend fun searchFts(ftsQuery: String, limit: Int): List<GoalEntity>

    @Query("SELECT * FROM goals WHERE title LIKE :pattern OR description LIKE :pattern ORDER BY isStarred DESC, updatedAt DESC LIMIT :limit")
    suspend fun searchLike(pattern: String, limit: Int): List<GoalEntity>

    @Query("SELECT * FROM goals ORDER BY isStarred DESC, updatedAt DESC LIMIT :limit")
    suspend fun getRecentForSearch(limit: Int): List<GoalEntity>

    @Upsert
    suspend fun upsert(goal: GoalEntity): Long

    @Delete
    suspend fun delete(goal: GoalEntity)

    @Query("DELETE FROM goals")
    suspend fun clearAll()
}

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits ORDER BY createdAt DESC")
    fun observeHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habit_records ORDER BY dateKey DESC")
    fun observeRecords(): Flow<List<HabitRecordEntity>>

    @Query("SELECT * FROM habits")
    suspend fun getHabitsOnce(): List<HabitEntity>

    @Query("SELECT * FROM habit_records")
    suspend fun getRecordsOnce(): List<HabitRecordEntity>

    @Upsert
    suspend fun upsertHabit(habit: HabitEntity): Long

    @Delete
    suspend fun deleteHabit(habit: HabitEntity)

    @Upsert
    suspend fun upsertRecord(record: HabitRecordEntity): Long

    @Query("DELETE FROM habit_records WHERE habitId = :habitId AND dateKey = :dateKey")
    suspend fun deleteRecord(habitId: Long, dateKey: String)

    @Query("DELETE FROM habits")
    suspend fun clearAllHabits()
}

@Dao
interface CalendarEventDao {
    @Query("SELECT * FROM calendar_events ORDER BY startMillis ASC")
    fun observeAll(): Flow<List<CalendarEventEntity>>

    @Query("SELECT * FROM calendar_events ORDER BY startMillis ASC")
    suspend fun getAllOnce(): List<CalendarEventEntity>

    @Upsert
    suspend fun upsert(event: CalendarEventEntity): Long

    @Delete
    suspend fun delete(event: CalendarEventEntity)

    @Query("DELETE FROM calendar_events")
    suspend fun clearAll()
}

@Dao
interface CollectionDao {
    @Query("SELECT * FROM collections ORDER BY createdAt DESC")
    fun observeCollections(): Flow<List<CollectionEntity>>

    @Query("SELECT * FROM collection_images ORDER BY createdAt DESC")
    fun observeImages(): Flow<List<CollectionImageEntity>>

    @Query("SELECT * FROM collection_images ORDER BY createdAt DESC LIMIT :limit")
    fun observeImagesPage(limit: Int): Flow<List<CollectionImageEntity>>

    @Query("SELECT COUNT(*) FROM collection_images")
    fun observeImageCount(): Flow<Int>

    @Query("SELECT * FROM collections")
    suspend fun getCollectionsOnce(): List<CollectionEntity>

    @Query("SELECT * FROM collection_images")
    suspend fun getImagesOnce(): List<CollectionImageEntity>

    @Query("SELECT collection_images.* FROM collection_images JOIN collection_images_fts ON collection_images.id = collection_images_fts.rowid WHERE collection_images_fts MATCH :ftsQuery ORDER BY collection_images.createdAt DESC LIMIT :limit")
    suspend fun searchImagesFts(ftsQuery: String, limit: Int): List<CollectionImageEntity>

    @Query("SELECT * FROM collection_images WHERE title LIKE :pattern OR tags LIKE :pattern OR description LIKE :pattern ORDER BY createdAt DESC LIMIT :limit")
    suspend fun searchImagesLike(pattern: String, limit: Int): List<CollectionImageEntity>

    @Query("SELECT * FROM collection_images ORDER BY createdAt DESC LIMIT :limit")
    suspend fun getRecentImagesForSearch(limit: Int): List<CollectionImageEntity>

    @Upsert
    suspend fun upsertCollection(collection: CollectionEntity): Long

    @Delete
    suspend fun deleteCollection(collection: CollectionEntity)

    @Upsert
    suspend fun upsertImage(image: CollectionImageEntity): Long

    @Delete
    suspend fun deleteImage(image: CollectionImageEntity)

    @Query("DELETE FROM collections")
    suspend fun clearAllCollections()

    @Query("DELETE FROM collection_images")
    suspend fun clearAllImages()
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes WHERE isTrashed = 0 ORDER BY isStarred DESC, updatedAt DESC")
    fun observeActive(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE isTrashed = 0 ORDER BY isStarred DESC, updatedAt DESC LIMIT :limit")
    fun observeActivePage(limit: Int): Flow<List<NoteEntity>>

    @Query("SELECT COUNT(*) FROM notes WHERE isTrashed = 0")
    fun observeActiveCount(): Flow<Int>

    @Query("SELECT * FROM notes WHERE isTrashed = 1 ORDER BY updatedAt DESC")
    fun observeTrashed(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes")
    suspend fun getAllOnce(): List<NoteEntity>

    @Query("SELECT notes.* FROM notes JOIN notes_fts ON notes.id = notes_fts.rowid WHERE notes_fts MATCH :ftsQuery AND notes.isTrashed = 0 ORDER BY notes.isStarred DESC, notes.updatedAt DESC LIMIT :limit")
    suspend fun searchActiveFts(ftsQuery: String, limit: Int): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE isTrashed = 0 AND (title LIKE :pattern OR content LIKE :pattern OR tags LIKE :pattern OR folderName LIKE :pattern) ORDER BY isStarred DESC, updatedAt DESC LIMIT :limit")
    suspend fun searchActiveLike(pattern: String, limit: Int): List<NoteEntity>

    @Query("SELECT * FROM notes WHERE isTrashed = 0 ORDER BY isStarred DESC, updatedAt DESC LIMIT :limit")
    suspend fun getRecentActiveForSearch(limit: Int): List<NoteEntity>

    @Upsert
    suspend fun upsert(note: NoteEntity): Long

    @Delete
    suspend fun delete(note: NoteEntity)

    @Query("DELETE FROM notes")
    suspend fun clearAll()
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY dateMillis DESC")
    fun observeAll(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY dateMillis DESC")
    suspend fun getAllOnce(): List<ExpenseEntity>

    @Query("SELECT expenses.* FROM expenses JOIN expenses_fts ON expenses.id = expenses_fts.rowid WHERE expenses_fts MATCH :ftsQuery ORDER BY expenses.dateMillis DESC LIMIT :limit")
    suspend fun searchFts(ftsQuery: String, limit: Int): List<ExpenseEntity>

    @Query("SELECT * FROM expenses WHERE title LIKE :pattern OR category LIKE :pattern OR note LIKE :pattern ORDER BY dateMillis DESC LIMIT :limit")
    suspend fun searchLike(pattern: String, limit: Int): List<ExpenseEntity>

    @Query("SELECT * FROM expenses ORDER BY dateMillis DESC LIMIT :limit")
    suspend fun getRecentForSearch(limit: Int): List<ExpenseEntity>

    @Upsert
    suspend fun upsert(expense: ExpenseEntity): Long

    @Delete
    suspend fun delete(expense: ExpenseEntity)

    @Query("DELETE FROM expenses")
    suspend fun clearAll()
}

@Dao
interface AppSettingsDao {
    @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
    fun observeSettings(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettingsOnce(): AppSettingsEntity?

    @Upsert
    suspend fun upsert(settings: AppSettingsEntity)
}

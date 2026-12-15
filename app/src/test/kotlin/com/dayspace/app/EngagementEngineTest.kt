package com.dayspace.app

import com.dayspace.app.data.database.CollectionImageEntity
import com.dayspace.app.data.database.DailyJournalEntity
import com.dayspace.app.data.database.ExpenseEntity
import com.dayspace.app.data.database.FeedPostEntity
import com.dayspace.app.data.database.GoalEntity
import com.dayspace.app.data.database.HabitEntity
import com.dayspace.app.data.database.HabitRecordEntity
import com.dayspace.app.data.database.NoteEntity
import com.dayspace.app.data.database.TaskEntity
import com.dayspace.app.domain.model.CompanionMood
import com.dayspace.app.domain.model.EngagementEngine
import com.dayspace.app.domain.model.FreshStartAction
import com.dayspace.app.domain.model.StreakTier
import com.dayspace.app.domain.model.TaskStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class EngagementEngineTest {

    private val zone = ZoneId.of("UTC")
    private val today = LocalDate.of(2026, 12, 15)

    @Test
    fun computeDailyMomentum_usesEndowedProgressAndHits100WhenLoopsClose() {
        val initial = EngagementEngine.computeDailyMomentum(
            tasks = listOf(TaskEntity(id = 1L, title = "Write code", status = TaskStatus.TODO.name)),
            habits = listOf(HabitEntity(id = 1L, title = "Read 20 pages")),
            habitRecords = emptyList(),
            journals = emptyList(),
            focusMinutesToday = 0,
            today = today,
            currentHour = 10,
            zoneId = zone
        )
        assertEquals(15, initial.progressPercent)
        assertEquals(CompanionMood.GENTLE_NUDGE, initial.mood)
        assertFalse(initial.isComplete)

        val todayNoon = today.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        val completed = EngagementEngine.computeDailyMomentum(
            tasks = listOf(TaskEntity(id = 1L, title = "Write code", status = TaskStatus.DONE.name, updatedAt = todayNoon, focusMinutes = 30)),
            habits = listOf(HabitEntity(id = 1L, title = "Read 20 pages")),
            habitRecords = listOf(HabitRecordEntity(habitId = 1L, dateKey = today.toString(), completed = true)),
            journals = listOf(DailyJournalEntity(id = 1L, dateKey = today.toString(), freeNotes = "Great day")),
            focusMinutesToday = 30,
            today = today,
            currentHour = 20,
            zoneId = zone
        )
        assertEquals(100, completed.progressPercent)
        assertEquals(CompanionMood.PROUD, completed.mood)
        assertTrue(completed.isComplete)

        val nightCare = EngagementEngine.computeDailyMomentum(
            tasks = emptyList(),
            habits = emptyList(),
            habitRecords = emptyList(),
            journals = emptyList(),
            focusMinutesToday = 0,
            today = today,
            currentHour = 23,
            zoneId = zone
        )
        assertEquals(CompanionMood.NIGHT_CARE, nightCare.mood)
    }

    @Test
    fun computeHabitStreakWithFreeze_protectsSingleMissedDayWhenShieldEarned() {
        val habit = HabitEntity(id = 1L, title = "Morning Walk", frequencyDays = "1,2,3,4,5,6,7")
        // 8 completed days in last 30 days -> 1 shield earned; missed yesterday (Dec 14) should be protected
        val doneDates = setOf(
            "2026-12-07",
            "2026-12-08",
            "2026-12-09",
            "2026-12-10",
            "2026-12-11",
            "2026-12-12",
            "2026-12-13",
            "2026-12-15"
        )
        val status = EngagementEngine.computeHabitStreakWithFreeze(habit, doneDates, today)
        assertEquals(1, status.rawStreak)
        assertEquals(8, status.effectiveStreak)
        assertEquals(1, status.shieldsEarned)
        assertEquals(0, status.shieldsRemaining)
        assertTrue(status.freezeProtected)
        assertEquals(StreakTier.SILVER, status.tier)
    }

    @Test
    fun buildTodayMoments_extractsOnlyTargetDateEvents() {
        val todayNoon = today.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        val yesterdayNoon = today.minusDays(1).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

        val moments = EngagementEngine.buildTodayMoments(
            dateKey = today.toString(),
            tasks = listOf(
                TaskEntity(id = 1L, title = "Ship build", status = TaskStatus.DONE.name, updatedAt = todayNoon),
                TaskEntity(id = 2L, title = "Old task", status = TaskStatus.DONE.name, updatedAt = yesterdayNoon)
            ),
            habits = listOf(HabitEntity(id = 5L, title = "Meditation")),
            habitRecords = listOf(HabitRecordEntity(habitId = 5L, dateKey = today.toString(), completed = true)),
            expenses = listOf(ExpenseEntity(id = 9L, title = "Matcha", amount = 55000.0, dateMillis = todayNoon)),
            images = listOf(CollectionImageEntity(id = 3L, localFilePath = "/tmp/p.jpg", createdAt = todayNoon)),
            isEnglish = true,
            zoneId = zone
        )
        assertEquals(4, moments.size)
        assertTrue(moments.any { it.insertText.contains("Ship build") })
        assertTrue(moments.any { it.insertText.contains("Meditation") })
        assertTrue(moments.any { it.insertText.contains("Matcha") })
        assertFalse(moments.any { it.insertText.contains("Old task") })
    }

    @Test
    fun buildWeeklyWrapped_aggregatesSevenDaysAndSelectsArchetypeAndPhoto() {
        val todayNoon = today.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        val report = EngagementEngine.buildWeeklyWrapped(
            tasks = listOf(
                TaskEntity(id = 1L, title = "T1", status = TaskStatus.DONE.name, updatedAt = todayNoon, focusMinutes = 60),
                TaskEntity(id = 2L, title = "T2", status = TaskStatus.DONE.name, updatedAt = todayNoon, focusMinutes = 45)
            ),
            goals = listOf(GoalEntity(id = 1L, title = "G1", status = TaskStatus.DONE.name, updatedAt = todayNoon)),
            habits = listOf(HabitEntity(id = 1L, title = "Workout")),
            habitRecords = listOf(HabitRecordEntity(habitId = 1L, dateKey = today.toString(), completed = true)),
            journals = listOf(DailyJournalEntity(id = 1L, dateKey = today.toString())),
            images = listOf(
                CollectionImageEntity(id = 1L, localFilePath = "/tmp/regular.jpg", createdAt = todayNoon),
                CollectionImageEntity(id = 2L, localFilePath = "/tmp/fav.jpg", isFavorite = true, createdAt = todayNoon - 1000)
            ),
            expenses = emptyList(),
            userTitle = "cậu chủ",
            today = today,
            zoneId = zone
        )
        assertEquals(2, report.tasksCompleted)
        assertEquals(105, report.totalFocusMinutes)
        assertEquals("/tmp/fav.jpg", report.highlightPhotoPath)
        assertEquals("Deep Focus Architect", report.archetypeTitleEn)
        assertTrue(report.butlerNoteVi.contains("cậu chủ"))
    }

    @Test
    fun pickMemoryFlashback_prefersOlderImagesAndHandlesEmpty() {
        assertNull(EngagementEngine.pickMemoryFlashback(emptyList(), today, zone))

        val olderMillis = today.minusDays(10).atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
        val todayMillis = today.atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
        val picked = EngagementEngine.pickMemoryFlashback(
            images = listOf(
                CollectionImageEntity(id = 1L, localFilePath = "/tmp/new.jpg", createdAt = todayMillis),
                CollectionImageEntity(id = 2L, localFilePath = "/tmp/old.jpg", createdAt = olderMillis)
            ),
            today = today,
            zoneId = zone
        )
        assertNotNull(picked)
        assertEquals(2L, picked?.image?.id)
        assertEquals(10L, picked?.daysAgo)
    }

    @Test
    fun computeDailyMomentum_supportsAutonomyPathsAndOverdrive() {
        val todayNoon = today.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        // Path ignoring habits completely still reaches 100% + Overdrive (15 + 45 + 25 + 25 = 110)
        val withoutHabits = EngagementEngine.computeDailyMomentum(
            tasks = listOf(TaskEntity(id = 1L, title = "Core work", status = TaskStatus.DONE.name, updatedAt = todayNoon)),
            habits = listOf(HabitEntity(id = 1L, title = "Optional habit")),
            habitRecords = emptyList(),
            journals = listOf(DailyJournalEntity(id = 1L, dateKey = today.toString())),
            focusMinutesToday = 25,
            today = today,
            currentHour = 19,
            zoneId = zone
        )
        assertEquals(100, withoutHabits.progressPercent)
        assertTrue(withoutHabits.isOverdrive)
        assertTrue(withoutHabits.rawScore > 100)
        assertTrue(withoutHabits.isComplete)
    }

    @Test
    fun pickSpacedResurfacingItem_prioritizesMilestonesAndRespectsDismissedAndTrashed() {
        val oneDayAgo = today.minusDays(1).atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
        val sevenDaysAgo = today.minusDays(7).atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
        val tenDaysAgo = today.minusDays(10).atTime(10, 0).atZone(zone).toInstant().toEpochMilli()

        val notes = listOf(
            NoteEntity(id = 1L, title = "Too fresh", content = "Should not resurface yet because 1 day old.", updatedAt = oneDayAgo),
            NoteEntity(id = 2L, title = "Trashed", content = "Deleted note with sufficient content length.", isTrashed = true, updatedAt = sevenDaysAgo),
            NoteEntity(id = 3L, title = "7d Wisdom", content = "Focus on one deep problem at a time.", updatedAt = sevenDaysAgo),
            NoteEntity(id = 4L, title = "10d Thought", content = "Regular reflection compounds clarity.", updatedAt = tenDaysAgo)
        )
        val picked = EngagementEngine.pickSpacedResurfacingItem(
            notes = notes,
            journals = emptyList(),
            feedPosts = emptyList(),
            dismissedIds = emptySet(),
            today = today,
            zoneId = zone
        )
        assertNotNull(picked)
        assertEquals("note_3", picked?.id)
        assertEquals(7L, picked?.daysAgo)

        val nextPicked = EngagementEngine.pickSpacedResurfacingItem(
            notes = notes,
            journals = emptyList(),
            feedPosts = listOf(
                FeedPostEntity(id = 9L, content = "Short", createdAt = sevenDaysAgo)
            ),
            dismissedIds = setOf("note_3"),
            today = today,
            zoneId = zone
        )
        assertEquals("note_4", nextPicked?.id)
    }

    @Test
    fun computeFreshStartPrompt_triggersInGoldenWindowsOnlyAndHonorsDismissal() {
        val sunday = LocalDate.of(2026, 12, 20)
        val monday = LocalDate.of(2026, 12, 14)
        val wednesday = LocalDate.of(2026, 12, 16)

        val sundayPrompt = EngagementEngine.computeFreshStartPrompt(today = sunday, currentHour = 19)
        assertEquals(FreshStartAction.OPEN_WEEKLY_WRAPPED, sundayPrompt?.action)

        val eveningPrompt = EngagementEngine.computeFreshStartPrompt(today = wednesday, currentHour = 21, hasJournalToday = false)
        assertEquals(FreshStartAction.OPEN_EVENING_CLOSURE, eveningPrompt?.action)
        assertNull(EngagementEngine.computeFreshStartPrompt(today = wednesday, currentHour = 21, hasJournalToday = true))

        val mondayPrompt = EngagementEngine.computeFreshStartPrompt(today = monday, currentHour = 8)
        assertNotNull(mondayPrompt)
        assertEquals(FreshStartAction.OPEN_GOALS, mondayPrompt?.action)
        assertNull(EngagementEngine.computeFreshStartPrompt(today = monday, currentHour = 8, dismissedIds = setOf(requireNotNull(mondayPrompt).id)))

        assertNull(EngagementEngine.computeFreshStartPrompt(today = wednesday, currentHour = 14))
    }

    @Test
    fun buildDynamicGoPrompts_adaptsToOverdueTasksAndEveningClosure() {
        val yesterdayMs = today.minusDays(1).atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
        val prompts = EngagementEngine.buildDynamicGoPrompts(
            tasks = listOf(TaskEntity(id = 1L, title = "Fix build", dueDate = yesterdayMs)),
            habits = listOf(HabitEntity(id = 1L, title = "Read")),
            habitRecords = emptyList(),
            journals = emptyList(),
            today = today,
            currentHour = 20,
            isEnglish = true,
            zoneId = zone
        )
        assertEquals(3, prompts.size)
        assertTrue(prompts[0].contains("Fix build"))
        assertTrue(prompts[1].contains("Read"))
        assertTrue(prompts[2].contains("reflect", ignoreCase = true))
    }

    @Test
    fun habitAnchorHelpers_roundTripAndParseLegacyNotes() {
        val formatted = EngagementEngine.formatHabitWithAnchor("Sau khi thức dậy", "Uống 300ml nước")
        assertEquals("Neo: Sau khi thức dậy · Uống 300ml nước", formatted)
        assertEquals("Sau khi thức dậy" to "Uống 300ml nước", EngagementEngine.parseHabitAnchor(formatted))

        val onlyAnchor = EngagementEngine.formatHabitWithAnchor("Before sleep", "")
        assertEquals("Neo: Before sleep", onlyAnchor)
        assertEquals("Before sleep" to "", EngagementEngine.parseHabitAnchor(onlyAnchor))

        assertEquals(null to "Ghi chú bình thường", EngagementEngine.parseHabitAnchor("Ghi chú bình thường"))
    }

    @Test
    fun computeHabitStreakWithFreeze_honorsBonusShieldsFromMysteryChest() {
        val habit = HabitEntity(id = 1L, title = "Stretch", frequencyDays = "1,2,3,4,5,6,7")
        // Only 3 days done in last 30 (<7 so 0 earned shields), missed Dec 14
        val doneDates = setOf("2026-12-12", "2026-12-13", "2026-12-15")
        val withoutBonus = EngagementEngine.computeHabitStreakWithFreeze(habit, doneDates, today, bonusShields = 0)
        assertEquals(1, withoutBonus.effectiveStreak)
        assertFalse(withoutBonus.freezeProtected)

        val withChestShield = EngagementEngine.computeHabitStreakWithFreeze(habit, doneDates, today, bonusShields = 1)
        assertEquals(3, withChestShield.effectiveStreak)
        assertTrue(withChestShield.freezeProtected)
        assertEquals(1, withChestShield.shieldsEarned)
        assertEquals(0, withChestShield.shieldsRemaining)
    }
}

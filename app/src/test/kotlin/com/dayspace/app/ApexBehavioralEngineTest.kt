package com.dayspace.app

import com.dayspace.app.data.database.CollectionImageEntity
import com.dayspace.app.data.database.DailyJournalEntity
import com.dayspace.app.data.database.ExpenseEntity
import com.dayspace.app.data.database.GoalEntity
import com.dayspace.app.data.database.HabitEntity
import com.dayspace.app.data.database.HabitRecordEntity
import com.dayspace.app.data.database.NoteEntity
import com.dayspace.app.data.database.TaskEntity
import com.dayspace.app.domain.model.ApexBehavioralEngine
import com.dayspace.app.domain.model.EngagementEngine
import com.dayspace.app.domain.model.MoodQuadrant
import com.dayspace.app.domain.model.MysteryRewardType
import com.dayspace.app.domain.model.ReadinessZone
import com.dayspace.app.domain.model.SanctuaryBloom
import com.dayspace.app.domain.model.SanctuarySpecies
import com.dayspace.app.domain.model.TaskStatus
import com.dayspace.app.domain.model.TimeCapsuleEntry
import com.dayspace.app.domain.model.UlyssesPact
import com.dayspace.app.domain.model.UlyssesPactStatus
import com.dayspace.app.domain.model.UlyssesPactType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class ApexBehavioralEngineTest {

    private val zone = ZoneId.of("UTC")
    private val today = LocalDate.of(2026, 12, 16)

    @Test
    fun computeCharacterProfile_computes5RadarAxesLevelAndAchievements() {
        val todayMs = today.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        val blooms = (1..5).map { idx ->
            SanctuaryBloom(
                id = "b$idx",
                dateKey = today.toString(),
                title = "Deep $idx",
                minutes = 25,
                species = SanctuarySpecies.PINE_GROVE,
                completed = true,
                createdAtMillis = todayMs
            )
        }
        val capsule = TimeCapsuleEntry(
            id = "c1",
            title = "Future",
            message = "Keep going",
            createdAtMillis = todayMs,
            unlockAtMillis = todayMs + 30 * 86_400_000L
        )
        val profile = ApexBehavioralEngine.computeCharacterProfile(
            tasks = listOf(TaskEntity(id = 1L, title = "Done", status = TaskStatus.DONE.name, focusMinutes = 90, updatedAt = todayMs)),
            goals = listOf(GoalEntity(id = 1L, title = "Goal", status = TaskStatus.DONE.name)),
            habits = listOf(HabitEntity(id = 1L, title = "Habit")),
            habitRecords = listOf(HabitRecordEntity(habitId = 1L, dateKey = today.toString(), completed = true)),
            journals = listOf(
                DailyJournalEntity(id = 1L, dateKey = today.toString(), rating = 5),
                DailyJournalEntity(id = 2L, dateKey = today.minusDays(1).toString(), rating = 4),
                DailyJournalEntity(id = 3L, dateKey = today.minusDays(2).toString(), rating = 5)
            ),
            notes = listOf(NoteEntity(id = 1L, title = "Idea", content = "Details")),
            expenses = listOf(ExpenseEntity(id = 1L, title = "Coffee", amount = 35000.0)),
            images = listOf(CollectionImageEntity(id = 1L, localFilePath = "/tmp/1.jpg")),
            sanctuaryBlooms = blooms,
            timeCapsules = listOf(capsule),
            bonusXp = 120,
            today = today
        )

        assertEquals(5, profile.attributes.size)
        assertTrue(profile.attributes.all { it.score in 8..100 })
        assertTrue(profile.level >= 2)
        assertTrue(profile.unlockedCount >= 4)
        assertTrue(profile.achievements.first { it.id == "deep_hour" }.unlocked)
        assertTrue(profile.achievements.first { it.id == "journal_trio" }.unlocked)
        assertTrue(profile.achievements.first { it.id == "sanctuary_keeper" }.unlocked)
        assertTrue(profile.achievements.first { it.id == "time_traveler" }.unlocked)
    }

    @Test
    fun buildDailyQuestTrio_andMysteryChestRoll_workPredictablyAndVariably() {
        val todayMs = today.atTime(14, 0).atZone(zone).toInstant().toEpochMilli()
        val quests = ApexBehavioralEngine.buildDailyQuestTrio(
            tasks = listOf(TaskEntity(id = 1L, title = "Write code", status = TaskStatus.DONE.name, updatedAt = todayMs)),
            habits = listOf(HabitEntity(id = 1L, title = "Read")),
            habitRecords = listOf(HabitRecordEntity(habitId = 1L, dateKey = today.toString(), completed = true)),
            journals = emptyList(),
            focusMinutesToday = 15,
            today = today,
            zoneId = zone
        )
        assertEquals(3, quests.size)
        assertTrue(quests.all { it.completed })

        val rewards = (0L..30L).map { salt ->
            ApexBehavioralEngine.rollMysteryChestReward("2026-12-16", salt).type
        }.toSet()
        assertTrue(rewards.size >= 3)
        assertTrue(rewards.all { it in MysteryRewardType.entries })
    }

    @Test
    fun computeMorningReadiness_classifiesPeakSteadyAndRestoreZones() {
        val peak = ApexBehavioralEngine.computeMorningReadiness(
            tasks = emptyList(),
            habits = listOf(HabitEntity(id = 1L, title = "Walk")),
            habitRecords = (1L..4L).map { HabitRecordEntity(habitId = 1L, dateKey = today.minusDays(it).toString(), completed = true) },
            journals = listOf(DailyJournalEntity(id = 1L, dateKey = today.minusDays(1).toString(), rating = 5)),
            yesterdayScreenMinutes = 120,
            today = today,
            zoneId = zone
        )
        assertEquals(ReadinessZone.PEAK, peak.zone)
        assertEquals(50, peak.suggestedFocusMinutes)

        val yesterdayMs = today.minusDays(2).atTime(9, 0).atZone(zone).toInstant().toEpochMilli()
        val restore = ApexBehavioralEngine.computeMorningReadiness(
            tasks = (1L..5L).map { TaskEntity(id = it, title = "Overdue $it", dueDate = yesterdayMs) },
            habits = listOf(HabitEntity(id = 1L, title = "Walk")),
            habitRecords = emptyList(),
            journals = listOf(DailyJournalEntity(id = 1L, dateKey = today.minusDays(1).toString(), rating = 1)),
            yesterdayScreenMinutes = 420,
            today = today,
            zoneId = zone
        )
        assertEquals(ReadinessZone.RESTORE, restore.zone)
        assertEquals(10, restore.suggestedFocusMinutes)
    }

    @Test
    fun timeCapsuleAndSanctuaryHelpers_computeUnlockAndSpeciesAccurately() {
        val now = 1_700_000_000_000L
        val locked = TimeCapsuleEntry(
            id = "locked",
            title = "Wait",
            message = "Hold steady",
            createdAtMillis = now,
            unlockAtMillis = now + 5 * 86_400_000L
        )
        assertFalse(ApexBehavioralEngine.isTimeCapsuleUnlocked(locked, now))
        assertEquals(5L, ApexBehavioralEngine.daysUntilUnlock(locked, now))
        assertTrue(ApexBehavioralEngine.isTimeCapsuleUnlocked(locked, now + 5 * 86_400_000L))
        assertEquals(0L, ApexBehavioralEngine.daysUntilUnlock(locked, now + 5 * 86_400_000L))

        assertEquals(SanctuarySpecies.LOTUS_LAMP, ApexBehavioralEngine.pickSpeciesForDuration(10, 0))
        assertEquals(SanctuarySpecies.PINE_GROVE, ApexBehavioralEngine.pickSpeciesForDuration(25, 0))
        assertEquals(SanctuarySpecies.GOLDEN_OAK, ApexBehavioralEngine.pickSpeciesForDuration(50, 0))
    }

    @Test
    fun computeCharacterProfile_unlocksOverdriveAndAppliesBonusShields() {
        val todayMs = today.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        val habit = HabitEntity(id = 1L, title = "Meditate")
        // 3 days completed, missed yesterday -> bonusShields = 1 protects 3-day streak
        val records = listOf("2026-12-13", "2026-12-14", "2026-12-16").map {
            HabitRecordEntity(habitId = 1L, dateKey = it, completed = true)
        }
        val profile = ApexBehavioralEngine.computeCharacterProfile(
            tasks = listOf(TaskEntity(id = 1L, title = "Main task", status = TaskStatus.DONE.name, updatedAt = todayMs)),
            goals = emptyList(),
            habits = listOf(habit),
            habitRecords = records,
            journals = listOf(DailyJournalEntity(id = 1L, dateKey = today.toString(), rating = 5)),
            notes = emptyList(),
            expenses = emptyList(),
            images = emptyList(),
            sanctuaryBlooms = emptyList(),
            timeCapsules = emptyList(),
            bonusXp = 0,
            today = today,
            focusMinutesToday = 25,
            bonusShields = 1
        )
        assertTrue(profile.achievements.first { it.id == "overdrive_day" }.unlocked)
        assertTrue(profile.attributes.first { it.key == "DISCIPLINE" }.xp >= (3 * 18 + 3 * 30))
        assertTrue(profile.attributes.all { it.nextActionVi.isNotBlank() && it.nextActionEn.isNotBlank() })
        val scribeBadge = profile.achievements.first { it.id == "scribe_seven" }
        assertFalse(scribeBadge.unlocked)
        assertEquals(1, scribeBadge.currentValue)
        assertEquals(7, scribeBadge.targetValue)
    }

    @Test
    fun ulyssesPactEvaluation_tracksActiveWonAndFailedTransitions() {
        val pact = UlyssesPact(
            id = "p1",
            type = UlyssesPactType.EVENING_CLOSURE_3D,
            stakeXp = 50,
            rewardXp = 100,
            startDateKey = "2026-12-13",
            endDateKey = "2026-12-16"
        )
        val partialJournals = listOf(
            DailyJournalEntity(id = 1L, dateKey = "2026-12-13"),
            DailyJournalEntity(id = 2L, dateKey = "2026-12-14")
        )
        val (activeCount, activeStatus) = ApexBehavioralEngine.evaluateUlyssesPactProgress(
            pact = pact,
            habitRecords = emptyList(),
            journals = partialJournals,
            sanctuaryBlooms = emptyList(),
            today = today
        )
        assertEquals(2, activeCount)
        assertEquals(UlyssesPactStatus.ACTIVE, activeStatus)

        val (_, failedStatus) = ApexBehavioralEngine.evaluateUlyssesPactProgress(
            pact = pact,
            habitRecords = emptyList(),
            journals = partialJournals,
            sanctuaryBlooms = emptyList(),
            today = today.plusDays(1)
        )
        assertEquals(UlyssesPactStatus.FAILED, failedStatus)

        val (_, wonStatus) = ApexBehavioralEngine.evaluateUlyssesPactProgress(
            pact = pact,
            habitRecords = emptyList(),
            journals = partialJournals + DailyJournalEntity(id = 3L, dateKey = "2026-12-16"),
            sanctuaryBlooms = emptyList(),
            today = today
        )
        assertEquals(UlyssesPactStatus.WON, wonStatus)
    }

    @Test
    fun moodCompass_coversAllFourQuadrantsAndSixteenNuancedWords() {
        assertEquals(16, ApexBehavioralEngine.moodCompassWords.size)
        MoodQuadrant.entries.forEach { q ->
            assertEquals(4, ApexBehavioralEngine.moodCompassWords.count { it.quadrant == q })
        }
        val anxious = ApexBehavioralEngine.findEmotionWord("anxious")
        assertNotNull(anxious)
        assertEquals(10, anxious?.suggestedFocusMinutes)
    }

    @Test
    fun lifeHeatmapAndPhoenixRecovery_compute84DaysAndGentleRestart() {
        val records = listOf("2026-12-10", "2026-12-11", "2026-12-12").map {
            HabitRecordEntity(habitId = 1L, dateKey = it, completed = true)
        }
        val heatmap = ApexBehavioralEngine.buildLifeHeatmap(
            tasks = emptyList(),
            habitRecords = records,
            journals = listOf(DailyJournalEntity(id = 1L, dateKey = "2026-12-12")),
            sanctuaryBlooms = emptyList(),
            today = today,
            totalDays = 84,
            zoneId = zone
        )
        assertEquals(84, heatmap.days.size)
        assertEquals(3, heatmap.activeDaysCount)
        assertEquals(3, heatmap.bestChain)

        // Inactive on Dec 13, 14, 15 (>=2 days) -> Phoenix recovery triggers on Dec 16
        val recovery = ApexBehavioralEngine.detectPhoenixRecovery(
            tasks = emptyList(),
            habitRecords = records,
            journals = emptyList(),
            sanctuaryBlooms = emptyList(),
            recoveredDates = emptySet(),
            today = today,
            zoneId = zone
        )
        assertNotNull(recovery)
        assertEquals(3, recovery?.inactiveDays)

        // Dismissed today -> null
        assertNull(
            ApexBehavioralEngine.detectPhoenixRecovery(
                tasks = emptyList(),
                habitRecords = records,
                journals = emptyList(),
                sanctuaryBlooms = emptyList(),
                recoveredDates = setOf(today.toString()),
                today = today,
                zoneId = zone
            )
        )
    }

    @Test
    fun lifeHeatmap_filtersRecordsOlderThanWindowCutoff() {
        val oldMillis = today.minusDays(120).atStartOfDay(zone).toInstant().toEpochMilli()
        val recentMillis = today.minusDays(2).atStartOfDay(zone).toInstant().toEpochMilli()
        val tasks = listOf(
            TaskEntity(id = 1L, title = "Old task", status = TaskStatus.DONE.name, updatedAt = oldMillis),
            TaskEntity(id = 2L, title = "Recent task", status = TaskStatus.DONE.name, updatedAt = recentMillis)
        )
        val records = listOf(
            HabitRecordEntity(habitId = 1L, dateKey = today.minusDays(95).toString(), completed = true),
            HabitRecordEntity(habitId = 1L, dateKey = today.minusDays(2).toString(), completed = true)
        )

        val heatmap = ApexBehavioralEngine.buildLifeHeatmap(
            tasks = tasks,
            habitRecords = records,
            journals = emptyList(),
            sanctuaryBlooms = emptyList(),
            today = today,
            totalDays = 84,
            zoneId = zone
        )

        assertEquals(84, heatmap.days.size)
        assertEquals(1, heatmap.activeDaysCount)
        assertEquals(1, heatmap.bestChain)
    }

    @Test
    fun detectPhoenixRecovery_picksLatestPastDateAndIgnoresFutureNoise() {
        val unsortedRecords = listOf(
            HabitRecordEntity(habitId = 1L, dateKey = today.minusDays(8).toString(), completed = true),
            HabitRecordEntity(habitId = 1L, dateKey = today.plusDays(3).toString(), completed = true),
            HabitRecordEntity(habitId = 1L, dateKey = today.minusDays(4).toString(), completed = true)
        )

        val recovery = ApexBehavioralEngine.detectPhoenixRecovery(
            tasks = emptyList(),
            habitRecords = unsortedRecords,
            journals = emptyList(),
            sanctuaryBlooms = emptyList(),
            recoveredDates = emptySet(),
            today = today,
            zoneId = zone
        )

        assertNotNull(recovery)
        assertEquals(3, recovery?.inactiveDays)
    }

    @Test
    fun computeCharacterProfile_precomputedMomentumMatchesComputedResult() {
        val todayKey = today.toString()
        val todayMs = today.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
        val tasks = listOf(
            TaskEntity(id = 1L, title = "Done 1", status = TaskStatus.DONE.name, updatedAt = todayMs),
            TaskEntity(id = 2L, title = "Pending", status = TaskStatus.TODO.name)
        )
        val habits = listOf(
            HabitEntity(id = 10L, title = "Read"),
            HabitEntity(id = 11L, title = "Walk")
        )
        val records = listOf(
            HabitRecordEntity(habitId = 10L, dateKey = todayKey, completed = true),
            HabitRecordEntity(habitId = 10L, dateKey = today.minusDays(1).toString(), completed = true),
            HabitRecordEntity(habitId = 11L, dateKey = todayKey, completed = false)
        )
        val precomputed = EngagementEngine.computeDailyMomentum(
            tasks = tasks,
            habits = habits,
            habitRecords = records,
            journals = emptyList(),
            focusMinutesToday = 15,
            today = today
        )

        val direct = ApexBehavioralEngine.computeCharacterProfile(
            tasks = tasks,
            goals = emptyList(),
            habits = habits,
            habitRecords = records,
            journals = emptyList(),
            notes = emptyList(),
            expenses = emptyList(),
            images = emptyList(),
            sanctuaryBlooms = emptyList(),
            timeCapsules = emptyList(),
            today = today,
            focusMinutesToday = 15
        )
        val cached = ApexBehavioralEngine.computeCharacterProfile(
            tasks = tasks,
            goals = emptyList(),
            habits = habits,
            habitRecords = records,
            journals = emptyList(),
            notes = emptyList(),
            expenses = emptyList(),
            images = emptyList(),
            sanctuaryBlooms = emptyList(),
            timeCapsules = emptyList(),
            today = today,
            focusMinutesToday = 15,
            precomputedTodayMomentum = precomputed
        )

        assertEquals(direct, cached)
    }
}

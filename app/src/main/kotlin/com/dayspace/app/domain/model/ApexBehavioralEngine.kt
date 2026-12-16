package com.dayspace.app.domain.model

import com.dayspace.app.data.database.CollectionImageEntity
import com.dayspace.app.data.database.DailyJournalEntity
import com.dayspace.app.data.database.ExpenseEntity
import com.dayspace.app.data.database.GoalEntity
import com.dayspace.app.data.database.HabitEntity
import com.dayspace.app.data.database.HabitRecordEntity
import com.dayspace.app.data.database.NoteEntity
import com.dayspace.app.data.database.TaskEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.floor
import kotlin.math.sqrt

data class RpgAttribute(
    val key: String,
    val labelVi: String,
    val labelEn: String,
    val score: Int,
    val xp: Int,
    val nextActionVi: String = "",
    val nextActionEn: String = ""
)

data class SecretAchievement(
    val id: String,
    val titleVi: String,
    val titleEn: String,
    val descVi: String,
    val descEn: String,
    val unlocked: Boolean,
    val isRare: Boolean = false,
    val currentValue: Int = if (unlocked) 1 else 0,
    val targetValue: Int = 1
)

data class CharacterProfileSnapshot(
    val level: Int,
    val currentLevelXp: Int,
    val nextLevelXp: Int,
    val totalXp: Int,
    val rankTitleVi: String,
    val rankTitleEn: String,
    val attributes: List<RpgAttribute>,
    val achievements: List<SecretAchievement>,
    val unlockedCount: Int
)

data class DailyQuestItem(
    val id: String,
    val titleVi: String,
    val titleEn: String,
    val current: Int,
    val target: Int,
    val completed: Boolean,
    val xpReward: Int
)

enum class MysteryRewardType {
    BONUS_SHIELD,
    DOUBLE_XP,
    RARE_WISDOM,
    SANCTUARY_SEED
}

data class MysteryChestReward(
    val dateKey: String,
    val type: MysteryRewardType,
    val titleVi: String,
    val titleEn: String,
    val detailVi: String,
    val detailEn: String,
    val xpBonus: Int
)

enum class ReadinessZone {
    PEAK,
    STEADY,
    RESTORE
}

data class MorningReadinessSnapshot(
    val score: Int,
    val zone: ReadinessZone,
    val titleVi: String,
    val titleEn: String,
    val adviceVi: String,
    val adviceEn: String,
    val suggestedFocusMinutes: Int,
    val factorsVi: List<String>,
    val factorsEn: List<String>
)

data class TimeCapsuleEntry(
    val id: String,
    val title: String,
    val message: String,
    val createdAtMillis: Long,
    val unlockAtMillis: Long,
    val openedAtMillis: Long? = null,
    val reflectionReply: String = ""
)

enum class SanctuarySpecies(
    val labelVi: String,
    val labelEn: String
) {
    LOTUS_LAMP("Đèn Sen Tĩnh", "Lotus Lantern"),
    PINE_GROVE("Tùng Bách Sâu", "Deep Pine"),
    AURORA_CRYSTAL("Tinh Thể Cực Quang", "Aurora Crystal"),
    SAKURA_LANTERN("Hoa Đăng Mùa Xuân", "Blossom Lamp"),
    GOLDEN_OAK("Sồi Hoàng Kim", "Golden Oak")
}

data class SanctuaryBloom(
    val id: String,
    val dateKey: String,
    val title: String,
    val minutes: Int,
    val species: SanctuarySpecies,
    val completed: Boolean,
    val createdAtMillis: Long
)

enum class UlyssesPactType(
    val titleVi: String,
    val titleEn: String,
    val descVi: String,
    val descEn: String,
    val targetCount: Int,
    val durationDays: Int
) {
    STREAK_3D(
        titleVi = "Khế Ước Chuỗi 3 Ngày",
        titleEn = "3-Day Streak Pact",
        descVi = "Check-in thói quen trong 3 ngày liên tiếp kể từ hôm nay.",
        descEn = "Log habit check-ins across 3 separate days from today.",
        targetCount = 3,
        durationDays = 4
    ),
    FLOW_3_SESSIONS(
        titleVi = "Khế Ước 3 Phiên Flow",
        titleEn = "3 Deep Flow Sessions",
        descVi = "Hoàn thành 3 phiên Flow trọn vẹn trong vòng 4 ngày.",
        descEn = "Complete 3 Flow focus blooms within 4 days.",
        targetCount = 3,
        durationDays = 4
    ),
    EVENING_CLOSURE_3D(
        titleVi = "Khế Ước 3 Đêm Khép Ngày",
        titleEn = "3 Evening Closures",
        descVi = "Viết Nhật ký hoặc Khép ngày 3 buổi tối trong 4 ngày.",
        descEn = "Complete 3 evening journal reflections within 4 days.",
        targetCount = 3,
        durationDays = 4
    )
}

enum class UlyssesPactStatus {
    ACTIVE,
    WON,
    FAILED
}

data class UlyssesPact(
    val id: String,
    val type: UlyssesPactType,
    val stakeXp: Int,
    val rewardXp: Int,
    val startDateKey: String,
    val endDateKey: String,
    val status: UlyssesPactStatus = UlyssesPactStatus.ACTIVE
)

enum class MoodQuadrant(
    val labelVi: String,
    val labelEn: String
) {
    HIGH_PLEASANT("Năng lượng cao · Dễ chịu", "High Energy · Pleasant"),
    LOW_PLEASANT("Êm dịu · Dễ chịu", "Calm · Pleasant"),
    HIGH_UNPLEASANT("Căng thẳng · Dồn nén", "High Energy · Tense"),
    LOW_UNPLEASANT("Trùng xuống · Mệt mỏi", "Low Energy · Drained")
}

data class EmotionWord(
    val id: String,
    val labelVi: String,
    val labelEn: String,
    val quadrant: MoodQuadrant,
    val regulationTipVi: String,
    val regulationTipEn: String,
    val suggestedFocusMinutes: Int
)

data class MoodCheckInEntry(
    val id: String,
    val dateKey: String,
    val emotionId: String,
    val quadrant: MoodQuadrant,
    val timestampMillis: Long
)

data class LifeHeatmapDay(
    val dateKey: String,
    val intensity: Int,
    val activityScore: Int
)

data class LifeHeatmapSummary(
    val days: List<LifeHeatmapDay>,
    val activeDaysCount: Int,
    val currentChain: Int,
    val bestChain: Int
)

data class PhoenixRecoveryState(
    val inactiveDays: Int,
    val titleVi: String,
    val titleEn: String,
    val messageVi: String,
    val messageEn: String,
    val bonusXp: Int
)

object ApexBehavioralEngine {

    /**
     * Computes a deterministic RPG Character Sheet (5 radar axes, level 1..99, and 12 achievements)
     * strictly from real local data plus earned Mystery Chest bonus XP.
     */
    fun computeCharacterProfile(
        tasks: List<TaskEntity>,
        goals: List<GoalEntity>,
        habits: List<HabitEntity>,
        habitRecords: List<HabitRecordEntity>,
        journals: List<DailyJournalEntity>,
        notes: List<NoteEntity>,
        expenses: List<ExpenseEntity>,
        images: List<CollectionImageEntity>,
        sanctuaryBlooms: List<SanctuaryBloom>,
        timeCapsules: List<TimeCapsuleEntry>,
        bonusXp: Int = 0,
        today: LocalDate = LocalDate.now(),
        focusMinutesToday: Int = 0,
        bonusShields: Int = 0,
        precomputedTodayMomentum: DailyMomentumSnapshot? = null
    ): CharacterProfileSnapshot {
        val completedTasks = tasks.count { it.status == TaskStatus.DONE.name }
        val completedGoals = goals.count { it.status == TaskStatus.DONE.name }
        var habitCheckIns = 0
        val completedDatesByHabit = HashMap<Long, MutableSet<String>>()
        habitRecords.forEach { rec ->
            if (rec.completed) {
                habitCheckIns++
                completedDatesByHabit.getOrPut(rec.habitId) { HashSet() }.add(rec.dateKey)
            }
        }
        val maxHabitStreak = habits.maxOfOrNull { habit ->
            val dates = completedDatesByHabit[habit.id].orEmpty()
            EngagementEngine.computeHabitStreakWithFreeze(habit, dates, today, bonusShields).effectiveStreak
        } ?: 0
        val totalFocusMinutes = tasks.sumOf { it.focusMinutes } +
            sanctuaryBlooms.filter { it.completed }.sumOf { it.minutes }
        val activeNotes = notes.count { !it.isTrashed }
        val recordedExpenses = expenses.count { !it.note.startsWith("[PLANNED]") }
        val completedBlooms = sanctuaryBlooms.count { it.completed }

        val disciplineXp = (habitCheckIns * 18) + (maxHabitStreak * 30)
        val focusXp = (completedTasks * 25) + (completedGoals * 60) + (totalFocusMinutes * 2)
        val wisdomXp = (journals.size * 35) + (activeNotes * 16) + (timeCapsules.size * 40)
        val wealthXp = (recordedExpenses * 15) + (expenses.count { it.isIncome } * 20)
        val serenityXp = (journals.count { it.rating >= 4 } * 30) +
            (images.size * 10) +
            (completedBlooms * 30) +
            (bonusXp / 2)

        fun toAxisScore(xp: Int, scaleFactor: Float): Int =
            ((sqrt(xp.toDouble().coerceAtLeast(0.0)) * scaleFactor)).toInt().coerceIn(8, 100)

        val attributes = listOf(
            RpgAttribute(
                key = "DISCIPLINE",
                labelVi = "Kỷ luật",
                labelEn = "Discipline",
                score = toAxisScore(disciplineXp, 4.2f),
                xp = disciplineXp,
                nextActionVi = "Tích 1 thói quen hôm nay (+18 XP)",
                nextActionEn = "Check in 1 habit today (+18 XP)"
            ),
            RpgAttribute(
                key = "FOCUS",
                labelVi = "Tập trung",
                labelEn = "Focus",
                score = toAxisScore(focusXp, 3.6f),
                xp = focusXp,
                nextActionVi = "Chạy 1 phiên Flow 25p hoặc chốt 1 việc (+50 XP)",
                nextActionEn = "Complete a 25m Flow session or task (+50 XP)"
            ),
            RpgAttribute(
                key = "WISDOM",
                labelVi = "Tri thức",
                labelEn = "Wisdom",
                score = toAxisScore(wisdomXp, 4.0f),
                xp = wisdomXp,
                nextActionVi = "Viết Nhật ký tối hoặc lưu 1 ghi chú (+35 XP)",
                nextActionEn = "Write a journal or save a note (+35 XP)"
            ),
            RpgAttribute(
                key = "WEALTH",
                labelVi = "Tài chính",
                labelEn = "Finance",
                score = toAxisScore(wealthXp, 4.5f),
                xp = wealthXp,
                nextActionVi = "Ghi nhận 1 khoản thu/chi hôm nay (+15 XP)",
                nextActionEn = "Log 1 income or expense today (+15 XP)"
            ),
            RpgAttribute(
                key = "SERENITY",
                labelVi = "Bình an",
                labelEn = "Serenity",
                score = toAxisScore(serenityXp, 4.3f),
                xp = serenityXp,
                nextActionVi = "Khép ngày thanh thản hoặc trồng 1 mầm sáng (+30 XP)",
                nextActionEn = "Close day calmly or plant a bloom (+30 XP)"
            )
        )

        val totalXp = (disciplineXp + focusXp + wisdomXp + wealthXp + serenityXp + bonusXp).coerceAtLeast(0)
        val level = (1 + floor(sqrt(totalXp / 55.0)).toInt()).coerceIn(1, 99)
        val floorXp = ((level - 1) * (level - 1) * 55)
        val ceilXp = (level * level * 55)
        val levelSpan = (ceilXp - floorXp).coerceAtLeast(55)
        val currentLevelXp = (totalXp - floorXp).coerceIn(0, levelSpan)

        val (rankVi, rankEn) = when {
            level >= 30 -> "Bậc Thầy Tỉnh Thức" to "Grand Architect"
            level >= 20 -> "Học Giả Kỷ Luật" to "Sovereign Strategist"
            level >= 12 -> "Kiến Trúc Sư Nhịp Sống" to "Flow Architect"
            level >= 6 -> "Người Giữ Ngọn Lửa" to "Flame Keeper"
            level >= 3 -> "Hành Giả Bền Bỉ" to "Steady Apprentice"
            else -> "Người Khởi Hành" to "Trailblazer"
        }

        val sortedJournalDates = journals.mapNotNull { runCatching { LocalDate.parse(it.dateKey) }.getOrNull() }
            .distinct()
            .sortedDescending()
        var consecutiveJournalNights = 0
        if (sortedJournalDates.isNotEmpty()) {
            consecutiveJournalNights = 1
            for (i in 0 until sortedJournalDates.lastIndex) {
                if (ChronoUnit.DAYS.between(sortedJournalDates[i + 1], sortedJournalDates[i]) == 1L) {
                    consecutiveJournalNights++
                } else {
                    break
                }
            }
        }

        val todayMomentum = precomputedTodayMomentum ?: EngagementEngine.computeDailyMomentum(
            tasks = tasks,
            habits = habits,
            habitRecords = habitRecords,
            journals = journals,
            focusMinutesToday = focusMinutesToday,
            today = today
        )

        val achievements = listOf(
            SecretAchievement(
                id = "first_spark",
                titleVi = "Tia Lửa Đầu Tiên",
                titleEn = "First Spark",
                descVi = "Hoàn thành ít nhất 1 công việc hoặc thói quen đầu tiên.",
                descEn = "Complete your first task or habit check-in.",
                unlocked = completedTasks >= 1 || habitCheckIns >= 1,
                currentValue = (completedTasks + habitCheckIns).coerceAtMost(1),
                targetValue = 1
            ),
            SecretAchievement(
                id = "habit_week",
                titleVi = "Nhịp Điệu 7 Ngày",
                titleEn = "7-Day Rhythm",
                descVi = "Đạt chuỗi hiệu quả 7 ngày liên tiếp ở bất kỳ thói quen nào.",
                descEn = "Reach a 7-day effective streak on any habit.",
                unlocked = maxHabitStreak >= 7,
                currentValue = maxHabitStreak.coerceAtMost(7),
                targetValue = 7
            ),
            SecretAchievement(
                id = "habit_master",
                titleVi = "Bất Bại 21 Ngày",
                titleEn = "21-Day Mastery",
                descVi = "Duy trì chuỗi thói quen bền bỉ chạm mốc 21 ngày.",
                descEn = "Sustain a 21-day habit streak.",
                unlocked = maxHabitStreak >= 21,
                isRare = true,
                currentValue = maxHabitStreak.coerceAtMost(21),
                targetValue = 21
            ),
            SecretAchievement(
                id = "deep_hour",
                titleVi = "Giờ Vàng Tĩnh Lặng",
                titleEn = "Golden Focus Hour",
                descVi = "Tích lũy từ 60 phút Deep Work trở lên.",
                descEn = "Accumulate at least 60 Deep Work minutes.",
                unlocked = totalFocusMinutes >= 60,
                currentValue = totalFocusMinutes.coerceAtMost(60),
                targetValue = 60
            ),
            SecretAchievement(
                id = "deep_architect",
                titleVi = "Kiến Trúc Sư Sâu",
                titleEn = "Deep Architect",
                descVi = "Tích lũy 300 phút Deep Work thực chiến.",
                descEn = "Accumulate 300 Deep Work minutes.",
                unlocked = totalFocusMinutes >= 300,
                isRare = true,
                currentValue = totalFocusMinutes.coerceAtMost(300),
                targetValue = 300
            ),
            SecretAchievement(
                id = "journal_trio",
                titleVi = "3 Đêm Khép Nhẹ",
                titleEn = "Three Calm Nights",
                descVi = "Viết Nhật ký / Khép ngày 3 ngày liên tiếp.",
                descEn = "Journal or close the day 3 nights in a row.",
                unlocked = consecutiveJournalNights >= 3,
                currentValue = consecutiveJournalNights.coerceAtMost(3),
                targetValue = 3
            ),
            SecretAchievement(
                id = "scribe_seven",
                titleVi = "Thư Ký Tâm Hồn",
                titleEn = "Mindful Scribe",
                descVi = "Lưu giữ 7 trang Nhật ký cá nhân.",
                descEn = "Preserve 7 personal journal entries.",
                unlocked = journals.size >= 7,
                currentValue = journals.size.coerceAtMost(7),
                targetValue = 7
            ),
            SecretAchievement(
                id = "gallery_curator",
                titleVi = "Nhà Sưu Tầm Ký Ức",
                titleEn = "Memory Curator",
                descVi = "Lưu từ 10 khung hình trở lên trong Bộ sưu tập.",
                descEn = "Curate 10 or more photos in Gallery.",
                unlocked = images.size >= 10,
                currentValue = images.size.coerceAtMost(10),
                targetValue = 10
            ),
            SecretAchievement(
                id = "ledger_keeper",
                titleVi = "Người Giữ Cán Cân",
                titleEn = "Ledger Keeper",
                descVi = "Ghi nhận 10 giao dịch thu chi rõ ràng.",
                descEn = "Log 10 real income or expense entries.",
                unlocked = recordedExpenses >= 10,
                currentValue = recordedExpenses.coerceAtMost(10),
                targetValue = 10
            ),
            SecretAchievement(
                id = "sanctuary_keeper",
                titleVi = "Người Trồng Ánh Sáng",
                titleEn = "Sanctuary Keeper",
                descVi = "Trồng 5 mầm ánh sáng trong Vườn Tập Trung.",
                descEn = "Grow 5 blooms in your Focus Sanctuary.",
                unlocked = completedBlooms >= 5,
                isRare = true,
                currentValue = completedBlooms.coerceAtMost(5),
                targetValue = 5
            ),
            SecretAchievement(
                id = "time_traveler",
                titleVi = "Thư Gửi Tương Lai",
                titleEn = "Future Messenger",
                descVi = "Niêm phong chiếc Hộp Thời Gian đầu tiên cho chính mình.",
                descEn = "Seal your first Future Self Time Capsule.",
                unlocked = timeCapsules.isNotEmpty(),
                currentValue = timeCapsules.size.coerceAtMost(1),
                targetValue = 1
            ),
            SecretAchievement(
                id = "overdrive_day",
                titleVi = "Vượt Ngưỡng Bản Thân",
                titleEn = "Overdrive Flow",
                descVi = "Đạt trạng thái Vượt ngưỡng 100% trong ngày.",
                descEn = "Achieve Overdrive momentum in a single day.",
                unlocked = todayMomentum.isOverdrive,
                isRare = true,
                currentValue = todayMomentum.rawScore.coerceAtMost(101),
                targetValue = 101
            )
        )

        return CharacterProfileSnapshot(
            level = level,
            currentLevelXp = currentLevelXp,
            nextLevelXp = levelSpan,
            totalXp = totalXp,
            rankTitleVi = rankVi,
            rankTitleEn = rankEn,
            attributes = attributes,
            achievements = achievements,
            unlockedCount = achievements.count { it.unlocked }
        )
    }

    /**
     * Generates 3 contextual daily micro-quests with crisp binary/count targets.
     */
    fun buildDailyQuestTrio(
        tasks: List<TaskEntity>,
        habits: List<HabitEntity>,
        habitRecords: List<HabitRecordEntity>,
        journals: List<DailyJournalEntity>,
        focusMinutesToday: Int,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<DailyQuestItem> {
        val todayKey = today.toString()
        val dayStart = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val dayEnd = today.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L

        val doneTodayTasks = tasks.count { it.status == TaskStatus.DONE.name && it.updatedAt in dayStart..dayEnd }
        val openTasksCount = tasks.count { it.status != TaskStatus.DONE.name && it.status != TaskStatus.FAILED.name }
        val scheduledHabits = habits.filter { today.dayOfWeek.value in it.scheduledDaysSet() }
        val doneHabitsToday = habitRecords.count { it.dateKey == todayKey && it.completed }
        val hasJournalToday = journals.any { it.dateKey == todayKey }
        val taskFocusToday = tasks.filter { it.updatedAt in dayStart..dayEnd }.sumOf { it.focusMinutes }
        val effectiveFocus = maxOf(focusMinutesToday, taskFocusToday)

        val q1 = if (openTasksCount > 0 || doneTodayTasks > 0) {
            DailyQuestItem(
                id = "quest_task",
                titleVi = "Chốt gọn 1 công việc hôm nay",
                titleEn = "Finish 1 task today",
                current = doneTodayTasks.coerceAtMost(1),
                target = 1,
                completed = doneTodayTasks >= 1,
                xpReward = 40
            )
        } else {
            DailyQuestItem(
                id = "quest_plan_task",
                titleVi = "Đặt hoặc hoàn thành 1 việc rõ ràng",
                titleEn = "Plan or finish 1 clear task",
                current = if (tasks.isNotEmpty()) 1 else 0,
                target = 1,
                completed = tasks.isNotEmpty(),
                xpReward = 35
            )
        }

        val habitTarget = if (scheduledHabits.isNotEmpty()) 1 else 0
        val q2 = if (habitTarget > 0) {
            DailyQuestItem(
                id = "quest_habit",
                titleVi = "Giữ nhịp ít nhất 1 thói quen",
                titleEn = "Check in 1 scheduled habit",
                current = doneHabitsToday.coerceAtMost(1),
                target = 1,
                completed = doneHabitsToday >= 1,
                xpReward = 35
            )
        } else {
            DailyQuestItem(
                id = "quest_journal",
                titleVi = "Viết 1 dòng Khép ngày / Nhật ký",
                titleEn = "Write a brief journal reflection",
                current = if (hasJournalToday) 1 else 0,
                target = 1,
                completed = hasJournalToday,
                xpReward = 35
            )
        }

        val q3 = DailyQuestItem(
            id = "quest_focus",
            titleVi = "Hoàn thành 10 phút Deep Work / Flow",
            titleEn = "Complete 10m of Deep Work / Flow",
            current = effectiveFocus.coerceAtMost(10),
            target = 10,
            completed = effectiveFocus >= 10,
            xpReward = 45
        )

        return listOf(q1, q2, q3)
    }

    /**
     * Skinner variable-ratio reward roll for opening a completed Daily Mystery Chest.
     */
    fun rollMysteryChestReward(
        dateKey: String,
        salt: Long = System.currentTimeMillis()
    ): MysteryChestReward {
        val mixed = ((dateKey.hashCode().toLong() * 31L) + (salt * 6364136223846793005L + 1442695040888963407L))
        val spread = mixed xor (mixed ushr 31)
        val roll = ((spread and Long.MAX_VALUE) % 100L).toInt()
        return when {
            roll < 28 -> MysteryChestReward(
                dateKey = dateKey,
                type = MysteryRewardType.BONUS_SHIELD,
                titleVi = "Khiên Bảo Vệ Chuỗi +1",
                titleEn = "Streak Shield +1",
                detailVi = "Rương trao 1 Khiên dự phòng giúp bảo vệ kỷ luật những ngày bận rộn (+30 XP).",
                detailEn = "Your chest grants 1 reserve Streak Shield for busy days (+30 XP).",
                xpBonus = 30
            )
            roll < 56 -> MysteryChestReward(
                dateKey = dateKey,
                type = MysteryRewardType.DOUBLE_XP,
                titleVi = "Kho Báu Kinh Nghiệm (+90 XP)",
                titleEn = "Double XP Cache (+90 XP)",
                detailVi = "Bùng nổ cảm hứng! Nhân đôi lượng XP thưởng hôm nay cho bảng Nhân vật.",
                detailEn = "Momentum surge! Double bonus XP added directly to your Character Sheet.",
                xpBonus = 90
            )
            roll < 82 -> MysteryChestReward(
                dateKey = dateKey,
                type = MysteryRewardType.SANCTUARY_SEED,
                titleVi = "Hạt Giống Ánh Sáng Hiếm",
                titleEn = "Rare Sanctuary Seed",
                detailVi = "Tặng thêm 1 mầm Tinh Thể Cực Quang vào Vườn Tập Trung & +50 XP.",
                detailEn = "Plants a rare Aurora Crystal in your Focus Sanctuary (+50 XP).",
                xpBonus = 50
            )
            else -> MysteryChestReward(
                dateKey = dateKey,
                type = MysteryRewardType.RARE_WISDOM,
                titleVi = "Mật Thư Hiếm Từ Quản Gia Go",
                titleEn = "Rare Butler Dispatch",
                detailVi = "“Kỷ luật không phải xiềng xích — mà là đôi cánh giữ cậu chủ bay đúng hướng khi gió đổi chiều.” (+65 XP)",
                detailEn = "“Discipline is not a cage — it is the compass that keeps you steady when the wind shifts.” (+65 XP)",
                xpBonus = 65
            )
        }
    }

    /**
     * Morning Readiness Oracle inspired by Oura/WHOOP readiness + Finch low-guilt adaptation.
     */
    fun computeMorningReadiness(
        tasks: List<TaskEntity>,
        habits: List<HabitEntity>,
        habitRecords: List<HabitRecordEntity>,
        journals: List<DailyJournalEntity>,
        yesterdayScreenMinutes: Int? = null,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        subjectiveEnergyDelta: Int = 0
    ): MorningReadinessSnapshot {
        var score = 70 + subjectiveEnergyDelta
        val factorsVi = mutableListOf<String>()
        val factorsEn = mutableListOf<String>()
        if (subjectiveEnergyDelta > 0) {
            factorsVi += "Cảm nhận sáng nay: Tràn đầy"
            factorsEn += "Morning check-in: Energized"
        } else if (subjectiveEnergyDelta < 0) {
            factorsVi += "Cảm nhận sáng nay: Cần nhịp nhẹ"
            factorsEn += "Morning check-in: Low battery"
        }

        val yesterdayKey = today.minusDays(1).toString()
        val yesterdayJournal = journals.firstOrNull { it.dateKey == yesterdayKey }
        if (yesterdayJournal != null) {
            when {
                yesterdayJournal.rating >= 4 -> {
                    score += 12
                    factorsVi += "Tối qua khép ngày tích cực (${yesterdayJournal.rating}/5★)"
                    factorsEn += "Strong evening reflection (${yesterdayJournal.rating}/5★)"
                }
                yesterdayJournal.rating in 1..2 -> {
                    score -= 10
                    factorsVi += "Tối qua hơi mệt (${yesterdayJournal.rating}/5★)"
                    factorsEn += "Yesterday felt tiring (${yesterdayJournal.rating}/5★)"
                }
                else -> {
                    score += 5
                    factorsVi += "Đã khép ngày tối qua gọn gàng"
                    factorsEn += "Clean evening wrap-up yesterday"
                }
            }
        }

        val last7Keys = (1..7).map { today.minusDays(it.toLong()).toString() }.toSet()
        val recentCheckIns = habitRecords.count { it.completed && it.dateKey in last7Keys }
        if (habits.isNotEmpty()) {
            if (recentCheckIns >= habits.size * 3) {
                score += 10
                factorsVi += "Nhịp thói quen 7 ngày rất ổn định"
                factorsEn += "Steady 7-day habit rhythm"
            } else if (recentCheckIns == 0) {
                score -= 6
                factorsVi += "Chuỗi thói quen đang cần làm ấm lại"
                factorsEn += "Habits need a gentle warm-up"
            }
        }

        val dayStart = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val overdueCount = tasks.count {
            it.status != TaskStatus.DONE.name &&
                it.status != TaskStatus.FAILED.name &&
                (it.dueDate ?: Long.MAX_VALUE) < dayStart
        }
        when {
            overdueCount >= 4 -> {
                score -= 18
                factorsVi += "$overdueCount việc tồn đọng cần chia nhỏ nhẹ"
                factorsEn += "$overdueCount overdue tasks — keep pace light"
            }
            overdueCount in 1..3 -> {
                score -= 6
                factorsVi += "Còn $overdueCount việc quá hạn nên ưu tiên trước"
                factorsEn += "$overdueCount overdue tasks to clear first"
            }
            else -> {
                score += 6
                factorsVi += "Không bị tồn đọng việc quá hạn"
                factorsEn += "Zero overdue backlog"
            }
        }

        if (yesterdayScreenMinutes != null && yesterdayScreenMinutes > 0) {
            if (yesterdayScreenMinutes >= 360) {
                score -= 12
                factorsVi += "Thời lượng máy hôm qua cao (${yesterdayScreenMinutes / 60}g${yesterdayScreenMinutes % 60}p)"
                factorsEn += "High screen time yesterday (${yesterdayScreenMinutes / 60}h ${yesterdayScreenMinutes % 60}m)"
            } else if (yesterdayScreenMinutes <= 180) {
                score += 6
                factorsVi += "Dùng điện thoại điều độ hôm qua"
                factorsEn += "Balanced screen time yesterday"
            }
        }

        val finalScore = score.coerceIn(25, 99)
        val zone = when {
            finalScore >= 78 -> ReadinessZone.PEAK
            finalScore >= 55 -> ReadinessZone.STEADY
            else -> ReadinessZone.RESTORE
        }
        val (titleVi, titleEn, adviceVi, adviceEn, suggestedMins) = when (zone) {
            ReadinessZone.PEAK -> Quintuple(
                "Đỉnh Phong",
                "Peak Readiness",
                "Năng lượng đang ở mức đẹp nhất — hãy thử 1 phiên 50p cho việc khó nhất.",
                "Energy is primed — tackle your boldest task with a 50m Deep Flow block.",
                50
            )
            ReadinessZone.STEADY -> Quintuple(
                "Vững Nhịp",
                "Steady Cruise",
                "Nhịp độ cân bằng — giữ phong độ với 1 khối tập trung 25p vừa sức.",
                "Balanced baseline — stay consistent with one calm 25m focus session.",
                25
            )
            ReadinessZone.RESTORE -> Quintuple(
                "Phục Hồi Nhẹ",
                "Gentle Restore",
                "Đừng ép bản thân hôm nay — chỉ cần 10p mở đầu nhẹ nhàng và đi ngủ sớm.",
                "Be kind to your energy today — just 10m gentle focus is a real win.",
                10
            )
        }

        return MorningReadinessSnapshot(
            score = finalScore,
            zone = zone,
            titleVi = titleVi,
            titleEn = titleEn,
            adviceVi = adviceVi,
            adviceEn = adviceEn,
            suggestedFocusMinutes = suggestedMins,
            factorsVi = factorsVi.take(3),
            factorsEn = factorsEn.take(3)
        )
    }

    fun isTimeCapsuleUnlocked(
        entry: TimeCapsuleEntry,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean = nowMillis >= entry.unlockAtMillis

    fun daysUntilUnlock(
        entry: TimeCapsuleEntry,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val diff = entry.unlockAtMillis - nowMillis
        if (diff <= 0L) return 0L
        return ((diff + 86_399_999L) / 86_400_000L).coerceAtLeast(1L)
    }

    fun pickSpeciesForDuration(minutes: Int, seed: Int = 0): SanctuarySpecies {
        return when {
            minutes >= 45 -> if (seed % 2 == 0) SanctuarySpecies.GOLDEN_OAK else SanctuarySpecies.AURORA_CRYSTAL
            minutes >= 20 -> if (seed % 2 == 0) SanctuarySpecies.PINE_GROVE else SanctuarySpecies.SAKURA_LANTERN
            else -> SanctuarySpecies.LOTUS_LAMP
        }
    }

    val moodCompassWords: List<EmotionWord> = listOf(
        // HIGH_PLEASANT
        EmotionWord(
            id = "energized",
            labelVi = "Hào hứng",
            labelEn = "Energized",
            quadrant = MoodQuadrant.HIGH_PLEASANT,
            regulationTipVi = "Tận dụng luồng năng lượng này vào việc khó nhất ngay bây giờ.",
            regulationTipEn = "Channel this spark directly into your top challenge right now.",
            suggestedFocusMinutes = 50
        ),
        EmotionWord(
            id = "inspired",
            labelVi = "Đầy cảm hứng",
            labelEn = "Inspired",
            quadrant = MoodQuadrant.HIGH_PLEASANT,
            regulationTipVi = "Ghi nhanh ý tưởng cốt lõi rồi khóa 25 phút để biến nó thành hình hài.",
            regulationTipEn = "Capture the core spark, then lock in 25m to give it shape.",
            suggestedFocusMinutes = 25
        ),
        EmotionWord(
            id = "determined",
            labelVi = "Quyết tâm",
            labelEn = "Determined",
            quadrant = MoodQuadrant.HIGH_PLEASANT,
            regulationTipVi = "Chọn duy nhất 1 đầu việc và hoàn tất dứt điểm trong một nhịp.",
            regulationTipEn = "Pick one single milestone and clear it end-to-end.",
            suggestedFocusMinutes = 25
        ),
        EmotionWord(
            id = "joyful",
            labelVi = "Vui vẻ",
            labelEn = "Joyful",
            quadrant = MoodQuadrant.HIGH_PLEASANT,
            regulationTipVi = "Tâm thế tích cực giúp học hỏi rất nhanh — hãy thử 1 mục tiêu sáng tạo.",
            regulationTipEn = "Positive mood accelerates learning — try a creative sprint.",
            suggestedFocusMinutes = 25
        ),
        // LOW_PLEASANT
        EmotionWord(
            id = "calm",
            labelVi = "Bình thản",
            labelEn = "Calm",
            quadrant = MoodQuadrant.LOW_PLEASANT,
            regulationTipVi = "Trạng thái vàng cho Deep Work bền bỉ không gắng sức.",
            regulationTipEn = "Golden baseline for steady, effortless Deep Work.",
            suggestedFocusMinutes = 25
        ),
        EmotionWord(
            id = "grateful",
            labelVi = "Biết ơn",
            labelEn = "Grateful",
            quadrant = MoodQuadrant.LOW_PLEASANT,
            regulationTipVi = "Lưu lại 1 dòng biết ơn vào Nhật ký hoặc Hộp Thời Gian.",
            regulationTipEn = "Preserve one grateful thought in your Journal or Time Capsule.",
            suggestedFocusMinutes = 10
        ),
        EmotionWord(
            id = "grounded",
            labelVi = "Vững chãi",
            labelEn = "Grounded",
            quadrant = MoodQuadrant.LOW_PLEASANT,
            regulationTipVi = "Từng bước chắc chắn sẽ đưa cậu chủ đi xa hơn vội vã.",
            regulationTipEn = "Steady footsteps outlast frantic sprints every time.",
            suggestedFocusMinutes = 25
        ),
        EmotionWord(
            id = "peaceful",
            labelVi = "An yên",
            labelEn = "Peaceful",
            quadrant = MoodQuadrant.LOW_PLEASANT,
            regulationTipVi = "Giữ sự tĩnh tại này với âm thanh mưa đêm hoặc sóng tĩnh.",
            regulationTipEn = "Protect this stillness with Gentle Rain or Calm Ocean.",
            suggestedFocusMinutes = 25
        ),
        // HIGH_UNPLEASANT
        EmotionWord(
            id = "anxious",
            labelVi = "Lo âu",
            labelEn = "Anxious",
            quadrant = MoodQuadrant.HIGH_UNPLEASANT,
            regulationTipVi = "Khoa học gọi tên cảm xúc giúp dịu hạch hạnh nhân. Chia nhỏ việc thành 10 phút thôi.",
            regulationTipEn = "Naming anxiety quiets the amygdala. Shrink the next step to 10 minutes.",
            suggestedFocusMinutes = 10
        ),
        EmotionWord(
            id = "overwhelmed",
            labelVi = "Quá tải",
            labelEn = "Overwhelmed",
            quadrant = MoodQuadrant.HIGH_UNPLEASANT,
            regulationTipVi = "Tạm bỏ toàn bộ danh sách dài, chỉ chọn ĐÚNG 1 việc nhỏ trong 10 phút.",
            regulationTipEn = "Ignore the long list. Pick ONLY one tiny 10-minute step.",
            suggestedFocusMinutes = 10
        ),
        EmotionWord(
            id = "frustrated",
            labelVi = "Bứt rứt",
            labelEn = "Frustrated",
            quadrant = MoodQuadrant.HIGH_UNPLEASANT,
            regulationTipVi = "Hít thở chậm 6 giây để hạ nhịp tim rồi chuyển sang đầu việc dễ thở hơn.",
            regulationTipEn = "Take a 6s breath reset, then pivot to a cleaner micro-task.",
            suggestedFocusMinutes = 10
        ),
        EmotionWord(
            id = "restless",
            labelVi = "Bồn chồn",
            labelEn = "Restless",
            quadrant = MoodQuadrant.HIGH_UNPLEASANT,
            regulationTipVi = "Bật Nhiễu nâu (Brown Noise) kết hợp 10 phút dọn gọn không gian làm việc.",
            regulationTipEn = "Turn on Brown Noise for a focused 10-minute reset.",
            suggestedFocusMinutes = 10
        ),
        // LOW_UNPLEASANT
        EmotionWord(
            id = "drained",
            labelVi = "Cạn năng lượng",
            labelEn = "Drained",
            quadrant = MoodQuadrant.LOW_UNPLEASANT,
            regulationTipVi = "Không cần gồng sức hôm nay — nghỉ ngơi hoặc 10 phút đọc nhẹ là đủ.",
            regulationTipEn = "Zero pressure today — rest or a soft 10-minute session is enough.",
            suggestedFocusMinutes = 10
        ),
        EmotionWord(
            id = "unmotivated",
            labelVi = "Mất đà",
            labelEn = "Unmotivated",
            quadrant = MoodQuadrant.LOW_UNPLEASANT,
            regulationTipVi = "Động lực đến SAU hành động. Thử quy tắc 10 phút kèm tự thưởng cuối giờ.",
            regulationTipEn = "Motivation follows motion. Try 10m with Temptation Bundling.",
            suggestedFocusMinutes = 10
        ),
        EmotionWord(
            id = "foggy",
            labelVi = "Mơ hồ",
            labelEn = "Foggy",
            quadrant = MoodQuadrant.LOW_UNPLEASANT,
            regulationTipVi = "Mở Sóng Alpha 10Hz và viết 2 dòng suy nghĩ đang vướng ra giấy.",
            regulationTipEn = "Put on Alpha 10Hz and brain-dump 2 lines onto paper.",
            suggestedFocusMinutes = 10
        ),
        EmotionWord(
            id = "lonely",
            labelVi = "Trống trải",
            labelEn = "Lonely",
            quadrant = MoodQuadrant.LOW_UNPLEASANT,
            regulationTipVi = "Luôn có Tôi đồng hành cùng cậu chủ. Hãy ôn lại 1 kỷ niệm đẹp ở Bộ sưu tập.",
            regulationTipEn = "You are never alone here — revisit a warm memory in Gallery.",
            suggestedFocusMinutes = 10
        )
    )

    fun findEmotionWord(id: String): EmotionWord? = moodCompassWords.firstOrNull { it.id == id }

    fun evaluateUlyssesPactProgress(
        pact: UlyssesPact,
        habitRecords: List<HabitRecordEntity>,
        journals: List<DailyJournalEntity>,
        sanctuaryBlooms: List<SanctuaryBloom>,
        today: LocalDate = LocalDate.now()
    ): Pair<Int, UlyssesPactStatus> {
        val startKey = pact.startDateKey
        val endKey = pact.endDateKey
        val end = runCatching { LocalDate.parse(endKey) }.getOrNull() ?: today
        fun inWindow(dateKey: String): Boolean = dateKey.length >= 10 && dateKey >= startKey && dateKey <= endKey

        val currentCount = when (pact.type) {
            UlyssesPactType.STREAK_3D -> habitRecords
                .asSequence()
                .filter { it.completed && inWindow(it.dateKey) }
                .map { it.dateKey }
                .distinct()
                .count()
            UlyssesPactType.FLOW_3_SESSIONS -> sanctuaryBlooms
                .count { it.completed && it.minutes > 0 && inWindow(it.dateKey) }
            UlyssesPactType.EVENING_CLOSURE_3D -> journals
                .asSequence()
                .filter { inWindow(it.dateKey) }
                .map { it.dateKey }
                .distinct()
                .count()
        }

        if (pact.status == UlyssesPactStatus.WON) {
            return pact.type.targetCount to UlyssesPactStatus.WON
        }
        val computedStatus = when {
            currentCount >= pact.type.targetCount -> UlyssesPactStatus.WON
            today.isAfter(end) -> UlyssesPactStatus.FAILED
            else -> UlyssesPactStatus.ACTIVE
        }
        return currentCount.coerceAtMost(pact.type.targetCount) to computedStatus
    }

    fun buildLifeHeatmap(
        tasks: List<TaskEntity>,
        habitRecords: List<HabitRecordEntity>,
        journals: List<DailyJournalEntity>,
        sanctuaryBlooms: List<SanctuaryBloom>,
        today: LocalDate = LocalDate.now(),
        totalDays: Int = 84,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): LifeHeatmapSummary {
        val safeDays = totalDays.coerceIn(7, 365)
        val startDay = today.minusDays((safeDays - 1).toLong())
        val startKey = startDay.toString()
        val todayKey = today.toString()
        val cutoffMillis = startDay.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val scoreByDate = HashMap<String, Int>(safeDays)
        fun addScore(dateKey: String, delta: Int) {
            scoreByDate[dateKey] = (scoreByDate[dateKey] ?: 0) + delta
        }

        tasks.forEach { task ->
            if (task.status == TaskStatus.DONE.name && task.updatedAt >= cutoffMillis) {
                val d = Instant.ofEpochMilli(task.updatedAt).atZone(zoneId).toLocalDate().toString()
                if (d >= startKey && d <= todayKey) addScore(d, 2)
            }
        }
        habitRecords.forEach { rec ->
            if (rec.completed && rec.dateKey >= startKey && rec.dateKey <= todayKey) {
                addScore(rec.dateKey, 1)
            }
        }
        journals.forEach { j ->
            if (j.dateKey >= startKey && j.dateKey <= todayKey) {
                addScore(j.dateKey, 2)
            }
        }
        sanctuaryBlooms.forEach { b ->
            if (b.completed && b.minutes > 0 && b.dateKey >= startKey && b.dateKey <= todayKey) {
                addScore(b.dateKey, 2)
            }
        }

        val days = (0 until safeDays).map { offset ->
            val key = startDay.plusDays(offset.toLong()).toString()
            val raw = scoreByDate[key] ?: 0
            val intensity = when {
                raw <= 0 -> 0
                raw <= 2 -> 1
                raw <= 4 -> 2
                raw <= 7 -> 3
                else -> 4
            }
            LifeHeatmapDay(dateKey = key, intensity = intensity, activityScore = raw)
        }

        var bestChain = 0
        var runChain = 0
        days.forEach { day ->
            if (day.activityScore > 0) {
                runChain++
                if (runChain > bestChain) bestChain = runChain
            } else {
                runChain = 0
            }
        }

        var currentChain = 0
        var idx = days.lastIndex
        if (idx >= 0 && days[idx].activityScore == 0) {
            idx--
        }
        while (idx >= 0 && days[idx].activityScore > 0) {
            currentChain++
            idx--
        }

        return LifeHeatmapSummary(
            days = days,
            activeDaysCount = days.count { it.activityScore > 0 },
            currentChain = currentChain,
            bestChain = bestChain
        )
    }

    fun detectPhoenixRecovery(
        tasks: List<TaskEntity>,
        habitRecords: List<HabitRecordEntity>,
        journals: List<DailyJournalEntity>,
        sanctuaryBlooms: List<SanctuaryBloom>,
        recoveredDates: Set<String> = emptySet(),
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): PhoenixRecoveryState? {
        val todayKey = today.toString()
        if (todayKey in recoveredDates) return null
        val todayStartMs = today.atStartOfDay(zoneId).toInstant().toEpochMilli()

        var maxPriorTaskMs = -1L
        tasks.forEach { task ->
            if (task.status == TaskStatus.DONE.name) {
                if (task.updatedAt >= todayStartMs) return null
                if (task.updatedAt > maxPriorTaskMs) maxPriorTaskMs = task.updatedAt
            }
        }

        var maxPriorKey: String? = if (maxPriorTaskMs > 0L) {
            Instant.ofEpochMilli(maxPriorTaskMs).atZone(zoneId).toLocalDate().toString()
        } else null

        fun checkDateKey(dateKey: String): Boolean {
            if (dateKey.length < 10) return false
            if (dateKey == todayKey) return true
            if (dateKey < todayKey && (maxPriorKey == null || dateKey > maxPriorKey!!)) {
                maxPriorKey = dateKey
            }
            return false
        }

        for (rec in habitRecords) {
            if (rec.completed && checkDateKey(rec.dateKey)) return null
        }
        for (j in journals) {
            if (checkDateKey(j.dateKey)) return null
        }
        for (b in sanctuaryBlooms) {
            if (b.completed && b.minutes > 0 && checkDateKey(b.dateKey)) return null
        }

        val resolvedPrior = maxPriorKey?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return null
        val gapDays = ChronoUnit.DAYS.between(resolvedPrior, today) - 1L
        if (gapDays < 2L) return null

        return PhoenixRecoveryState(
            inactiveDays = gapDays.toInt(),
            titleVi = "Phượng Hoàng Tái Khởi",
            titleEn = "Phoenix Recovery",
            messageVi = "Sau ${gapDays} ngày tạm nghỉ, mọi chuỗi đều có quyền bắt đầu lại dịu dàng. Chỉ 1 bước 10 phút để nhóm lại ngọn lửa nhé!",
            messageEn = "After $gapDays quiet days, welcome back without guilt. One calm 10-minute step sparks your momentum again.",
            bonusXp = 40
        )
    }

    private data class Quintuple(
        val a: String,
        val b: String,
        val c: String,
        val d: String,
        val e: Int
    )
}

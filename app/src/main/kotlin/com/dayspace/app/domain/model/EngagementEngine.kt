package com.dayspace.app.domain.model

import com.dayspace.app.data.database.CollectionImageEntity
import com.dayspace.app.data.database.DailyJournalEntity
import com.dayspace.app.data.database.ExpenseEntity
import com.dayspace.app.data.database.FeedPostEntity
import com.dayspace.app.data.database.GoalEntity
import com.dayspace.app.data.database.HabitEntity
import com.dayspace.app.data.database.HabitRecordEntity
import com.dayspace.app.data.database.NoteEntity
import com.dayspace.app.data.database.TaskEntity
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

enum class CompanionMood {
    ENERGIZED,
    PROUD,
    FOCUSED,
    GENTLE_NUDGE,
    NIGHT_CARE
}

enum class StreakTier {
    NONE,
    SPARK,
    BRONZE,
    SILVER,
    GOLD,
    AURORA
}

data class DailyMomentumSnapshot(
    val progressPercent: Int,
    val tasksDoneToday: Int,
    val tasksTotalToday: Int,
    val habitsDoneToday: Int,
    val habitsTotalToday: Int,
    val hasJournalToday: Boolean,
    val focusMinutesToday: Int,
    val remainingLoops: Int,
    val isComplete: Boolean,
    val mood: CompanionMood,
    val headlineVi: String,
    val headlineEn: String,
    val zeigarnikCtaVi: String,
    val zeigarnikCtaEn: String,
    val rawScore: Int = progressPercent,
    val isOverdrive: Boolean = false
)

data class ResurfacedKnowledge(
    val id: String,
    val sourceLabelVi: String,
    val sourceLabelEn: String,
    val title: String,
    val excerpt: String,
    val daysAgo: Long
)

enum class FreshStartAction {
    OPEN_EVENING_CLOSURE,
    OPEN_WEEKLY_WRAPPED,
    OPEN_GOALS
}

data class FreshStartPrompt(
    val id: String,
    val badgeVi: String,
    val badgeEn: String,
    val titleVi: String,
    val titleEn: String,
    val ctaVi: String,
    val ctaEn: String,
    val action: FreshStartAction
)

data class HabitStreakStatus(
    val rawStreak: Int,
    val effectiveStreak: Int,
    val shieldsEarned: Int,
    val shieldsRemaining: Int,
    val freezeProtected: Boolean,
    val tier: StreakTier
)

data class DailyMomentChip(
    val id: String,
    val label: String,
    val insertText: String
)

data class MemoryFlashback(
    val image: CollectionImageEntity,
    val daysAgo: Long,
    val captionVi: String,
    val captionEn: String
)

data class WeeklyWrappedReport(
    val tasksCompleted: Int,
    val totalFocusMinutes: Int,
    val habitCheckIns: Int,
    val topHabitTitle: String,
    val topHabitStreak: Int,
    val journalsCount: Int,
    val photosCount: Int,
    val highlightPhotoPath: String?,
    val archetypeTitleVi: String,
    val archetypeTitleEn: String,
    val archetypeTaglineVi: String,
    val archetypeTaglineEn: String,
    val butlerNoteVi: String,
    val butlerNoteEn: String
)

object EngagementEngine {

    private const val ENDOWED_BASE_PROGRESS = 15

    fun computeDailyMomentum(
        tasks: List<TaskEntity>,
        habits: List<HabitEntity>,
        habitRecords: List<HabitRecordEntity>,
        journals: List<DailyJournalEntity>,
        focusMinutesToday: Int,
        today: LocalDate = LocalDate.now(),
        currentHour: Int = 12,
        userTitle: String = "cậu chủ",
        zoneId: ZoneId = ZoneId.systemDefault()
    ): DailyMomentumSnapshot {
        val todayKey = today.toString()
        val dayStart = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val dayEnd = today.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L
        val safeTitle = userTitle.ifBlank { "cậu chủ" }

        val openTasks = tasks.filter { it.status != TaskStatus.DONE.name && it.status != TaskStatus.FAILED.name }
        val doneTodayTasks = tasks.filter {
            it.status == TaskStatus.DONE.name && it.updatedAt in dayStart..dayEnd
        }
        val tasksDoneCount = doneTodayTasks.size
        val tasksTotalCount = tasksDoneCount + openTasks.size

        val scheduledHabits = habits.filter { today.dayOfWeek.value in it.scheduledDaysSet() }
        val doneHabitIds = habitRecords
            .filter { it.dateKey == todayKey && it.completed }
            .map { it.habitId }
            .toSet()
        val habitsDoneCount = scheduledHabits.count { it.id in doneHabitIds }
        val habitsTotalCount = scheduledHabits.size

        val hasJournalToday = journals.any { it.dateKey == todayKey }
        val taskFocusToday = tasks.filter { it.updatedAt in dayStart..dayEnd }.sumOf { it.focusMinutes }
        val totalFocusToday = maxOf(focusMinutesToday, taskFocusToday)

        // Endowed progress + SDT Autonomy flexible scoring (145% max raw potential capped at 100% display)
        val taskRatio = if (tasksTotalCount > 0) tasksDoneCount.toFloat() / tasksTotalCount else 0f
        val habitRatio = if (habitsTotalCount > 0) habitsDoneCount.toFloat() / habitsTotalCount else 0f
        val journalRatio = if (hasJournalToday) 1f else 0f
        val focusRatio = (totalFocusToday / 25f).coerceIn(0f, 1f)

        val earnedFloat = if (tasksTotalCount == 0 && habitsTotalCount == 0) {
            (journalRatio * 42f) + (focusRatio * 43f)
        } else {
            (if (tasksTotalCount > 0) taskRatio * 45f else 0f) +
                (if (habitsTotalCount > 0) habitRatio * 35f else 0f) +
                (journalRatio * 25f) +
                (focusRatio * 25f)
        }
        val rawScore = (ENDOWED_BASE_PROGRESS + earnedFloat.toInt()).coerceAtLeast(ENDOWED_BASE_PROGRESS)
        val progressPercent = rawScore.coerceIn(ENDOWED_BASE_PROGRESS, 100)
        val isOverdrive = rawScore > 100

        val openTasksLeft = (tasksTotalCount - tasksDoneCount).coerceAtLeast(0)
        val openHabitsLeft = (habitsTotalCount - habitsDoneCount).coerceAtLeast(0)
        val remainingLoops = (if (openTasksLeft > 0) 1 else 0) +
            (if (openHabitsLeft > 0) 1 else 0) +
            (if (!hasJournalToday) 1 else 0) +
            (if (totalFocusToday < 25) 1 else 0)

        val isComplete = progressPercent >= 100 || remainingLoops == 0

        val mood = when {
            currentHour >= 22 || currentHour < 5 -> CompanionMood.NIGHT_CARE
            isComplete -> CompanionMood.PROUD
            totalFocusToday >= 25 -> CompanionMood.FOCUSED
            progressPercent >= 50 -> CompanionMood.ENERGIZED
            else -> CompanionMood.GENTLE_NUDGE
        }

        val (headlineVi, headlineEn) = when (mood) {
            CompanionMood.NIGHT_CARE ->
                "Đã muộn rồi $safeTitle, hãy khép nhẹ hôm nay và nghỉ ngơi sớm" to
                    "It is getting late — wrap up gently and get good rest"
            CompanionMood.PROUD ->
                "Tuyệt vời thưa $safeTitle! Mọi vòng tròn hôm nay đã khép trọn" to
                    "Outstanding! Every loop for today is cleanly closed"
            CompanionMood.FOCUSED ->
                "Nhịp Deep Work rất vững — đã đạt $totalFocusToday phút tập trung" to
                    "Deep focus momentum is strong — $totalFocusToday focused minutes"
            CompanionMood.ENERGIZED ->
                "Đà tiến rất đẹp ($progressPercent%) — giữ nhịp thêm chút nữa thôi" to
                    "Great momentum ($progressPercent%) — keep this rhythm going"
            CompanionMood.GENTLE_NUDGE ->
                "Khởi đầu sẵn $progressPercent% — chỉ 1 bước nhỏ để tạo đà hôm nay" to
                    "Already $progressPercent% started — one small win sparks today"
        }

        val (ctaVi, ctaEn) = when {
            isComplete ->
                "Sẵn sàng khép ngày viên mãn hoặc xem Tổng kết tuần" to
                    "Ready for Evening Closure or Weekly Wrapped"
            openHabitsLeft > 0 ->
                "Chỉ còn $openHabitsLeft thói quen nữa để giữ vững chuỗi kỷ luật" to
                    "Only $openHabitsLeft habit left to protect your streak"
            openTasksLeft > 0 ->
                "Còn $openTasksLeft việc đang mở — xử lý nhanh 1 việc đầu tiên nhé" to
                    "$openTasksLeft open task left — clear just one next"
            !hasJournalToday ->
                "Chỉ còn 1 dòng Khép Ngày nữa là hoàn tất trọn vẹn 100%" to
                    "Just 1 quick Evening reflection left to close today at 100%"
            else ->
                "Làm thêm 1 phiên tập trung 25 phút để khép trọn vòng tròn" to
                    "Complete one 25m focus session to close the final ring"
        }

        return DailyMomentumSnapshot(
            progressPercent = progressPercent,
            tasksDoneToday = tasksDoneCount,
            tasksTotalToday = tasksTotalCount,
            habitsDoneToday = habitsDoneCount,
            habitsTotalToday = habitsTotalCount,
            hasJournalToday = hasJournalToday,
            focusMinutesToday = totalFocusToday,
            remainingLoops = remainingLoops,
            isComplete = isComplete,
            mood = mood,
            headlineVi = headlineVi,
            headlineEn = headlineEn,
            zeigarnikCtaVi = ctaVi,
            zeigarnikCtaEn = ctaEn,
            rawScore = rawScore,
            isOverdrive = isOverdrive
        )
    }

    fun computeHabitStreakWithFreeze(
        habit: HabitEntity,
        doneDates: Set<String>,
        today: LocalDate = LocalDate.now(),
        bonusShields: Int = 0
    ): HabitStreakStatus {
        val rawStreak = computeHabitStreak(habit, doneDates, today)
        val scheduled = habit.scheduledDaysSet()

        // Earn 1 shield for every 7 completed days in the last 30 days (max 2) + earned chest shields
        val windowStart = today.minusDays(29)
        val doneLast30 = doneDates.count { dateStr ->
            val d = runCatching { LocalDate.parse(dateStr) }.getOrNull() ?: return@count false
            !d.isBefore(windowStart) && !d.isAfter(today)
        }
        val shieldsEarned = ((doneLast30 / 7) + bonusShields.coerceAtLeast(0)).coerceIn(0, 4)

        var cursor = today
        if (cursor.toString() !in doneDates) {
            cursor = cursor.minusDays(1)
        }
        var effectiveStreak = 0
        var shieldsUsed = 0
        for (step in 0 until 365) {
            val key = cursor.toString()
            val isScheduled = cursor.dayOfWeek.value in scheduled
            if (key in doneDates) {
                effectiveStreak++
            } else if (isScheduled) {
                val prevKey = cursor.minusDays(1).toString()
                // Only use a shield if there is an actual active streak behind the missed day
                if (shieldsUsed < shieldsEarned && effectiveStreak > 0 && (prevKey in doneDates || shieldsEarned - shieldsUsed > 1)) {
                    shieldsUsed++
                } else if (shieldsUsed < shieldsEarned && effectiveStreak == 0 && step == 0 && prevKey in doneDates) {
                    shieldsUsed++
                } else {
                    break
                }
            }
            cursor = cursor.minusDays(1)
        }

        val finalEffective = maxOf(rawStreak, effectiveStreak)
        val tier = when {
            finalEffective >= 30 -> StreakTier.AURORA
            finalEffective >= 14 -> StreakTier.GOLD
            finalEffective >= 7 -> StreakTier.SILVER
            finalEffective >= 3 -> StreakTier.BRONZE
            finalEffective >= 1 -> StreakTier.SPARK
            else -> StreakTier.NONE
        }

        return HabitStreakStatus(
            rawStreak = rawStreak,
            effectiveStreak = finalEffective,
            shieldsEarned = shieldsEarned,
            shieldsRemaining = (shieldsEarned - shieldsUsed).coerceAtLeast(0),
            freezeProtected = finalEffective > rawStreak && shieldsUsed > 0,
            tier = tier
        )
    }

    fun buildTodayMoments(
        dateKey: String,
        tasks: List<TaskEntity>,
        habits: List<HabitEntity>,
        habitRecords: List<HabitRecordEntity>,
        expenses: List<ExpenseEntity>,
        images: List<CollectionImageEntity>,
        isEnglish: Boolean,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<DailyMomentChip> {
        val targetDate = runCatching { LocalDate.parse(dateKey) }.getOrNull() ?: LocalDate.now()
        val dayStart = targetDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val dayEnd = targetDate.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L

        val chips = mutableListOf<DailyMomentChip>()

        val doneTask = tasks
            .filter { it.status == TaskStatus.DONE.name && it.updatedAt in dayStart..dayEnd }
            .maxByOrNull { it.updatedAt }
        if (doneTask != null) {
            chips.add(
                DailyMomentChip(
                    id = "task_${doneTask.id}",
                    label = if (isEnglish) "✓ ${doneTask.title}" else "✓ Xong: ${doneTask.title}",
                    insertText = if (isEnglish) "Completed today: ${doneTask.title}" else "Đã hoàn thành: ${doneTask.title}"
                )
            )
        }

        val doneHabitIds = habitRecords
            .filter { it.dateKey == dateKey && it.completed }
            .map { it.habitId }
            .toSet()
        val doneHabit = habits.firstOrNull { it.id in doneHabitIds }
        if (doneHabit != null) {
            chips.add(
                DailyMomentChip(
                    id = "habit_${doneHabit.id}",
                    label = if (isEnglish) "🔥 ${doneHabit.title}" else "🔥 Thói quen: ${doneHabit.title}",
                    insertText = if (isEnglish) "Kept habit: ${doneHabit.title}" else "Giữ vững thói quen: ${doneHabit.title}"
                )
            )
        }

        val todayPhotos = images.filter { it.createdAt in dayStart..dayEnd }
        if (todayPhotos.isNotEmpty()) {
            chips.add(
                DailyMomentChip(
                    id = "photos_$dateKey",
                    label = if (isEnglish) "📸 ${todayPhotos.size} new photo(s)" else "📸 ${todayPhotos.size} ảnh hôm nay",
                    insertText = if (isEnglish) "Captured ${todayPhotos.size} visual moment(s) today." else "Hôm nay đã lưu lại ${todayPhotos.size} khoảnh khắc ảnh."
                )
            )
        }

        val topExpense = expenses
            .filter { !it.isIncome && !it.note.startsWith("[PLANNED]") && it.dateMillis in dayStart..dayEnd }
            .maxByOrNull { it.amount }
        if (topExpense != null) {
            val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("vi-VN"))
            val amtText = "${nf.format(topExpense.amount)}đ"
            chips.add(
                DailyMomentChip(
                    id = "exp_${topExpense.id}",
                    label = if (isEnglish) "💳 ${topExpense.title} ($amtText)" else "💳 ${topExpense.title} ($amtText)",
                    insertText = if (isEnglish) "Notable expense: ${topExpense.title} ($amtText)." else "Khoản chi đáng nhớ: ${topExpense.title} ($amtText)."
                )
            )
        }

        return chips.take(4)
    }

    fun buildWeeklyWrapped(
        tasks: List<TaskEntity>,
        goals: List<GoalEntity>,
        habits: List<HabitEntity>,
        habitRecords: List<HabitRecordEntity>,
        journals: List<DailyJournalEntity>,
        images: List<CollectionImageEntity>,
        expenses: List<ExpenseEntity>,
        userTitle: String = "cậu chủ",
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): WeeklyWrappedReport {
        val safeTitle = userTitle.ifBlank { "cậu chủ" }
        val weekStart = today.minusDays(6)
        val startMs = weekStart.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMs = today.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli() - 1L

        val doneWeekTasks = tasks.filter { it.status == TaskStatus.DONE.name && it.updatedAt in startMs..endMs }
        val totalFocusMinutes = tasks.filter { it.updatedAt in startMs..endMs }.sumOf { it.focusMinutes }
        val weekDateKeys = (0..6).map { weekStart.plusDays(it.toLong()).toString() }.toSet()
        val weekHabitCheckIns = habitRecords.count { it.completed && it.dateKey in weekDateKeys }

        val topHabitPair = habits.map { habit ->
            val dates = habitRecords.filter { it.habitId == habit.id && it.completed }.map { it.dateKey }.toSet()
            habit to computeHabitStreakWithFreeze(habit, dates, today).effectiveStreak
        }.maxByOrNull { it.second }

        val weekJournals = journals.filter { j ->
            val d = runCatching { LocalDate.parse(j.dateKey) }.getOrNull() ?: return@filter false
            !d.isBefore(weekStart) && !d.isAfter(today)
        }
        val weekPhotos = images.filter { it.createdAt in startMs..endMs }
        val highlightPhoto = weekPhotos
            .sortedWith(compareByDescending<CollectionImageEntity> { it.isFavorite }.thenByDescending { it.isPinned }.thenByDescending { it.createdAt })
            .firstOrNull()
            ?: images.maxByOrNull { (if (it.isFavorite) 2 else 0) + (if (it.isPinned) 1 else 0) }

        val topHabitStreak = topHabitPair?.second ?: 0
        val completedGoals = goals.count { it.status == TaskStatus.DONE.name && it.updatedAt in startMs..endMs }

        val (titleVi, titleEn, tagVi, tagEn) = when {
            totalFocusMinutes >= 90 -> listOf(
                "Kiến Trúc Sư Tập Trung",
                "Deep Focus Architect",
                "Bạn bảo vệ sự tĩnh lặng và hoàn thành $totalFocusMinutes phút tập trung sâu.",
                "You protected your attention for $totalFocusMinutes deep focus minutes."
            )
            topHabitStreak >= 7 || weekHabitCheckIns >= 7 -> listOf(
                "Người Giữ Nhịp Kỷ Luật",
                "Rhythm Keeper",
                "Kỷ luật đều đặn với $weekHabitCheckIns lượt check-in thói quen trong tuần.",
                "Steady discipline with $weekHabitCheckIns habit check-ins this week."
            )
            weekJournals.size + weekPhotos.size >= 5 -> listOf(
                "Nhà Sưu Tầm Ký Ức",
                "Memory Curator",
                "Lưu giữ ${weekJournals.size} trang nhật ký và ${weekPhotos.size} khung hình đáng nhớ.",
                "Preserved ${weekJournals.size} journal entries and ${weekPhotos.size} visual moments."
            )
            doneWeekTasks.size + completedGoals >= 4 -> listOf(
                "Người Hành Động Quyết Đoán",
                "Momentum Builder",
                "Chinh phục gọn ${doneWeekTasks.size} công việc cùng $completedGoals mục tiêu tuần.",
                "Cleared ${doneWeekTasks.size} tasks and $completedGoals goals this week."
            )
            else -> listOf(
                "Người Khởi Hành Bền Bỉ",
                "Steady Voyager",
                "Mỗi bước nhỏ đều đặt nền móng vững chắc cho phiên bản tốt hơn của chính mình.",
                "Every small step builds the foundation for your stronger self."
            )
        }.let { Quadruple(it[0], it[1], it[2], it[3]) }

        val weekSpentCount = expenses.count { !it.isIncome && it.dateMillis in startMs..endMs }
        val butlerVi = "Thưa $safeTitle, tuần qua $safeTitle đã hoàn tất ${doneWeekTasks.size} việc" +
            (if (totalFocusMinutes > 0) ", tích lũy $totalFocusMinutes phút Deep Work" else "") +
            (if (weekSpentCount > 0) " và ghi chép $weekSpentCount giao dịch gọn gàng" else "") +
            ". Tôi luôn sẵn sàng đồng hành cùng $safeTitle bước vào tuần mới rực rỡ hơn."

        val butlerEn = "This week you completed ${doneWeekTasks.size} tasks" +
            (if (totalFocusMinutes > 0) ", logged $totalFocusMinutes Deep Work minutes" else "") +
            (if (weekSpentCount > 0) ", and tracked $weekSpentCount expenses" else "") +
            ". Ready to carry this momentum into the week ahead."

        return WeeklyWrappedReport(
            tasksCompleted = doneWeekTasks.size,
            totalFocusMinutes = totalFocusMinutes,
            habitCheckIns = weekHabitCheckIns,
            topHabitTitle = topHabitPair?.first?.title.orEmpty(),
            topHabitStreak = topHabitStreak,
            journalsCount = weekJournals.size,
            photosCount = weekPhotos.size,
            highlightPhotoPath = highlightPhoto?.localFilePath,
            archetypeTitleVi = titleVi,
            archetypeTitleEn = titleEn,
            archetypeTaglineVi = tagVi,
            archetypeTaglineEn = tagEn,
            butlerNoteVi = butlerVi,
            butlerNoteEn = butlerEn
        )
    }

    fun pickMemoryFlashback(
        images: List<CollectionImageEntity>,
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): MemoryFlashback? {
        if (images.isEmpty()) return null
        val olderPool = images.filter { img ->
            val createdDate = Instant.ofEpochMilli(img.createdAt).atZone(zoneId).toLocalDate()
            ChronoUnit.DAYS.between(createdDate, today) >= 3L
        }
        val pool = olderPool.ifEmpty {
            images.filter { it.isFavorite || it.isPinned }.ifEmpty { images }
        }
        val idx = (today.toEpochDay().mod(pool.size)).coerceIn(0, pool.lastIndex)
        val picked = pool[idx]
        val createdDate = Instant.ofEpochMilli(picked.createdAt).atZone(zoneId).toLocalDate()
        val daysAgo = ChronoUnit.DAYS.between(createdDate, today).coerceAtLeast(0L)
        val captionVi = when {
            daysAgo >= 30L -> "Ký ức ${daysAgo / 30} tháng trước"
            daysAgo >= 1L -> "Khoảnh khắc $daysAgo ngày trước"
            else -> "Góc ảnh yêu thích hôm nay"
        }
        val captionEn = when {
            daysAgo >= 30L -> "Memory from ${daysAgo / 30} month(s) ago"
            daysAgo >= 1L -> "Moment from $daysAgo day(s) ago"
            else -> "Featured visual today"
        }
        return MemoryFlashback(
            image = picked,
            daysAgo = daysAgo,
            captionVi = captionVi,
            captionEn = captionEn
        )
    }

    fun pickSpacedResurfacingItem(
        notes: List<NoteEntity>,
        journals: List<DailyJournalEntity>,
        feedPosts: List<FeedPostEntity>,
        dismissedIds: Set<String> = emptySet(),
        today: LocalDate = LocalDate.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): ResurfacedKnowledge? {
        data class Candidate(
            val knowledge: ResurfacedKnowledge,
            val milestoneDelta: Long,
            val priorityBoost: Int
        )

        val milestones = listOf(3L, 7L, 14L, 30L, 60L, 90L, 180L, 365L)
        val candidates = mutableListOf<Candidate>()

        fun registerCandidate(
            id: String,
            sourceVi: String,
            sourceEn: String,
            title: String,
            rawBody: String,
            daysAgo: Long,
            priorityBoost: Int
        ) {
            if (id in dismissedIds || daysAgo < 3L) return
            val cleanExcerpt = rawBody
                .replace(Regex("[#*>_`]+"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()
            if (cleanExcerpt.length < 12) return
            val bestDelta = milestones.minOfOrNull { m -> abs(daysAgo - m) } ?: Long.MAX_VALUE
            candidates += Candidate(
                knowledge = ResurfacedKnowledge(
                    id = id,
                    sourceLabelVi = sourceVi,
                    sourceLabelEn = sourceEn,
                    title = title.ifBlank { sourceVi },
                    excerpt = cleanExcerpt.take(160),
                    daysAgo = daysAgo
                ),
                milestoneDelta = bestDelta,
                priorityBoost = priorityBoost
            )
        }

        notes.asSequence()
            .filter { !it.isTrashed }
            .forEach { note ->
                val noteDate = Instant.ofEpochMilli(note.updatedAt).atZone(zoneId).toLocalDate()
                val daysAgo = ChronoUnit.DAYS.between(noteDate, today)
                registerCandidate(
                    id = "note_${note.id}",
                    sourceVi = if (note.noteType == "SNIPPET") "Code Snippet cũ" else "Ghi chú của bạn",
                    sourceEn = if (note.noteType == "SNIPPET") "Past Code Snippet" else "Your Past Note",
                    title = note.title,
                    rawBody = note.content,
                    daysAgo = daysAgo,
                    priorityBoost = if (note.isStarred) 2 else 1
                )
            }

        journals.forEach { journal ->
            val jDate = runCatching { LocalDate.parse(journal.dateKey) }.getOrNull() ?: return@forEach
            val daysAgo = ChronoUnit.DAYS.between(jDate, today)
            val lessonText = listOf(
                journal.lessonsLearned,
                journal.achievements,
                journal.completedSummary,
                journal.freeNotes
            ).firstOrNull { it.isNotBlank() }.orEmpty()
            registerCandidate(
                id = "journal_${journal.id}",
                sourceVi = "Bài học Nhật ký",
                sourceEn = "Journal Lesson",
                title = journal.dateKey,
                rawBody = lessonText,
                daysAgo = daysAgo,
                priorityBoost = if (journal.lessonsLearned.isNotBlank()) 3 else 1
            )
        }

        feedPosts.forEach { post ->
            val pDate = Instant.ofEpochMilli(post.createdAt).atZone(zoneId).toLocalDate()
            val daysAgo = ChronoUnit.DAYS.between(pDate, today)
            val lines = post.content.lines().filter { it.isNotBlank() }
            val title = lines.firstOrNull()?.replace("#", "")?.trim().orEmpty().take(54)
            val body = lines.drop(1).joinToString(" ").ifBlank { post.content }
            registerCandidate(
                id = "post_${post.id}",
                sourceVi = if (post.spaceId == 2) "Trích dẫn đã lưu" else "Bài viết Trang chủ",
                sourceEn = if (post.spaceId == 2) "Saved Quote" else "Home Post",
                title = title,
                rawBody = body,
                daysAgo = daysAgo,
                priorityBoost = if (post.spaceId == 2) 2 else 0
            )
        }

        val best = candidates.minWithOrNull(
            compareBy<Candidate> { if (it.milestoneDelta <= 1L) 0 else 1 }
                .thenBy { it.milestoneDelta }
                .thenByDescending { it.priorityBoost }
                .thenByDescending { it.knowledge.excerpt.length }
        )
        return best?.knowledge
    }

    fun computeFreshStartPrompt(
        today: LocalDate = LocalDate.now(),
        currentHour: Int = 12,
        hasJournalToday: Boolean = false,
        dismissedIds: Set<String> = emptySet()
    ): FreshStartPrompt? {
        val candidate = when {
            today.dayOfWeek == DayOfWeek.SUNDAY && currentHour >= 18 -> FreshStartPrompt(
                id = "weekly_$today",
                badgeVi = "Tổng kết Chủ nhật",
                badgeEn = "Sunday Wrap-up",
                titleVi = "Nhìn lại 7 ngày vừa qua chỉ trong 30 giây?",
                titleEn = "Review your past 7 days in 30 seconds?",
                ctaVi = "Xem Tổng kết",
                ctaEn = "View Wrapped",
                action = FreshStartAction.OPEN_WEEKLY_WRAPPED
            )
            currentHour in 20..23 && !hasJournalToday -> FreshStartPrompt(
                id = "evening_$today",
                badgeVi = "Khép Ngày 60s",
                badgeEn = "Evening Closure",
                titleVi = "Đóng nhẹ ngày hôm nay để ngủ ngon hơn?",
                titleEn = "Close today gently before winding down?",
                ctaVi = "Khép ngày",
                ctaEn = "Close day",
                action = FreshStartAction.OPEN_EVENING_CLOSURE
            )
            (today.dayOfWeek == DayOfWeek.MONDAY || today.dayOfMonth == 1) && currentHour in 5..11 -> FreshStartPrompt(
                id = "fresh_$today",
                badgeVi = "Khởi đầu mới",
                badgeEn = "Fresh Start",
                titleVi = if (today.dayOfMonth == 1) {
                    "Ngày đầu tháng mới — chốt 1 mục tiêu quan trọng nhất?"
                } else {
                    "Thứ Hai tươi mới — chọn 1 trọng tâm cho tuần này?"
                },
                titleEn = if (today.dayOfMonth == 1) {
                    "New month — pick your single top goal?"
                } else {
                    "Fresh Monday — choose 1 key focus for the week?"
                },
                ctaVi = "Chọn mục tiêu",
                ctaEn = "Set goal",
                action = FreshStartAction.OPEN_GOALS
            )
            else -> null
        }
        return candidate?.takeIf { it.id !in dismissedIds }
    }

    fun buildDynamicGoPrompts(
        tasks: List<TaskEntity>,
        habits: List<HabitEntity>,
        habitRecords: List<HabitRecordEntity>,
        journals: List<DailyJournalEntity>,
        today: LocalDate = LocalDate.now(),
        currentHour: Int = 12,
        isEnglish: Boolean = false,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<String> {
        val todayKey = today.toString()
        val startOfTodayMs = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val openTasks = tasks.filter { it.status != TaskStatus.DONE.name && it.status != TaskStatus.FAILED.name }
        val overdueTasks = openTasks.filter { (it.dueDate ?: Long.MAX_VALUE) < startOfTodayMs }
        val scheduledHabits = habits.filter { today.dayOfWeek.value in it.scheduledDaysSet() }
        val doneHabitIds = habitRecords.filter { it.dateKey == todayKey && it.completed }.map { it.habitId }.toSet()
        val pendingHabits = scheduledHabits.filter { it.id !in doneHabitIds }
        val hasJournalToday = journals.any { it.dateKey == todayKey }

        val prompts = mutableListOf<String>()
        if (overdueTasks.isNotEmpty()) {
            val top = overdueTasks.first().title.take(26)
            prompts += if (isEnglish) "Tackle overdue task \"$top\" first" else "Xử lý việc quá hạn \"$top\" ngay"
        } else if (openTasks.isNotEmpty()) {
            prompts += if (isEnglish) "Pick my top 1 task today" else "Chọn 1 việc quan trọng nhất hôm nay"
        }

        if (pendingHabits.isNotEmpty()) {
            val habitTitle = pendingHabits.first().title.take(24)
            prompts += if (isEnglish) "25m focus & check off \"$habitTitle\"" else "Tập trung 25p & tích \"$habitTitle\""
        }

        if (currentHour >= 19 && !hasJournalToday) {
            prompts += if (isEnglish) "Help me reflect on today" else "Tổng kết nhanh ngày hôm nay cùng tôi"
        } else if (currentHour < 12) {
            prompts += if (isEnglish) "Plan a realistic schedule today" else "Lập lịch nhẹ nhàng cho hôm nay"
        }

        val fallbacks = if (isEnglish) {
            listOf(
                "Create a 25m Deep Work task",
                "Track a quick expense",
                "Review my weekly progress"
            )
        } else {
            listOf(
                "Tạo mục tiêu tuần thực tế",
                "Ghi nhanh 1 khoản chi hôm nay",
                "Gợi ý bước tiếp theo cho tôi"
            )
        }
        fallbacks.forEach { fb ->
            if (prompts.size < 3 && fb !in prompts) prompts += fb
        }
        return prompts.take(3)
    }

    fun parseHabitAnchor(description: String): Pair<String?, String> {
        val trimmed = description.trim()
        if (trimmed.isEmpty()) return null to ""
        val matchedPrefix = listOf("Neo:", "Anchor:").firstOrNull { trimmed.startsWith(it, ignoreCase = true) }
            ?: return null to trimmed
        val afterPrefix = trimmed.substring(matchedPrefix.length).trim()
        val sepIdx = afterPrefix.indexOf("·")
        return if (sepIdx >= 0) {
            val anchor = afterPrefix.substring(0, sepIdx).trim().ifBlank { null }
            val note = afterPrefix.substring(sepIdx + 1).trim()
            anchor to note
        } else {
            afterPrefix.ifBlank { null } to ""
        }
    }

    fun formatHabitWithAnchor(anchor: String?, note: String): String {
        val cleanAnchor = anchor?.trim().orEmpty()
        val cleanNote = note.trim()
        return when {
            cleanAnchor.isNotEmpty() && cleanNote.isNotEmpty() -> "Neo: $cleanAnchor · $cleanNote"
            cleanAnchor.isNotEmpty() -> "Neo: $cleanAnchor"
            else -> cleanNote
        }
    }

    private data class Quadruple(val a: String, val b: String, val c: String, val d: String)
}

package com.dayspace.app.domain.model

import com.dayspace.app.data.database.CalendarEventEntity
import com.dayspace.app.data.database.ExpenseEntity
import com.dayspace.app.data.database.FeedPostEntity
import com.dayspace.app.data.database.GoalEntity
import com.dayspace.app.data.database.HabitEntity
import com.dayspace.app.data.database.HabitRecordEntity
import com.dayspace.app.data.database.NoteEntity
import com.dayspace.app.data.database.TaskEntity
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

sealed interface GoActionProposal {
    data class CreateGoal(
        val title: String,
        val scope: GoalScope,
        val startDateMillis: Long,
        val endDateMillis: Long,
        val steps: List<String>
    ) : GoActionProposal

    data class CreateTask(
        val title: String,
        val priority: TaskPriority,
        val dueAtMillis: Long?
    ) : GoActionProposal

    data class CompleteTask(
        val taskId: Long,
        val taskTitle: String
    ) : GoActionProposal

    data class CreateHabit(
        val title: String,
        val chartScope: String = "WEEK"
    ) : GoActionProposal

    data class CheckHabitToday(
        val habitId: Long,
        val habitTitle: String
    ) : GoActionProposal

    data class CreateEvent(
        val title: String,
        val startMillis: Long,
        val endMillis: Long
    ) : GoActionProposal

    data class CreateExpense(
        val title: String,
        val amount: Double,
        val category: String
    ) : GoActionProposal

    data class CreateNote(
        val title: String,
        val content: String
    ) : GoActionProposal
}

data class GoChatMessage(
    val id: Long,
    val isUser: Boolean,
    val text: String,
    val timestampMillis: Long = System.currentTimeMillis(),
    val proposal: GoActionProposal? = null,
    val proposalApplied: Boolean = false,
    val quickReplies: List<String> = emptyList()
)

/**
 * Privacy-safe snapshot for Go:
 * Explicitly EXCLUDES DailyJournalEntity and NotebookEntry(JOURNAL) so private journal data is never read.
 */
data class GoContextSnapshot(
    val tasks: List<TaskEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
    val habits: List<HabitEntity> = emptyList(),
    val habitRecords: List<HabitRecordEntity> = emptyList(),
    val events: List<CalendarEventEntity> = emptyList(),
    val notes: List<NoteEntity> = emptyList(),
    val expenses: List<ExpenseEntity> = emptyList(),
    val home2Posts: List<FeedPostEntity> = emptyList(),
    val todayUsageMinutes: Int = 0
)

object GoAiEngine {

    fun buildGreeting(
        snapshot: GoContextSnapshot,
        now: LocalDateTime = LocalDateTime.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): GoChatMessage {
        val hour = now.hour
        val today = now.toLocalDate()
        val pendingTasks = snapshot.tasks.count { it.status != TaskStatus.DONE.name }
        val activeGoals = snapshot.goals.count { it.status != TaskStatus.DONE.name && it.progressPercent < 100 }
        val doneHabits = snapshot.habitRecords.count { it.dateKey == today.toString() && it.completed }
        val totalHabits = snapshot.habits.size

        val timeNote = when (hour) {
            in 0..4 -> "🌙 Đã khuya rồi cậu chủ (giờ ngủ thường là 2h đêm), tôi giữ mọi thứ thật gọn để cậu chủ nghỉ ngơi nhé."
            in 5..8 -> "☀️ Chào buổi sáng cậu chủ! Hôm nay cậu chủ có $pendingTasks việc đang chờ, $activeGoals mục tiêu đang chạy và $doneHabits/$totalHabits thói quen đã tích."
            in 9..11 -> "☕ Tầm 10h sáng thường hơi dễ mệt, cậu chủ cứ chọn 1 việc nhẹ trước rồi tôi lo phần nhắc việc nhé."
            in 12..17 -> "⚡ Chào buổi chiều cậu chủ! Hiện còn $pendingTasks việc và $activeGoals mục tiêu đang mở."
            in 18..20 -> "🌆 Gần tối rồi cậu chủ! Nếu muốn chuẩn bị nhẹ nhàng trước giờ vàng 22h, tôi đã sẵn sàng hỗ trợ."
            else -> "🔥 Đang vào khung giờ tập trung tốt nhất (22h) của cậu chủ rồi! Tôi sẵn sàng lên kế hoạch hoặc chốt việc cùng cậu chủ."
        }

        val weekendTip = if (today.dayOfWeek == DayOfWeek.SATURDAY || today.dayOfWeek == DayOfWeek.SUNDAY) {
            "\n💡 Cuối tuần rồi — rất hợp để cậu chủ dành thời gian nghiên cứu ý tưởng khởi nghiệp mới đấy!"
        } else ""

        return GoChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = "Tôi là **Go**, trợ lý riêng của cậu chủ đây 👋\n$timeNote$weekendTip\n\nCậu chủ muốn hỏi việc hôm nay, xem mục tiêu, hay tạo kế hoạch mới nào?",
            quickReplies = listOf(
                "Hôm nay tôi phải làm gì?",
                "Mục tiêu hôm nay của tôi là gì?",
                "Tạo mục tiêu học tập cho tuần tới",
                "Tổng kết hôm nay"
            )
        )
    }

    fun respond(
        rawQuery: String,
        snapshot: GoContextSnapshot,
        now: LocalDateTime = LocalDateTime.now(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): GoChatMessage {
        val query = rawQuery.trim()
        val lower = query.lowercase()
        val today = now.toLocalDate()
        val todayKey = today.toString()

        // 0. Hard privacy boundary: NEVER read or access Journal
        if (containsAny(lower, "nhật ký", "nhat ky", "journal", "quyển vở nhật ký")) {
            return reply(
                "🔒 Để bảo vệ quyền riêng tư tuyệt đối cho cậu chủ, tôi **không được phép đọc hay truy cập Quyển vở Nhật ký và Nhật ký ngày** (ngay cả khi đã mở khóa PIN 4 số).\n\nCậu chủ có thể tự mở Nhật ký ở tab **Không gian**, còn tôi sẽ hỗ trợ cậu chủ hết mình với Việc làm, Mục tiêu, Thói quen, Lịch, Ghi chú và Chi tiêu nhé!",
                quickReplies = listOf("Hôm nay tôi phải làm gì?", "Mục tiêu hôm nay của tôi là gì?")
            )
        }

        // 1. Procrastination / Boredom / Motivation
        if (containsAny(lower, "chán", "nản", "lười", "mệt", "không muốn làm", "trì hoãn", "động lực", "câu nói hay")) {
            return handleMotivationAndAntiProcrastination(snapshot, now)
        }

        // 2. Startup / CS idea
        if (containsAny(lower, "khởi nghiệp", "startup", "ý tưởng", "khoa học máy tính") && !containsAny(lower, "tạo mục tiêu", "lập mục tiêu")) {
            return handleStartupAdvice(snapshot, now)
        }

        // 3. Create Goal (e.g. "Tôi muốn tạo mục tiêu học tập cho tuần tới")
        if (containsAny(lower, "tạo mục tiêu", "lập mục tiêu", "đặt mục tiêu", "thêm mục tiêu")) {
            return handleCreateGoalIntent(query, lower, today, zoneId)
        }

        // 4. Create Habit
        if (containsAny(lower, "tạo thói quen", "thêm thói quen", "xây dựng thói quen")) {
            return handleCreateHabitIntent(query, lower)
        }

        // 5. Check / Tick Habit today
        if (containsAny(lower, "tích thói quen", "xong thói quen", "hoàn thành thói quen")) {
            return handleCheckHabitIntent(lower, snapshot, todayKey)
        }

        // 6. Complete Task
        if (containsAny(lower, "đánh dấu xong", "hoàn thành việc", "xong việc")) {
            return handleCompleteTaskIntent(lower, snapshot)
        }

        // 7. Create Task
        if (containsAny(lower, "thêm việc", "tạo việc", "cần làm:", "nhắc tôi làm")) {
            return handleCreateTaskIntent(query, lower, now, zoneId)
        }

        // 8. Create Event / Schedule
        if (containsAny(lower, "đặt lịch", "tạo lịch", "thêm sự kiện", "lịch hẹn")) {
            return handleCreateEventIntent(query, lower, now, zoneId)
        }

        // 9. Quick Expense entry
        if (containsAny(lower, "vừa ăn", "vừa mua", "chi tiêu:", "tiêu hết", "trả tiền") && extractAmount(lower) != null) {
            return handleCreateExpenseIntent(query, lower)
        }

        // 10. Quick Note
        if (containsAny(lower, "ghi chú lại", "lưu ghi chú", "note lại")) {
            return handleCreateNoteIntent(query)
        }

        // 11. Query Expenses (only when user explicitly asks)
        if (containsAny(lower, "chi tiêu", "tiêu bao nhiêu", "tài chính", "thu chi", "tiền")) {
            return handleExpensesQuery(snapshot, today, zoneId)
        }

        // 12. Query Goals ("Mục tiêu hôm nay của tôi là gì?")
        if (containsAny(lower, "mục tiêu")) {
            return handleGoalsQuery(snapshot, today, zoneId)
        }

        // 13. Query Calendar ("Hôm nay có lịch gì?", "Tuần tới có gì?", "Rảnh lúc nào?")
        if (containsAny(lower, "lịch", "sự kiện", "rảnh", "tuần sau", "tuần tới")) {
            return handleScheduleQuery(lower, snapshot, today, zoneId)
        }

        // 14. Query Notes
        if (containsAny(lower, "ghi chú", "tìm ghi chú")) {
            return handleNotesQuery(lower, snapshot)
        }

        // 15. Daily Summary / "Tổng kết hôm nay"
        if (containsAny(lower, "tổng kết", "hôm nay đã làm gì", "báo cáo ngày")) {
            return handleEveningSummary(snapshot, now, zoneId)
        }

        // 16. What should I do today / now? ("Hôm nay tôi phải làm gì?")
        if (containsAny(lower, "làm gì", "việc hôm nay", "hôm nay", "bây giờ", "kế hoạch", "công việc")) {
            return handleTodayTasksAndPlan(snapshot, now, zoneId)
        }

        // Default helpful fallback
        return reply(
            "Tôi chưa bắt trọn ý này của cậu chủ 😅 Nhưng tôi có thể giúp cậu chủ ngay các việc sau:\n" +
                "• **Xem việc & lịch**: *\"Hôm nay tôi phải làm gì?\"*, *\"Lịch tuần tới có gì?\"*\n" +
                "• **Xem & tạo mục tiêu**: *\"Mục tiêu hôm nay là gì?\"*, *\"Tạo mục tiêu học tập cho tuần tới\"*\n" +
                "• **Tạo nhanh**: *\"Thêm việc ôn thuật toán\"*, *\"Vừa ăn sáng 35k\"*, *\"Ghi chú lại: ...\"*\n" +
                "• **Vượt trì hoãn**: *\"Tôi đang hơi nản\"*",
            quickReplies = listOf(
                "Hôm nay tôi phải làm gì?",
                "Mục tiêu hôm nay của tôi là gì?",
                "Tạo mục tiêu học tập cho tuần tới",
                "Tôi đang hơi nản"
            )
        )
    }

    private fun handleTodayTasksAndPlan(
        snapshot: GoContextSnapshot,
        now: LocalDateTime,
        zoneId: ZoneId
    ): GoChatMessage {
        val today = now.toLocalDate()
        val todayKey = today.toString()
        val todayStart = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val todayEnd = today.plusDays(1).atStartOfDay(zoneId).toInstant().toEpochMilli()

        val pendingTasks = snapshot.tasks.filter { it.status != TaskStatus.DONE.name }
        val overdueTasks = pendingTasks.filter { it.dueDate != null && it.dueDate < todayStart }
        val dueTodayOrOpen = pendingTasks
            .filter { it.dueDate == null || it.dueDate >= todayStart }
            .sortedWith(
                compareBy<TaskEntity> { it.dueDate ?: Long.MAX_VALUE }
                    .thenBy { priorityRank(it.priority) }
            )

        val doneHabitIds = snapshot.habitRecords.filter { it.dateKey == todayKey && it.completed }.map { it.habitId }.toSet()
        val pendingHabits = snapshot.habits.filter { it.id !in doneHabitIds }

        val todayEvents = snapshot.events
            .filter { it.startMillis in todayStart until todayEnd }
            .sortedBy { it.startMillis }

        val sb = StringBuilder()
        val hour = now.hour

        // Time-of-day coaching tailored to Cậu chủ's rhythm
        when (hour) {
            in 9..11 -> sb.append("☕ Tầm 10h sáng cậu chủ hay dễ mệt — tôi chọn sẵn việc nhẹ để cậu chủ khởi động trước nhé:\n\n")
            in 21..21 -> sb.append("🌙 Đã 21h rồi, cậu chủ ưu tiên xử lý nhẹ nhàng hoặc đọc tài liệu thư giãn thôi nhé:\n\n")
            in 22..23 -> sb.append("🔥 Đang là **khung giờ vàng 22h** của cậu chủ! Rất hợp để giải quyết việc cần tập trung cao:\n\n")
            in 0..4 -> sb.append("😴 Đã quá khuya (sau 2h là giờ ngủ của cậu chủ rồi). Xem nhanh rồi nghỉ sớm nhé:\n\n")
            else -> sb.append("📋 Đây là những việc cậu chủ cần chú ý hôm nay:\n\n")
        }

        if (todayEvents.isNotEmpty()) {
            sb.append("📅 **Sự kiện hôm nay**:\n")
            todayEvents.take(3).forEach { ev ->
                val t = Instant.ofEpochMilli(ev.startMillis).atZone(zoneId).toLocalTime()
                    .format(DateTimeFormatter.ofPattern("HH:mm"))
                sb.append("• `$t` — ${ev.title}\n")
            }
            sb.append("\n")
        }

        if (overdueTasks.isNotEmpty()) {
            sb.append("⏰ **Việc quá hạn cần gỡ trước (${overdueTasks.size})**:\n")
            overdueTasks.take(3).forEach { t -> sb.append("• ${t.title}\n") }
            sb.append("\n")
        }

        if (dueTodayOrOpen.isNotEmpty()) {
            val showCount = if (hour in 21..23 || hour in 9..11) 3 else 5
            sb.append("✅ **Việc ưu tiên theo hạn chót**:\n")
            dueTodayOrOpen.take(showCount).forEachIndexed { idx, t ->
                val dueStr = t.dueDate?.let {
                    val d = Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate()
                    if (d == today) " · Hạn hôm nay" else " · Hạn ${d.dayOfMonth}/${d.monthValue}"
                } ?: ""
                sb.append("${idx + 1}. ${t.title}$dueStr\n")
            }
        } else if (overdueTasks.isEmpty()) {
            sb.append("🎉 Cậu chủ đã xử lý sạch việc cần làm rồi!\n")
        }

        if (pendingHabits.isNotEmpty()) {
            sb.append("\n🌱 **Thói quen chưa tích hôm nay**: ${pendingHabits.joinToString(", ") { it.title }}")
        }

        if (snapshot.todayUsageMinutes >= 240) {
            sb.append("\n\n📱 *Nhắc nhẹ*: Hôm nay cậu chủ đã dùng máy ${snapshot.todayUsageMinutes / 60}g ${snapshot.todayUsageMinutes % 60}p rồi, nhớ cho mắt nghỉ 5 phút nhé!")
        }

        return reply(
            sb.toString().trim(),
            quickReplies = listOf("Mục tiêu hôm nay của tôi là gì?", "Tôi đang hơi nản", "Tổng kết hôm nay")
        )
    }

    private fun handleGoalsQuery(
        snapshot: GoContextSnapshot,
        today: LocalDate,
        zoneId: ZoneId
    ): GoChatMessage {
        val active = snapshot.goals.filter { it.status != TaskStatus.DONE.name && it.progressPercent < 100 }
        if (active.isEmpty()) {
            return reply(
                "🎯 Hiện tại cậu chủ chưa có mục tiêu nào đang mở.\n\nCậu chủ có muốn tôi tạo luôn một **Mục tiêu học tập / khởi nghiệp cho tuần tới** không?",
                quickReplies = listOf("Tạo mục tiêu học tập cho tuần tới", "Tạo mục tiêu khởi nghiệp tháng này")
            )
        }

        val sb = StringBuilder("🎯 **Các mục tiêu đang chạy của cậu chủ (${active.size})**:\n\n")
        active.take(5).forEach { g ->
            val scopeLabel = when (g.scope) {
                GoalScope.DAILY.name -> "Ngày"
                GoalScope.WEEKLY.name -> "Tuần"
                GoalScope.MONTHLY.name -> "Tháng"
                else -> "Năm"
            }
            val dueNote = g.endDate?.let { endMs ->
                val endLocal = Instant.ofEpochMilli(endMs).atZone(zoneId).toLocalDate()
                val daysLeft = java.time.temporal.ChronoUnit.DAYS.between(today, endLocal)
                when {
                    daysLeft < 0 -> " ⚠️ Quá hạn ${-daysLeft} ngày"
                    daysLeft <= 2 && g.progressPercent < 50 -> " ⚡ Sắp đến hạn (${daysLeft} ngày) mà tiến độ mới ${g.progressPercent}%!"
                    else -> " · Còn $daysLeft ngày"
                }
            } ?: ""
            sb.append("• **${g.title}** ($scopeLabel · **${g.progressPercent}%**)$dueNote\n")
        }
        sb.append("\n💡 *Mẹo khởi nghiệp*: Chỉ cần nhích thêm 1 bước nhỏ hôm nay là cậu chủ đã tiến gần mục tiêu hơn rồi!")
        return reply(
            sb.toString().trim(),
            quickReplies = listOf("Tạo mục tiêu học tập cho tuần tới", "Hôm nay tôi phải làm gì?")
        )
    }

    private fun handleCreateGoalIntent(
        query: String,
        lower: String,
        today: LocalDate,
        zoneId: ZoneId
    ): GoChatMessage {
        val scope = when {
            containsAny(lower, "tuần tới", "tuần sau", "tuần này", "tuần") -> GoalScope.WEEKLY
            containsAny(lower, "tháng") -> GoalScope.MONTHLY
            containsAny(lower, "năm") -> GoalScope.YEARLY
            containsAny(lower, "hôm nay", "ngày") -> GoalScope.DAILY
            else -> GoalScope.WEEKLY
        }

        val (startDate, endDate) = when (scope) {
            GoalScope.DAILY -> today to today
            GoalScope.WEEKLY -> {
                val nextMon = if (containsAny(lower, "tuần tới", "tuần sau")) {
                    today.with(TemporalAdjusters.next(DayOfWeek.MONDAY))
                } else {
                    today
                }
                nextMon to nextMon.plusDays(6)
            }
            GoalScope.MONTHLY -> today to today.withDayOfMonth(today.lengthOfMonth())
            else -> today to LocalDate.of(today.year, 12, 31)
        }

        val cleanedTitle = query
            .replace(Regex("(?i)(tôi muốn|hãy|giúp tôi|tạo mục tiêu|lập mục tiêu|đặt mục tiêu|thêm mục tiêu|cho tuần tới|tuần tới|tuần sau|tuần này|tháng này|hôm nay)"), "")
            .trim()
            .replaceFirstChar { it.uppercase() }
            .ifBlank {
                if (containsAny(lower, "khởi nghiệp", "startup")) "Nghiên cứu ý tưởng khởi nghiệp"
                else "Mục tiêu học tập Khoa học máy tính"
            }

        val steps = when {
            containsAny(lower, "khởi nghiệp", "startup", "ý tưởng") -> listOf(
                "Chọn 1 vấn đề thực tế xung quanh sinh viên/người dùng",
                "Phỏng vấn nhanh 3–5 người hoặc khảo sát nhu cầu",
                "Phác thảo bản thử nghiệm (MVP) đơn giản nhất",
                "Đánh giá kết quả vào cuối tuần"
            )
            containsAny(lower, "tiếng anh", "english", "ielts") -> listOf(
                "Học 15 từ vựng chuyên ngành CS mỗi ngày",
                "Nghe 15 phút video/podcast công nghệ",
                "Thực hành đọc 1 tài liệu kỹ thuật bằng tiếng Anh"
            )
            else -> listOf(
                "Xác định 1 chủ đề trọng tâm cần nắm vững",
                "Dành khung giờ vàng 22h để học sâu & thực hành code",
                "Làm 1 bài tập hoặc mini-project kiểm chứng kiến thức",
                "Tổng kết lại những điểm còn vướng vào cuối tuần"
            )
        }

        val startMs = startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMs = endDate.atTime(23, 59).atZone(zoneId).toInstant().toEpochMilli()

        return GoChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = "✨ Tuyệt vời cậu chủ! Tôi đã thiết kế sẵn thẻ mục tiêu kèm các bước thực hiện và gắn ngày hiển thị lên Lịch tháng. Cậu chủ xem qua rồi bấm **Lưu** nhé:",
            proposal = GoActionProposal.CreateGoal(
                title = cleanedTitle,
                scope = scope,
                startDateMillis = startMs,
                endDateMillis = endMs,
                steps = steps
            ),
            quickReplies = listOf("Hôm nay tôi phải làm gì?", "Tạo thói quen hỗ trợ mục tiêu này")
        )
    }

    private fun handleCreateHabitIntent(query: String, lower: String): GoChatMessage {
        val title = query
            .replace(Regex("(?i)(tôi muốn|hãy|tạo thói quen|thêm thói quen|xây dựng thói quen)"), "")
            .trim()
            .replaceFirstChar { it.uppercase() }
            .ifBlank { "Đọc tài liệu & nghiên cứu ý tưởng 20 phút" }
        val chartScope = when {
            containsAny(lower, "năm") -> "YEAR"
            containsAny(lower, "tháng") -> "MONTH"
            else -> "WEEK"
        }
        return GoChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = "🌱 Tôi đã chuẩn bị sẵn thói quen mới cho cậu chủ. Bấm **Lưu** để thêm vào danh sách nhé:",
            proposal = GoActionProposal.CreateHabit(title = title, chartScope = chartScope)
        )
    }

    private fun handleCheckHabitIntent(lower: String, snapshot: GoContextSnapshot, todayKey: String): GoChatMessage {
        val doneIds = snapshot.habitRecords.filter { it.dateKey == todayKey && it.completed }.map { it.habitId }.toSet()
        val match = snapshot.habits.firstOrNull { it.id !in doneIds && lower.contains(it.title.lowercase()) }
            ?: snapshot.habits.firstOrNull { it.id !in doneIds }
            ?: return reply("🎉 Tất cả thói quen hôm nay của cậu chủ đều đã được tích xong rồi!")

        return GoChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = "👏 Quá đỉnh cậu chủ! Bấm xác nhận bên dưới để tôi tích hoàn thành **${match.title}** cho hôm nay nhé:",
            proposal = GoActionProposal.CheckHabitToday(habitId = match.id, habitTitle = match.title)
        )
    }

    private fun handleCompleteTaskIntent(lower: String, snapshot: GoContextSnapshot): GoChatMessage {
        val pending = snapshot.tasks.filter { it.status != TaskStatus.DONE.name }
        val match = pending.firstOrNull { lower.contains(it.title.lowercase()) }
            ?: pending.firstOrNull()
            ?: return reply("🎉 Hiện cậu chủ không còn việc nào đang dang dở cả!")

        return GoChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = "🏆 Chúc mừng cậu chủ đã xong thêm 1 việc! Xác nhận đánh dấu hoàn thành **${match.title}** nhé (+1 điểm thưởng tinh thần!):",
            proposal = GoActionProposal.CompleteTask(taskId = match.id, taskTitle = match.title)
        )
    }

    private fun handleCreateTaskIntent(
        query: String,
        lower: String,
        now: LocalDateTime,
        zoneId: ZoneId
    ): GoChatMessage {
        val title = query
            .replace(Regex("(?i)(hãy|giúp tôi|thêm việc|tạo việc|cần làm:|nhắc tôi làm)"), "")
            .trim()
            .replaceFirstChar { it.uppercase() }
            .ifBlank { "Việc cần làm mới" }
        val dueDate = if (containsAny(lower, "ngày mai", "mai")) now.toLocalDate().plusDays(1) else now.toLocalDate()
        val dueMs = dueDate.atTime(22, 0).atZone(zoneId).toInstant().toEpochMilli()
        val priority = if (containsAny(lower, "gấp", "quan trọng", "cao")) TaskPriority.HIGH else TaskPriority.MEDIUM
        return GoChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = "📝 Tôi đã soạn sẵn đầu việc mới cho cậu chủ, bấm **Lưu** để thêm vào danh sách nhé:",
            proposal = GoActionProposal.CreateTask(title = title, priority = priority, dueAtMillis = dueMs)
        )
    }

    private fun handleCreateEventIntent(
        query: String,
        lower: String,
        now: LocalDateTime,
        zoneId: ZoneId
    ): GoChatMessage {
        val hourMatch = Regex("(\\d{1,2})\\s*(?:h|giờ|:)(\\d{0,2})").find(lower)
        val hour = hourMatch?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 23) ?: 9
        val min = hourMatch?.groupValues?.getOrNull(2)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
        val date = if (containsAny(lower, "ngày mai", "mai")) now.toLocalDate().plusDays(1) else now.toLocalDate()
        val startMs = date.atTime(hour, min).atZone(zoneId).toInstant().toEpochMilli()
        val endMs = startMs + 60 * 60_000L
        val title = query
            .replace(Regex("(?i)(đặt lịch|tạo lịch|thêm sự kiện|lịch hẹn|ngày mai|hôm nay|lúc|\\d{1,2}\\s*(?:h|giờ|:)\\d{0,2})"), "")
            .trim()
            .replaceFirstChar { it.uppercase() }
            .ifBlank { "Sự kiện mới" }
        return GoChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = "📅 Tôi đã lên lịch dự kiến (${"%02d:%02d".format(hour, min)} ngày ${date.dayOfMonth}/${date.monthValue}). Bấm **Lưu** để ghi vào Lịch nhé:",
            proposal = GoActionProposal.CreateEvent(title = title, startMillis = startMs, endMillis = endMs)
        )
    }

    private fun handleCreateExpenseIntent(query: String, lower: String): GoChatMessage {
        val amount = extractAmount(lower) ?: 0.0
        val category = when {
            containsAny(lower, "ăn", "cơm", "phở", "bún", "uống", "cà phê", "trà") -> "Ăn uống"
            containsAny(lower, "xe", "xăng", "grab", "bus") -> "Di chuyển"
            containsAny(lower, "sách", "khóa học", "học") -> "Học tập"
            else -> "Khác"
        }
        val cleanTitle = query.replaceFirstChar { it.uppercase() }
        return GoChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = "💸 Tôi nhận diện khoản chi **${formatMoney(amount)}** ($category). Bấm **Lưu** để ghi vào Sổ chi tiêu nhé:",
            proposal = GoActionProposal.CreateExpense(title = cleanTitle, amount = amount, category = category)
        )
    }

    private fun handleCreateNoteIntent(query: String): GoChatMessage {
        val content = query
            .replace(Regex("(?i)(ghi chú lại:?|lưu ghi chú:?|note lại:?)"), "")
            .trim()
            .ifBlank { query }
        val title = content.lines().firstOrNull()?.take(40).orEmpty().ifBlank { "Ghi chú từ Go" }
        return GoChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = "🗒️ Tôi đã chuẩn bị sẵn ghi chú cho cậu chủ. Bấm **Lưu** để cất vào mục Ghi chú nhé:",
            proposal = GoActionProposal.CreateNote(title = title, content = content)
        )
    }

    private fun handleExpensesQuery(snapshot: GoContextSnapshot, today: LocalDate, zoneId: ZoneId): GoChatMessage {
        val monthStart = today.withDayOfMonth(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val monthExpenses = snapshot.expenses.filter { it.dateMillis >= monthStart && !it.isIncome }
        val total = monthExpenses.sumOf { it.amount }
        val topCategory = monthExpenses.groupBy { it.category }.maxByOrNull { it.value.sumOf { e -> e.amount } }
        val topNote = topCategory?.let { "\n• Khoản chi nhiều nhất: **${it.key}** (${formatMoney(it.value.sumOf { e -> e.amount })})" } ?: ""
        return reply(
            "💰 Tháng ${today.monthValue} này cậu chủ đã chi tổng cộng **${formatMoney(total)}** (${monthExpenses.size} giao dịch).$topNote\n\nCậu chủ có thể nhắn nhanh kiểu *\"Vừa ăn sáng 35k\"* để tôi ghi giúp nhé!"
        )
    }

    private fun handleScheduleQuery(
        lower: String,
        snapshot: GoContextSnapshot,
        today: LocalDate,
        zoneId: ZoneId
    ): GoChatMessage {
        val daysAhead = if (containsAny(lower, "tuần")) 7L else 1L
        val startMs = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMs = today.plusDays(daysAhead).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val upcoming = snapshot.events.filter { it.startMillis in startMs until endMs }.sortedBy { it.startMillis }
        if (upcoming.isEmpty()) {
            return reply("📅 Trong ${if (daysAhead == 7L) "7 ngày tới" else "hôm nay"} cậu chủ chưa có lịch hẹn nào — khá thoáng để tập trung học và nghiên cứu ý tưởng đấy!")
        }
        val sb = StringBuilder("📅 **Lịch sắp tới của cậu chủ**:\n\n")
        upcoming.take(6).forEach { ev ->
            val dt = Instant.ofEpochMilli(ev.startMillis).atZone(zoneId).toLocalDateTime()
            sb.append("• `${dt.dayOfMonth}/${dt.monthValue} ${"%02d:%02d".format(dt.hour, dt.minute)}` — ${ev.title}\n")
        }
        return reply(sb.toString().trim())
    }

    private fun handleNotesQuery(lower: String, snapshot: GoContextSnapshot): GoChatMessage {
        val activeNotes = snapshot.notes.filter { !it.isTrashed }
        if (activeNotes.isEmpty()) {
            return reply("🗒️ Cậu chủ chưa có ghi chú nào. Cứ nhắn *\"Ghi chú lại: ...\"* là tôi lưu giúp ngay!")
        }
        val starred = activeNotes.filter { it.isStarred }
        val list = if (starred.isNotEmpty() && !lower.contains("tất cả")) starred else activeNotes
        val sb = StringBuilder("🗒️ **Ghi chú gần đây của cậu chủ**:\n\n")
        list.take(4).forEach { n ->
            sb.append("• **${n.title}**: ${n.content.take(70).replace('\n', ' ')}\n")
        }
        return reply(sb.toString().trim())
    }

    private fun handleEveningSummary(snapshot: GoContextSnapshot, now: LocalDateTime, zoneId: ZoneId): GoChatMessage {
        val today = now.toLocalDate()
        val todayKey = today.toString()
        val todayStart = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val doneToday = snapshot.tasks.count { it.status == TaskStatus.DONE.name && it.updatedAt >= todayStart }
        val pendingCount = snapshot.tasks.count { it.status != TaskStatus.DONE.name }
        val doneHabits = snapshot.habitRecords.count { it.dateKey == todayKey && it.completed }

        val quote = pickQuote(snapshot)
        return reply(
            "📊 **Tổng kết nhanh ngày ${today.dayOfMonth}/${today.monthValue} của cậu chủ**:\n" +
                "• Đã hoàn thành: **$doneToday** việc (còn $pendingCount việc)\n" +
                "• Thói quen đã giữ hôm nay: **$doneHabits/${snapshot.habits.size}**\n\n" +
                "✨ *“${quote.text}”* — ${quote.author}\n\n" +
                "Cậu chủ làm tốt lắm! Nhớ nghỉ ngơi đúng giờ để mai giữ phong độ nhé 💪"
        )
    }

    private fun handleMotivationAndAntiProcrastination(snapshot: GoContextSnapshot, now: LocalDateTime): GoChatMessage {
        val pending = snapshot.tasks.filter { it.status != TaskStatus.DONE.name }
            .sortedBy { priorityRank(it.priority) }
            .firstOrNull()
        val quote = pickQuote(snapshot)
        val trick = if (pending != null) {
            "🧠 **Mẹo đánh lừa tâm lý cho cậu chủ**: Đừng nghĩ phải làm hết **“${pending.title}”**. Cậu chủ chỉ cần mở ra làm đúng **2 phút thôi** — hết 2 phút muốn dừng cũng được! Xong bước khởi động đó tự thưởng cho mình 1 ly nước ngon hoặc 5 phút nghỉ nhé 🎁"
        } else {
            "☕ Nếu đầu óc đang hơi quá tải, cậu chủ cứ cho phép mình nghỉ 10 phút hít thở sâu rồi quay lại với 1 bước siêu nhỏ nhé!"
        }
        return reply(
            "Tôi hiểu cảm giác đó mà cậu chủ 💙 Ai làm việc sáng tạo và học Khoa học máy tính cũng có lúc bị chững lại.\n\n$trick\n\n✨ *“${quote.text}”* — ${quote.author}",
            quickReplies = listOf("Hôm nay tôi phải làm gì?", "Tạo mục tiêu học tập cho tuần tới")
        )
    }

    private fun handleStartupAdvice(snapshot: GoContextSnapshot, now: LocalDateTime): GoChatMessage {
        val isWeekend = now.dayOfWeek == DayOfWeek.SATURDAY || now.dayOfWeek == DayOfWeek.SUNDAY
        val timing = if (isWeekend) {
            "Cuối tuần chính là giờ nghiên cứu ý tưởng của cậu chủ rồi! 🔥"
        } else {
            "Với nền tảng Khoa học máy tính, cậu chủ có lợi thế cực lớn khi tự tay dựng được bản mẫu (MVP)!"
        }
        return reply(
            "🚀 $timing\n\n3 bước thực tế nhất để tìm hướng khởi nghiệp ngay từ bây giờ:\n" +
                "1. **Quan sát sự khó chịu hàng ngày**: Ghi lại 3 điều khiến cậu chủ hoặc bạn bè thấy phiền nhất tuần này.\n" +
                "2. **Giải bài toán nhỏ cho 10 người trước**: Đừng vội làm app quá to, hãy làm công cụ nhỏ giải đúng 1 nỗi đau.\n" +
                "3. **Tận dụng khung giờ 22h**: Mỗi tối thử phác thảo 1 ý tưởng vào mục Ghi chú.\n\nCậu chủ có muốn tôi tạo luôn mục tiêu nghiên cứu ý tưởng cho tuần tới không?",
            quickReplies = listOf("Tạo mục tiêu khởi nghiệp cho tuần tới", "Ghi chú lại: Ý tưởng sản phẩm mới")
        )
    }

    private fun pickQuote(snapshot: GoContextSnapshot): MotivationalQuote {
        val home2 = snapshot.home2Posts.filter { it.content.isNotBlank() }
        val seed = (System.currentTimeMillis() / 1000L).toInt()
        if (home2.isNotEmpty() && seed % 2 == 0) {
            val raw = home2[seed.mod(home2.size)].content
            val parts = raw.split("—")
            return MotivationalQuote(
                text = parts.first().trim().trim('“', '”', '"'),
                author = parts.getOrNull(1)?.trim().orEmpty().ifBlank { "Trang hai" }
            )
        }
        return MotivationalQuotes.quotes[seed.mod(MotivationalQuotes.quotes.size)]
    }

    private fun extractAmount(lower: String): Double? {
        val kMatch = Regex("(\\d+(?:[.,]\\d+)?)\\s*k\\b").find(lower)
        if (kMatch != null) {
            return kMatch.groupValues[1].replace(',', '.').toDoubleOrNull()?.times(1000.0)
        }
        val trMatch = Regex("(\\d+(?:[.,]\\d+)?)\\s*(?:tr|triệu)\\b").find(lower)
        if (trMatch != null) {
            return trMatch.groupValues[1].replace(',', '.').toDoubleOrNull()?.times(1_000_000.0)
        }
        val numMatch = Regex("(\\d{4,9})").find(lower)
        return numMatch?.groupValues?.getOrNull(1)?.toDoubleOrNull()
    }

    private fun formatMoney(amount: Double): String {
        val rounded = amount.toLong()
        return "%,dđ".format(rounded).replace(',', '.')
    }

    private fun priorityRank(priority: String): Int = when (priority) {
        TaskPriority.HIGH.name -> 0
        TaskPriority.MEDIUM.name -> 1
        else -> 2
    }

    private fun containsAny(text: String, vararg keywords: String): Boolean =
        keywords.any { text.contains(it) }

    private fun reply(text: String, quickReplies: List<String> = emptyList()) = GoChatMessage(
        id = System.currentTimeMillis(),
        isUser = false,
        text = text,
        quickReplies = quickReplies
    )
}

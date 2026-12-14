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

enum class GoNavigationTarget(val labelVi: String) {
    PLANS_GOALS("Mục tiêu"),
    PLANS_HABITS("Thói quen"),
    PLANS_CALENDAR("Lịch"),
    TASKS("Việc làm"),
    EXPENSES("Sổ chi tiêu"),
    NOTES("Ghi chú"),
    HOME_2("Trang hai"),
    SPACE("Không gian"),
    PHOTOS("Bộ sưu tập")
}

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
    val quickReplies: List<String> = emptyList(),
    val navigateTarget: GoNavigationTarget? = null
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
                "Gợi ý cơ hội khởi nghiệp hôm nay",
                "Đề xuất 3 việc nên làm ngay",
                "Hôm nay tôi phải làm gì?",
                "Mục tiêu hôm nay của tôi là gì?",
                "Tạo mục tiêu học tập cho tuần tới",
                "Tạo mục tiêu khởi nghiệp tuần tới",
                "Lịch tuần tới có gì?",
                "Tôi đang hơi nản"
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

        // 0b. Direct quick navigation commands ("Mở kế hoạch", "Đi tới chi tiêu", ...)
        if (containsAny(lower, "mở ", "đi tới ", "vào trang ", "sang trang ")) {
            val navTarget = when {
                containsAny(lower, "mục tiêu", "kế hoạch") -> GoNavigationTarget.PLANS_GOALS
                containsAny(lower, "thói quen") -> GoNavigationTarget.PLANS_HABITS
                containsAny(lower, "lịch", "sự kiện") -> GoNavigationTarget.PLANS_CALENDAR
                containsAny(lower, "việc làm", "nhiệm vụ", "công việc") -> GoNavigationTarget.TASKS
                containsAny(lower, "chi tiêu", "tài chính") -> GoNavigationTarget.EXPENSES
                containsAny(lower, "ghi chú") -> GoNavigationTarget.NOTES
                containsAny(lower, "trang hai", "trang 2") -> GoNavigationTarget.HOME_2
                containsAny(lower, "không gian") -> GoNavigationTarget.SPACE
                containsAny(lower, "bộ sưu tập", "ảnh") -> GoNavigationTarget.PHOTOS
                else -> null
            }
            if (navTarget != null) {
                return GoChatMessage(
                    id = System.currentTimeMillis(),
                    isUser = false,
                    text = "🧭 Cậu chủ chạm nút bên dưới để đi thẳng tới **${navTarget.labelVi}** nhé:",
                    navigateTarget = navTarget
                )
            }
        }

        // 1. Procrastination / Boredom / Motivation
        if (containsAny(lower, "chán", "nản", "lười", "mệt", "không muốn làm", "trì hoãn", "động lực", "câu nói hay")) {
            return handleMotivationAndAntiProcrastination(snapshot, now)
        }

        // 2. Opportunities & Proactive Ideas ("Cơ hội", "Gợi ý", "Đề xuất")
        if (containsAny(lower, "cơ hội", "đề xuất", "gợi ý", "khởi nghiệp", "startup", "ý tưởng", "khoa học máy tính") && !containsAny(lower, "tạo mục tiêu", "lập mục tiêu")) {
            return handleOpportunitiesAndStartup(snapshot, now, zoneId)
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

        var autoTaskProposal: GoActionProposal.CreateTask? = null
        val suggestedTasks = buildProactiveTaskSuggestions(now)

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
            if (dueTodayOrOpen.size <= 1) {
                sb.append("\n💡 **Go gợi ý thêm việc để tận dụng ngày hôm nay**:\n")
                suggestedTasks.forEach { s -> sb.append("• $s\n") }
                autoTaskProposal = GoActionProposal.CreateTask(
                    title = suggestedTasks.first(),
                    priority = TaskPriority.MEDIUM,
                    dueAtMillis = today.atTime(22, 0).atZone(zoneId).toInstant().toEpochMilli()
                )
            }
        } else if (overdueTasks.isEmpty()) {
            sb.append("🚀 Hiện danh sách việc đang trống — để không lãng phí thời gian, tôi đã **tự động chọn sẵn ${suggestedTasks.size} nhiệm vụ** hợp nhất với khung giờ này cho cậu chủ:\n\n")
            suggestedTasks.forEachIndexed { idx, s ->
                sb.append("${idx + 1}. $s\n")
            }
            sb.append("\n👇 Cậu chủ bấm **Lưu & Thực hiện** bên dưới để thêm ngay nhiệm vụ đầu tiên, hoặc chọn nhanh các gợi ý khác:")
            autoTaskProposal = GoActionProposal.CreateTask(
                title = suggestedTasks.first(),
                priority = TaskPriority.HIGH,
                dueAtMillis = today.atTime(22, 0).atZone(zoneId).toInstant().toEpochMilli()
            )
        }

        if (pendingHabits.isNotEmpty()) {
            sb.append("\n🌱 **Thói quen chưa tích hôm nay**: ${pendingHabits.joinToString(", ") { it.title }}")
        }

        if (snapshot.todayUsageMinutes >= 240) {
            sb.append("\n\n📱 *Nhắc nhẹ*: Hôm nay cậu chủ đã dùng máy ${snapshot.todayUsageMinutes / 60}g ${snapshot.todayUsageMinutes % 60}p rồi, nhớ cho mắt nghỉ 5 phút nhé!")
        }

        return GoChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = sb.toString().trim(),
            proposal = autoTaskProposal,
            navigateTarget = GoNavigationTarget.TASKS,
            quickReplies = listOf(
                "Thêm việc: ${suggestedTasks.getOrElse(1) { "Code 1 mini-project" }}",
                "Thêm việc: ${suggestedTasks.getOrElse(2) { "Đọc bài phân tích startup" }}",
                "Gợi ý cơ hội khởi nghiệp hôm nay",
                "Tạo mục tiêu học tập cho tuần tới"
            )
        )
    }

    private fun handleGoalsQuery(
        snapshot: GoContextSnapshot,
        today: LocalDate,
        zoneId: ZoneId
    ): GoChatMessage {
        val active = snapshot.goals.filter { it.status != TaskStatus.DONE.name && it.progressPercent < 100 }
        if (active.isEmpty()) {
            val startMs = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
            val endMs = today.plusDays(6).atTime(23, 59).atZone(zoneId).toInstant().toEpochMilli()
            return GoChatMessage(
                id = System.currentTimeMillis(),
                isUser = false,
                text = "🎯 Hiện cậu chủ chưa có mục tiêu nào đang mở. Để khởi động ngay, tôi gợi ý **3 hướng mục tiêu thực chiến nhất** cho cậu chủ:\n" +
                    "1. **Xây 1 sản phẩm nhỏ (MVP) giải quyết 1 vấn đề sinh viên** (7 ngày)\n" +
                    "2. **Nâng cấp thuật toán & tư duy hệ thống CS** (Tuần này)\n" +
                    "3. **Khảo sát 5 người dùng tiềm năng cho ý tưởng khởi nghiệp**\n\n" +
                    "👇 Tôi đã tạo sẵn mẫu mục tiêu đầu tiên, cậu chủ bấm **Lưu** là bắt đầu được ngay:",
                proposal = GoActionProposal.CreateGoal(
                    title = "Xây dựng MVP ý tưởng khởi nghiệp đầu tiên",
                    scope = GoalScope.WEEKLY,
                    startDateMillis = startMs,
                    endDateMillis = endMs,
                    steps = listOf(
                        "Chọn 1 vấn đề thực tế mà sinh viên/bạn bè hay gặp",
                        "Phác thảo giao diện & luồng chính trong 1 trang giấy",
                        "Code bản chạy thử đơn giản nhất vào khung giờ 22h",
                        "Cho 3 người dùng thử và ghi nhận góp ý"
                    )
                ),
                quickReplies = listOf(
                    "Tạo mục tiêu học tập cho tuần tới",
                    "Gợi ý cơ hội khởi nghiệp hôm nay",
                    "Đề xuất 3 việc nên làm ngay"
                )
            )
        }

        val sb = StringBuilder("🎯 **Các mục tiêu đang chạy của cậu chủ (${active.size})**:\n\n")
        active.take(5).forEach { g ->
            val scopeLabel = when (g.scope) {
                GoalScope.DAILY.name -> "Ngày"
                GoalScope.WEEKLY.name -> "Tuần"
                GoalScope.MONTHLY.name -> "Tháng"
                else -> "Dài hạn"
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
        sb.append("\n💡 *Gợi ý cơ hội*: Cậu chủ có thể tạo thêm mục tiêu tuần để tăng tốc hoặc xem thêm ý tưởng khởi nghiệp mới.")
        return GoChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = sb.toString().trim(),
            navigateTarget = GoNavigationTarget.PLANS_GOALS,
            quickReplies = listOf(
                "Tạo mục tiêu học tập cho tuần tới",
                "Gợi ý cơ hội khởi nghiệp hôm nay",
                "Hôm nay tôi phải làm gì?"
            )
        )
    }

    private fun buildProactiveTaskSuggestions(now: LocalDateTime): List<String> {
        val isWeekend = now.dayOfWeek == DayOfWeek.SATURDAY || now.dayOfWeek == DayOfWeek.SUNDAY
        return when {
            isWeekend -> listOf(
                "Ghi ra 3 vấn đề thực tế xung quanh để tìm ý tưởng khởi nghiệp",
                "Phác thảo 1 tính năng MVP nhỏ bằng giấy hoặc Ghi chú",
                "Đọc 1 case-study về cách sinh viên CS tạo sản phẩm đầu tay"
            )
            now.hour in 9..11 -> listOf(
                "Đọc nhanh 15 phút tài liệu Khoa học máy tính hoặc bài viết công nghệ",
                "Sắp xếp lại danh sách việc ưu tiên cho chiều & tối nay",
                "Xem lại 1 ghi chú ý tưởng cũ và bổ sung 1 góc nhìn mới"
            )
            now.hour in 21..21 -> listOf(
                "Đọc nhẹ 1 chương sách khởi nghiệp hoặc tư duy sản phẩm",
                "Chuẩn bị sẵn 1 đề bài code nhỏ cho giờ vàng 22h",
                "Kiểm tra lại lịch trình ngày mai trong 3 phút"
            )
            now.hour in 22..23 -> listOf(
                "Code sâu 45 phút cho mini-project hoặc bài tập thuật toán",
                "Viết bản nháp ý tưởng sản phẩm AI/App vào Quyển vở Ghi chú",
                "Giải 2 bài toán tư duy hoặc tối ưu 1 đoạn code"
            )
            else -> listOf(
                "Hoàn thành 1 bài học/code thực hành Khoa học máy tính (30 phút)",
                "Nghiên cứu 1 cơ hội Micro-SaaS hoặc tiện ích nhỏ cho sinh viên",
                "Ghi chú lại 1 ý tưởng cải tiến app/sản phẩm bạn vừa nghĩ ra"
            )
        }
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

    private fun handleOpportunitiesAndStartup(
        snapshot: GoContextSnapshot,
        now: LocalDateTime,
        zoneId: ZoneId
    ): GoChatMessage {
        val today = now.toLocalDate()
        val isWeekend = now.dayOfWeek == DayOfWeek.SATURDAY || now.dayOfWeek == DayOfWeek.SUNDAY
        val intro = if (isWeekend) {
            "Cuối tuần chính là giờ nghiên cứu ý tưởng của cậu chủ! 🔥"
        } else {
            "Với nền tảng Khoa học máy tính, cậu chủ có lợi thế lớn khi tự tay dựng được sản phẩm chạy thật (MVP)!"
        }
        val startMs = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMs = today.plusDays(6).atTime(23, 59).atZone(zoneId).toInstant().toEpochMilli()
        return GoChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = "🚀 $intro\n\n🌟 **5 Cơ hội & Hướng đi thực tế cho cậu chủ ngay lúc này**:\n" +
                "1. **Micro-Tool cho sinh viên**: Tiện ích nhắc lịch thi, chia nhóm, hoặc tóm tắt PDF học tập.\n" +
                "2. **Automation / AI Agent nhỏ**: Tự động hóa 1 việc lặp đi lặp lại cho chủ shop hoặc freelancer.\n" +
                "3. **Extension trình duyệt / Plugin**: Giải quyết 1 lỗi khó chịu khi học code hoặc đọc tài liệu.\n" +
                "4. **Cuộc thi Hackathon / Startup sinh viên**: Tham gia để tìm đồng đội và kiểm chứng ý tưởng nhanh.\n" +
                "5. **Dự án Open-source / Portfolio thực chiến**: Đẩy sản phẩm thật lên GitHub để tạo uy tín.\n\n" +
                "👇 Tôi tạo sẵn thẻ mục tiêu **Tìm & kiểm chứng 1 ý tưởng khởi nghiệp trong 7 ngày** cho cậu chủ bấm **Lưu** nhé:",
            proposal = GoActionProposal.CreateGoal(
                title = "Kiểm chứng 1 ý tưởng khởi nghiệp CS",
                scope = GoalScope.WEEKLY,
                startDateMillis = startMs,
                endDateMillis = endMs,
                steps = listOf(
                    "Liệt kê 3 vấn đề khó chịu nhất xung quanh sinh viên/người dùng",
                    "Chọn 1 vấn đề giải được bằng phần mềm/AI đơn giản",
                    "Hỏi ý kiến 5 người xem họ có sẵn sàng dùng thử không",
                    "Dựng bản thử nghiệm (MVP) đầu tiên vào khung giờ 22h"
                )
            ),
            quickReplies = listOf(
                "Đề xuất 3 việc nên làm ngay",
                "Thêm việc: Ghi ra 3 vấn đề thực tế để khởi nghiệp",
                "Tạo mục tiêu học tập cho tuần tới",
                "Ghi chú lại: Ý tưởng sản phẩm mới"
            )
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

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
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters

/**
 * Local-only user profile for Go. Stored encrypted on-device via Android Keystore (never in source code).
 */
data class GoUserProfile(
    val userTitle: String = "cậu chủ",
    val focusField: String = "",
    val mainGoal: String = "",
    val wakeHour: Int = 7,
    val sleepHour: Int = 23,
    val peakHour: Int = 20,
    val lowEnergyHour: Int = 14,
    val weekendFocus: String = ""
)

enum class GoNavigationTarget(val labelVi: String) {
    PLANS_GOALS("Mục tiêu"),
    PLANS_HABITS("Thói quen"),
    PLANS_CALENDAR("Lịch"),
    TASKS("Việc làm"),
    EXPENSES("Sổ chi tiêu"),
    NOTES("Ghi chú"),
    JOURNAL("Nhật ký"),
    HOME_2("Trang hai"),
    SPACE("Không gian"),
    PHOTOS("Bộ sưu tập")
}

sealed interface GoActionProposal {
    data class GoalQuiz(
        val suggestedTitle: String = ""
    ) : GoActionProposal

    data class HabitQuiz(
        val suggestedTitle: String = ""
    ) : GoActionProposal

    data class FocusChallenge(
        val suggestedTitle: String = "Phiên tập trung sâu"
    ) : GoActionProposal

    data class StartupIdeaRoulette(
        val seedIndex: Int = 0
    ) : GoActionProposal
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
    val profile: GoUserProfile = GoUserProfile(),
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
        val p = snapshot.profile
        val title = p.userTitle.ifBlank { "cậu chủ" }
        val hour = now.hour
        val today = now.toLocalDate()

        val greetingLine = when {
            isLateNight(hour, p.sleepHour, p.wakeHour) ->
                "Dạ thưa $title, đã khuya rồi — xin phép giữ mọi thứ gọn để $title nghỉ sớm ạ."
            hour == p.lowEnergyHour || hour == p.lowEnergyHour + 1 ->
                "Dạ thưa $title, tầm ${p.lowEnergyHour}h dễ xuống nhịp — tôi gợi ý $title chọn 1 việc nhẹ để khởi động ạ."
            hour == p.peakHour || hour == p.peakHour + 1 ->
                "Dạ thưa $title, đã vào giờ vàng ${p.peakHour}h — đây là lúc tốt nhất để $title tập trung cho việc trọng tâm ạ."
            hour in 5..11 ->
                "Kính chào buổi sáng $title. Xin phép gợi ý $title chốt 1 đầu việc quan trọng nhất cho sáng nay ạ."
            hour in 12..17 ->
                "Kính chào buổi chiều $title. Tôi gợi ý $title rà nhanh việc hạn hôm nay hoặc đọc ngắn 15 phút ạ."
            else ->
                "Kính chào buổi tối $title. Tôi gợi ý $title chuẩn bị 1 bước nhẹ trước khi nghỉ ngơi ạ."
        }

        val weekendHint = if (
            (today.dayOfWeek == DayOfWeek.SATURDAY || today.dayOfWeek == DayOfWeek.SUNDAY) &&
            p.weekendFocus.isNotBlank()
        ) "\nCuối tuần rất hợp để $title dành 30 phút cho **${p.weekendFocus}**." else ""

        return GoChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = "$greetingLine$weekendHint",
            quickReplies = listOf(
                "Tôi đang mất phương hướng, nên làm gì?",
                "Hôm nay tôi phải làm gì?",
                "Mục tiêu hôm nay của tôi là gì?",
                "Gợi ý cơ hội phát triển"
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
        val title = snapshot.profile.userTitle.ifBlank { "cậu chủ" }

        // 0. Hard privacy boundary for Journal: never read, but provide direct shortcut to open it
        if (containsAny(lower, "nhật ký", "nhat ky", "journal", "quyển vở nhật ký")) {
            val isCreateOrOpen = containsAny(lower, "tạo", "viết", "mở", "ghi", "đi tới", "vào")
            return GoChatMessage(
                id = System.currentTimeMillis(),
                isUser = false,
                text = if (isCreateOrOpen) {
                    "🔒 Dạ thưa $title, để bảo mật tôi không đọc nội dung Nhật ký. Xin mời $title chạm nút bên dưới để đi tới thẳng **Quyển vở Nhật ký** ạ:"
                } else {
                    "🔒 Thưa $title, vì nguyên tắc bảo mật tuyệt đối, tôi **xin phép không truy cập dữ liệu Quyển vở Nhật ký và Nhật ký ngày** (kể cả khi đã mở khóa PIN 4 số). Mời $title mở trực tiếp bên dưới ạ:"
                },
                navigateTarget = GoNavigationTarget.JOURNAL,
                quickReplies = listOf("Hôm nay tôi phải làm gì?", "Tạo mục tiêu mới")
            )
        }

        // 0b. Direct quick navigation commands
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
                    text = "🧭 Thưa $title, xin mời chạm nút bên dưới để đi thẳng tới **${navTarget.labelVi}** ạ:",
                    navigateTarget = navTarget
                )
            }
        }

        // 1. Direction Blueprint for someone feeling lost / without direction
        if (containsAny(lower, "phương hướng", "mông lung", "lạc lối", "không biết làm gì", "bắt đầu từ đâu", "chưa có định hướng")) {
            return handleDirectionBlueprint(snapshot, today, zoneId)
        }

        // 1b. Focus / Deep Work Challenge ("tập trung", "pomodoro", "15 phút", "25 phút", "thử thách")
        if (containsAny(lower, "tập trung", "pomodoro", "deep work", "15 phút", "25 phút", "thử thách")) {
            val pendingTitle = snapshot.tasks.firstOrNull { it.status != TaskStatus.DONE.name }?.title
                ?: "Nghiên cứu & thực hành ${snapshot.profile.focusField.ifBlank { "dự án" }}"
            return GoChatMessage(
                id = System.currentTimeMillis(),
                isUser = false,
                text = "⏱️ Dạ thưa $title, tôi đã chuẩn bị sẵn **Phiên tập trung** cho $title. Xin mời chọn thời lượng và bấm **Bắt đầu ngay** ạ:",
                proposal = GoActionProposal.FocusChallenge(suggestedTitle = pendingTitle),
                quickReplies = listOf("Sắp xếp lịch hôm nay", "Bốc ý tưởng khởi nghiệp")
            )
        }

        // 1c. Daily Timeblock Planner ("sắp xếp lịch", "lập lịch hôm nay", "chia giờ")
        if (containsAny(lower, "sắp xếp", "chia giờ", "lập lịch hôm nay", "thời khóa biểu")) {
            return handleDailyTimeblock(snapshot, now, zoneId)
        }

        // 1d. Startup Idea Roulette ("bốc ý tưởng", "cho tôi 1 bài toán", "ý tưởng mới")
        if (containsAny(lower, "bốc ý tưởng", "bài toán", "ý tưởng mới", "quay ý tưởng")) {
            val seed = (System.currentTimeMillis() / 1000L).toInt()
            return GoChatMessage(
                id = System.currentTimeMillis(),
                isUser = false,
                text = "🎲 Dạ thưa $title, tôi xin rút ngẫu nhiên **1 bài toán thực tế** để $title cân nhắc dựng thử nghiệm (MVP). Cậu chủ có thể bấm **Đổi ý tưởng** ngay trên thẻ hoặc tạo thành Mục tiêu ạ:",
                proposal = GoActionProposal.StartupIdeaRoulette(seedIndex = seed),
                quickReplies = listOf("Bắt đầu tập trung 25 phút", "Sắp xếp lịch hôm nay")
            )
        }

        // 2. Procrastination / Boredom / Motivation
        if (containsAny(lower, "chán", "nản", "lười", "mệt", "không muốn làm", "trì hoãn", "động lực", "câu nói hay")) {
            return handleMotivationAndAntiProcrastination(snapshot)
        }

        // 3. Opportunities & Proactive Ideas
        if (containsAny(lower, "cơ hội", "đề xuất", "gợi ý", "khởi nghiệp", "startup", "ý tưởng") && !containsAny(lower, "tạo mục tiêu", "lập mục tiêu")) {
            return handleOpportunitiesAndStartup(snapshot, now, zoneId)
        }

        // 4. Create Goal -> Interactive Q&A builder
        if (containsAny(lower, "tạo mục tiêu", "lập mục tiêu", "đặt mục tiêu", "thêm mục tiêu")) {
            val cleanedTitle = query
                .replace(Regex("(?i)(tôi muốn|hãy|giúp tôi|tạo mục tiêu|lập mục tiêu|đặt mục tiêu|thêm mục tiêu|mới)"), "")
                .trim()
                .replaceFirstChar { it.uppercase() }
            return GoChatMessage(
                id = System.currentTimeMillis(),
                isUser = false,
                text = "🎯 Dạ thưa $title, xin mời chọn nhanh các đáp án bên dưới để tôi tạo ngay **Mục tiêu** chuẩn xác nhất cho $title ạ:",
                proposal = GoActionProposal.GoalQuiz(suggestedTitle = cleanedTitle)
            )
        }

        // 5. Create Habit -> Interactive Q&A builder
        if (containsAny(lower, "tạo thói quen", "thêm thói quen", "xây dựng thói quen")) {
            val cleanedTitle = query
                .replace(Regex("(?i)(tôi muốn|hãy|giúp tôi|tạo thói quen|thêm thói quen|xây dựng thói quen|mới)"), "")
                .trim()
                .replaceFirstChar { it.uppercase() }
            return GoChatMessage(
                id = System.currentTimeMillis(),
                isUser = false,
                text = "🌱 Dạ thưa $title, xin mời chọn nhanh các đáp án bên dưới để tôi tạo ngay **Thói quen** mới cho $title ạ:",
                proposal = GoActionProposal.HabitQuiz(suggestedTitle = cleanedTitle)
            )
        }

        // 6. Check / Tick Habit today
        if (containsAny(lower, "tích thói quen", "xong thói quen", "hoàn thành thói quen")) {
            return handleCheckHabitIntent(lower, snapshot, todayKey)
        }

        // 7. Complete Task
        if (containsAny(lower, "đánh dấu xong", "hoàn thành việc", "xong việc")) {
            return handleCompleteTaskIntent(lower, snapshot)
        }

        // 8. Create Task
        if (containsAny(lower, "thêm việc", "tạo việc", "cần làm:", "nhắc tôi làm")) {
            return handleCreateTaskIntent(query, lower, snapshot.profile, now, zoneId)
        }

        // 9. Create Event / Schedule
        if (containsAny(lower, "đặt lịch", "tạo lịch", "thêm sự kiện", "lịch hẹn")) {
            return handleCreateEventIntent(query, lower, now, zoneId, title)
        }

        // 10. Quick Expense entry
        if (containsAny(lower, "vừa ăn", "vừa mua", "chi tiêu:", "tiêu hết", "trả tiền") && extractAmount(lower) != null) {
            return handleCreateExpenseIntent(query, lower, title)
        }

        // 11. Quick Note
        if (containsAny(lower, "ghi chú lại", "lưu ghi chú", "note lại")) {
            return handleCreateNoteIntent(query, title)
        }

        // 12. Query Expenses
        if (containsAny(lower, "chi tiêu", "tiêu bao nhiêu", "tài chính", "thu chi", "tiền")) {
            return handleExpensesQuery(snapshot, today, zoneId)
        }

        // 13. Query Goals
        if (containsAny(lower, "mục tiêu")) {
            return handleGoalsQuery(snapshot, today, zoneId)
        }

        // 14. Query Calendar
        if (containsAny(lower, "lịch", "sự kiện", "rảnh", "tuần sau", "tuần tới")) {
            return handleScheduleQuery(lower, snapshot, today, zoneId)
        }

        // 15. Query Notes
        if (containsAny(lower, "ghi chú", "tìm ghi chú")) {
            return handleNotesQuery(lower, snapshot)
        }

        // 16. Daily Summary
        if (containsAny(lower, "tổng kết", "hôm nay đã làm gì", "báo cáo ngày")) {
            return handleEveningSummary(snapshot, now, zoneId)
        }

        // 17. What should I do today / now?
        if (containsAny(lower, "làm gì", "việc hôm nay", "hôm nay", "bây giờ", "kế hoạch", "công việc")) {
            return handleTodayTasksAndPlan(snapshot, now, zoneId)
        }

        return reply(
            "Dạ thưa $title, tôi chưa hiểu trọn ý này ạ. Xin phép gợi ý để $title chọn nhanh:\n" +
                "• **Định hướng**: *\"Tôi đang mất phương hướng, nên làm gì?\"*\n" +
                "• **Việc & Mục tiêu**: *\"Hôm nay tôi phải làm gì?\"*, *\"Tạo mục tiêu học tập tuần tới\"*\n" +
                "• **Cơ hội & Ý tưởng**: *\"Gợi ý cơ hội phát triển\"*",
            quickReplies = listOf(
                "Tôi đang mất phương hướng, nên làm gì?",
                "Hôm nay tôi phải làm gì?",
                "Gợi ý cơ hội phát triển"
            )
        )
    }

    private fun handleDailyTimeblock(
        snapshot: GoContextSnapshot,
        now: LocalDateTime,
        zoneId: ZoneId
    ): GoChatMessage {
        val p = snapshot.profile
        val title = p.userTitle.ifBlank { "cậu chủ" }
        val fieldText = p.focusField.ifBlank { "chuyên môn" }
        val topTask = snapshot.tasks.firstOrNull { it.status != TaskStatus.DONE.name }?.title ?: "Thực hành $fieldText"
        val planText = "🗓️ **Lịch trình đề xuất hôm nay cho $title**:\n\n" +
            "• `${"%02d:00".format(p.wakeHour)}` — Khởi động ngày mới, uống nước & xem 1 việc trọng tâm\n" +
            "• `${"%02d:00".format(p.lowEnergyHour)}` — Khung giờ dễ mệt: chỉ đọc nhẹ 15 phút hoặc dọn ghi chú\n" +
            "• `15:00` — Xử lý **$topTask**\n" +
            "• `${"%02d:00".format(p.peakHour)}` — **Giờ vàng tập trung**: học sâu / xây sản phẩm 45 phút\n" +
            "• `${"%02d:00".format(p.sleepHour)}` — Nghỉ ngơi đúng giờ để giữ nhịp ngày mai"
        return GoChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = planText,
            proposal = GoActionProposal.FocusChallenge(suggestedTitle = topTask),
            quickReplies = listOf("Bốc ý tưởng khởi nghiệp", "Tạo mục tiêu mới")
        )
    }

    private fun handleDirectionBlueprint(
        snapshot: GoContextSnapshot,
        today: LocalDate,
        zoneId: ZoneId
    ): GoChatMessage {
        val p = snapshot.profile
        val title = p.userTitle.ifBlank { "cậu chủ" }
        val fieldText = p.focusField.ifBlank { "chuyên môn hiện tại" }
        val goalText = p.mainGoal.ifBlank { "xây dựng giá trị thực tế" }
        val startMs = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMs = today.plusDays(6).atTime(23, 59).atZone(zoneId).toInstant().toEpochMilli()

        return GoChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = "Dạ thưa $title, khi cảm thấy mông lung chưa rõ phương hướng, điều nguy hiểm nhất là cố nghĩ quá xa. Tôi xin phép chốt giúp $title **Lộ trình Định hướng 7 ngày** dựa trên nền tảng **$fieldText** và đích đến **$goalText**:\n\n" +
                "1. **Ngày 1–2 (Chốt 1 vấn đề thật)**: Quan sát và ghi lại đúng 3 việc khiến bản thân hoặc mọi người xung quanh thấy phiền nhất, rồi chọn **1 vấn đề nhỏ nhất**.\n" +
                "2. **Ngày 3–5 (Làm 1 bản thử nhỏ)**: Dành khung giờ tập trung cao nhất (${p.peakHour}h) mỗi ngày 45 phút để dựng 1 giải pháp hoặc sản phẩm tối giản.\n" +
                "3. **Ngày 6–7 (Kiểm chứng thực tế)**: Đưa cho **3 người thật** dùng thử hoặc đọc qua — phản hồi của họ chính là la bàn chỉ hướng tiếp theo ạ.\n\n" +
                "Tôi đã soạn sẵn thẻ mục tiêu **Chốt phương hướng 7 ngày**, mời $title bấm **Lưu** để bắt đầu ngay:",
            proposal = GoActionProposal.CreateGoal(
                title = "Chốt phương hướng 7 ngày ($goalText)",
                scope = GoalScope.WEEKLY,
                startDateMillis = startMs,
                endDateMillis = endMs,
                steps = listOf(
                    "Ghi ra 3 vấn đề thực tế xung quanh và chọn 1 vấn đề nhỏ nhất",
                    "Dành khung giờ ${p.peakHour}h làm bản thử tối giản trong 3 ngày",
                    "Đưa cho 3 người thật trải nghiệm và ghi nhận phản hồi",
                    "Chốt hướng đi tiếp theo vào cuối ngày thứ 7"
                )
            ),
            quickReplies = listOf(
                "Hôm nay tôi phải làm gì?",
                "Gợi ý cơ hội phát triển",
                "Thêm việc: Ghi ra 3 vấn đề thực tế xung quanh"
            )
        )
    }

    private fun handleTodayTasksAndPlan(
        snapshot: GoContextSnapshot,
        now: LocalDateTime,
        zoneId: ZoneId
    ): GoChatMessage {
        val p = snapshot.profile
        val title = p.userTitle.ifBlank { "cậu chủ" }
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

        when {
            isLateNight(hour, p.sleepHour, p.wakeHour) ->
                sb.append("Thưa $title, đã quá giờ nghỉ ngơi thường lệ (${p.sleepHour}h) rồi ạ. Xin phép $title xem nhanh rồi nghỉ giữ sức ạ:\n\n")
            hour == p.lowEnergyHour || hour == p.lowEnergyHour + 1 ->
                sb.append("Dạ thưa $title, tầm ${p.lowEnergyHour}h thường dễ xuống nhịp — tôi xin phép lọc trước các việc nhẹ để $title khởi động êm ái ạ:\n\n")
            hour == p.peakHour || hour == p.peakHour + 1 ->
                sb.append("Thưa $title, đã vào **khung giờ vàng ${p.peakHour}h** tập trung nhất của $title rồi ạ. Tôi xin đề xuất dồn sức cho việc trọng tâm sau:\n\n")
            else ->
                sb.append("Dạ thưa $title, đây là phần tổng hợp và đề xuất việc cho hôm nay ạ:\n\n")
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
        val suggestedTasks = buildProactiveTaskSuggestions(p, now)

        if (dueTodayOrOpen.isNotEmpty()) {
            val showCount = if (hour == p.lowEnergyHour || hour == p.peakHour) 3 else 5
            sb.append("✅ **Việc ưu tiên theo hạn chót**:\n")
            dueTodayOrOpen.take(showCount).forEachIndexed { idx, t ->
                val dueStr = t.dueDate?.let {
                    val d = Instant.ofEpochMilli(it).atZone(zoneId).toLocalDate()
                    if (d == today) " · Hạn hôm nay" else " · Hạn ${d.dayOfMonth}/${d.monthValue}"
                } ?: ""
                sb.append("${idx + 1}. ${t.title}$dueStr\n")
            }
            if (dueTodayOrOpen.size <= 1) {
                sb.append("\n💡 **Go xin đề xuất thêm việc để tận dụng ngày hôm nay**:\n")
                suggestedTasks.forEach { s -> sb.append("• $s\n") }
                autoTaskProposal = GoActionProposal.CreateTask(
                    title = suggestedTasks.first(),
                    priority = TaskPriority.MEDIUM,
                    dueAtMillis = today.atTime(p.peakHour.coerceIn(0, 23), 0).atZone(zoneId).toInstant().toEpochMilli()
                )
            }
        } else if (overdueTasks.isEmpty()) {
            sb.append("Thưa $title, hiện danh sách việc đang thông thoáng. Để không lãng phí thời gian quý báu, tôi xin phép **tự động đề xuất ${suggestedTasks.size} nhiệm vụ** phù hợp nhất với khung giờ này ạ:\n\n")
            suggestedTasks.forEachIndexed { idx, s ->
                sb.append("${idx + 1}. $s\n")
            }
            sb.append("\nXin mời $title bấm **Lưu & Thực hiện** bên dưới nếu ưng ý nhiệm vụ đầu tiên ạ:")
            autoTaskProposal = GoActionProposal.CreateTask(
                title = suggestedTasks.first(),
                priority = TaskPriority.HIGH,
                dueAtMillis = today.atTime(p.peakHour.coerceIn(0, 23), 0).atZone(zoneId).toInstant().toEpochMilli()
            )
        }

        if (pendingHabits.isNotEmpty()) {
            sb.append("\n🌱 **Thói quen chưa tích hôm nay**: ${pendingHabits.joinToString(", ") { it.title }}")
        }

        if (snapshot.todayUsageMinutes >= 240) {
            sb.append("\n\n📱 *Nhắc nhẹ*: Hôm nay $title đã dùng máy ${snapshot.todayUsageMinutes / 60}g ${snapshot.todayUsageMinutes % 60}p rồi, xin phép $title cho mắt nghỉ 5 phút ạ.")
        }

        return GoChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = sb.toString().trim(),
            proposal = autoTaskProposal,
            navigateTarget = GoNavigationTarget.TASKS,
            quickReplies = listOf(
                "Thêm việc: ${suggestedTasks.getOrElse(1) { "Thực hành 30 phút" }}",
                "Tôi đang mất phương hướng, nên làm gì?",
                "Tạo mục tiêu học tập cho tuần tới"
            )
        )
    }

    private fun handleGoalsQuery(
        snapshot: GoContextSnapshot,
        today: LocalDate,
        zoneId: ZoneId
    ): GoChatMessage {
        val p = snapshot.profile
        val title = p.userTitle.ifBlank { "cậu chủ" }
        val active = snapshot.goals.filter { it.status != TaskStatus.DONE.name && it.progressPercent < 100 }
        if (active.isEmpty()) {
            val startMs = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
            val endMs = today.plusDays(6).atTime(23, 59).atZone(zoneId).toInstant().toEpochMilli()
            val focusLabel = p.mainGoal.ifBlank { "dự án cá nhân" }
            return GoChatMessage(
                id = System.currentTimeMillis(),
                isUser = false,
                text = "🎯 Thưa $title, hiện chưa có mục tiêu nào đang mở. Để khởi động ngay, tôi xin đề xuất **3 hướng mục tiêu thực chiến nhất** cho $title:\n" +
                    "1. **Xây 1 sản phẩm nhỏ (MVP) giải quyết 1 vấn đề thực tế** (7 ngày)\n" +
                    "2. **Nâng cấp kỹ năng cốt lõi mỗi ngày 45 phút** (Tuần này)\n" +
                    "3. **Khảo sát 5 người dùng thật cho $focusLabel**\n\n" +
                    "Tôi đã soạn sẵn mẫu mục tiêu đầu tiên, xin mời $title bấm **Lưu** để bắt đầu ạ:",
                proposal = GoActionProposal.CreateGoal(
                    title = "Xây dựng bản thử nghiệm đầu tiên ($focusLabel)",
                    scope = GoalScope.WEEKLY,
                    startDateMillis = startMs,
                    endDateMillis = endMs,
                    steps = listOf(
                        "Chọn 1 vấn đề thực tế mà mọi người xung quanh hay gặp",
                        "Phác thảo giải pháp & luồng chính trên 1 trang giấy",
                        "Xây dựng bản chạy thử tối giản vào khung giờ ${p.peakHour}h",
                        "Mời 3 người dùng thử và ghi nhận góp ý"
                    )
                ),
                quickReplies = listOf(
                    "Tôi đang mất phương hướng, nên làm gì?",
                    "Tạo mục tiêu học tập cho tuần tới",
                    "Gợi ý cơ hội phát triển"
                )
            )
        }

        val sb = StringBuilder("🎯 **Các mục tiêu đang chạy của $title (${active.size})**:\n\n")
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
        sb.append("\n💡 *Gợi ý*: Chỉ cần nhích thêm 1 bước nhỏ hôm nay là $title đã tiến gần mục tiêu hơn rồi ạ.")
        return GoChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = sb.toString().trim(),
            navigateTarget = GoNavigationTarget.PLANS_GOALS,
            quickReplies = listOf(
                "Tạo mục tiêu học tập cho tuần tới",
                "Gợi ý cơ hội phát triển",
                "Hôm nay tôi phải làm gì?"
            )
        )
    }

    private fun buildProactiveTaskSuggestions(p: GoUserProfile, now: LocalDateTime): List<String> {
        val isWeekend = now.dayOfWeek == DayOfWeek.SATURDAY || now.dayOfWeek == DayOfWeek.SUNDAY
        val fieldHint = p.focusField.ifBlank { "chuyên môn" }
        val weekendHint = p.weekendFocus.ifBlank { "nghiên cứu ý tưởng mới" }
        return when {
            isWeekend -> listOf(
                "Ghi ra 3 vấn đề thực tế xung quanh để $weekendHint",
                "Phác thảo 1 bản thử nhỏ trên giấy hoặc trong Ghi chú",
                "Đọc 1 bài phân tích chuyên sâu về $fieldHint"
            )
            now.hour == p.lowEnergyHour || now.hour == p.lowEnergyHour + 1 -> listOf(
                "Đọc nhanh 15 phút tài liệu về $fieldHint",
                "Sắp xếp lại danh sách việc ưu tiên cho phần còn lại của ngày",
                "Xem lại 1 ghi chú cũ và bổ sung 1 góc nhìn mới"
            )
            now.hour == p.peakHour || now.hour == p.peakHour + 1 -> listOf(
                "Dành 45 phút tập trung cao độ thực hành $fieldHint",
                "Viết bản nháp ý tưởng sản phẩm mới vào Quyển vở Ghi chú",
                "Hoàn thành 1 bài tập hoặc tính năng nhỏ kiểm chứng kiến thức"
            )
            else -> listOf(
                "Hoàn thành 1 bài học thực hành $fieldHint (30 phút)",
                "Nghiên cứu 1 cơ hội sản phẩm nhỏ giải quyết nhu cầu thực tế",
                "Ghi chú lại 1 ý tưởng cải tiến công việc hàng ngày"
            )
        }
    }

    private fun handleCreateGoalIntent(
        query: String,
        lower: String,
        profile: GoUserProfile,
        today: LocalDate,
        zoneId: ZoneId
    ): GoChatMessage {
        val title = profile.userTitle.ifBlank { "cậu chủ" }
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
                if (containsAny(lower, "khởi nghiệp", "startup")) "Nghiên cứu ý tưởng mới"
                else "Mục tiêu học tập tuần mới"
            }

        val steps = when {
            containsAny(lower, "khởi nghiệp", "startup", "ý tưởng") -> listOf(
                "Chọn 1 vấn đề thực tế xung quanh người dùng",
                "Phỏng vấn nhanh 3–5 người hoặc khảo sát nhu cầu",
                "Phác thảo bản thử nghiệm (MVP) đơn giản nhất",
                "Đánh giá kết quả vào cuối tuần"
            )
            containsAny(lower, "tiếng anh", "english", "ielts") -> listOf(
                "Học 15 từ vựng chuyên ngành mỗi ngày",
                "Nghe 15 phút video/podcast chuyên môn",
                "Thực hành đọc 1 tài liệu kỹ thuật bằng tiếng Anh"
            )
            else -> listOf(
                "Xác định 1 chủ đề trọng tâm cần nắm vững",
                "Dành khung giờ tập trung (${profile.peakHour}h) để học sâu & thực hành",
                "Làm 1 bài tập hoặc mini-project kiểm chứng kiến thức",
                "Tổng kết lại những điểm còn vướng vào cuối tuần"
            )
        }

        val startMs = startDate.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMs = endDate.atTime(23, 59).atZone(zoneId).toInstant().toEpochMilli()

        return GoChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = "✨ Dạ thưa $title, tôi đã soạn sẵn thẻ mục tiêu kèm các bước thực hiện và gắn ngày hiển thị lên Lịch tháng. Mời $title xem qua rồi bấm **Lưu** ạ:",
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

    private fun handleCreateHabitIntent(query: String, lower: String, userTitle: String): GoChatMessage {
        val title = query
            .replace(Regex("(?i)(tôi muốn|hãy|tạo thói quen|thêm thói quen|xây dựng thói quen)"), "")
            .trim()
            .replaceFirstChar { it.uppercase() }
            .ifBlank { "Đọc tài liệu & nghiên cứu 20 phút" }
        val chartScope = when {
            containsAny(lower, "năm") -> "YEAR"
            containsAny(lower, "tháng") -> "MONTH"
            else -> "WEEK"
        }
        return GoChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = "🌱 Thưa $userTitle, tôi đã chuẩn bị sẵn thói quen mới. Mời $userTitle bấm **Lưu** để thêm vào danh sách ạ:",
            proposal = GoActionProposal.CreateHabit(title = title, chartScope = chartScope)
        )
    }

    private fun handleCheckHabitIntent(lower: String, snapshot: GoContextSnapshot, todayKey: String): GoChatMessage {
        val title = snapshot.profile.userTitle.ifBlank { "cậu chủ" }
        val doneIds = snapshot.habitRecords.filter { it.dateKey == todayKey && it.completed }.map { it.habitId }.toSet()
        val match = snapshot.habits.firstOrNull { it.id !in doneIds && lower.contains(it.title.lowercase()) }
            ?: snapshot.habits.firstOrNull { it.id !in doneIds }
            ?: return reply("🎉 Thưa $title, tất cả thói quen hôm nay đều đã được tích xong rồi ạ!")

        return GoChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = "👏 Tuyệt vời ạ! Xin mời $title bấm xác nhận để tôi tích hoàn thành **${match.title}** cho hôm nay:",
            proposal = GoActionProposal.CheckHabitToday(habitId = match.id, habitTitle = match.title)
        )
    }

    private fun handleCompleteTaskIntent(lower: String, snapshot: GoContextSnapshot): GoChatMessage {
        val title = snapshot.profile.userTitle.ifBlank { "cậu chủ" }
        val pending = snapshot.tasks.filter { it.status != TaskStatus.DONE.name }
        val match = pending.firstOrNull { lower.contains(it.title.lowercase()) }
            ?: pending.firstOrNull()
            ?: return reply("🎉 Thưa $title, hiện không còn việc nào đang dang dở ạ.")

        return GoChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = "🏆 Chúc mừng $title đã hoàn thành thêm một đầu việc! Xin phép đánh dấu xong **${match.title}** ạ:",
            proposal = GoActionProposal.CompleteTask(taskId = match.id, taskTitle = match.title)
        )
    }

    private fun handleCreateTaskIntent(
        query: String,
        lower: String,
        profile: GoUserProfile,
        now: LocalDateTime,
        zoneId: ZoneId
    ): GoChatMessage {
        val userTitle = profile.userTitle.ifBlank { "cậu chủ" }
        val title = query
            .replace(Regex("(?i)(hãy|giúp tôi|thêm việc|tạo việc|cần làm:|nhắc tôi làm)"), "")
            .trim()
            .replaceFirstChar { it.uppercase() }
            .ifBlank { "Việc cần làm mới" }
        val dueDate = if (containsAny(lower, "ngày mai", "mai")) now.toLocalDate().plusDays(1) else now.toLocalDate()
        val dueMs = dueDate.atTime(profile.peakHour.coerceIn(0, 23), 0).atZone(zoneId).toInstant().toEpochMilli()
        val priority = if (containsAny(lower, "gấp", "quan trọng", "cao")) TaskPriority.HIGH else TaskPriority.MEDIUM
        return GoChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = "📝 Dạ thưa $userTitle, tôi đã soạn sẵn đầu việc mới, mời $userTitle bấm **Lưu** để thêm vào danh sách ạ:",
            proposal = GoActionProposal.CreateTask(title = title, priority = priority, dueAtMillis = dueMs)
        )
    }

    private fun handleCreateEventIntent(
        query: String,
        lower: String,
        now: LocalDateTime,
        zoneId: ZoneId,
        userTitle: String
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
            text = "📅 Thưa $userTitle, tôi đã lên lịch dự kiến (${"%02d:%02d".format(hour, min)} ngày ${date.dayOfMonth}/${date.monthValue}). Mời $userTitle bấm **Lưu** ạ:",
            proposal = GoActionProposal.CreateEvent(title = title, startMillis = startMs, endMillis = endMs)
        )
    }

    private fun handleCreateExpenseIntent(query: String, lower: String, userTitle: String): GoChatMessage {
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
            text = "💸 Thưa $userTitle, tôi ghi nhận khoản chi **${formatMoney(amount)}** ($category). Mời $userTitle bấm **Lưu** để ghi vào Sổ chi tiêu ạ:",
            proposal = GoActionProposal.CreateExpense(title = cleanTitle, amount = amount, category = category)
        )
    }

    private fun handleCreateNoteIntent(query: String, userTitle: String): GoChatMessage {
        val content = query
            .replace(Regex("(?i)(ghi chú lại:?|lưu ghi chú:?|note lại:?)"), "")
            .trim()
            .ifBlank { query }
        val title = content.lines().firstOrNull()?.take(40).orEmpty().ifBlank { "Ghi chú từ Go" }
        return GoChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = "🗒️ Dạ thưa $userTitle, tôi đã chuẩn bị sẵn ghi chú. Mời $userTitle bấm **Lưu** để cất vào mục Ghi chú ạ:",
            proposal = GoActionProposal.CreateNote(title = title, content = content)
        )
    }

    private fun handleExpensesQuery(snapshot: GoContextSnapshot, today: LocalDate, zoneId: ZoneId): GoChatMessage {
        val title = snapshot.profile.userTitle.ifBlank { "cậu chủ" }
        val monthStart = today.withDayOfMonth(1).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val monthExpenses = snapshot.expenses.filter { it.dateMillis >= monthStart && !it.isIncome }
        val total = monthExpenses.sumOf { it.amount }
        val topCategory = monthExpenses.groupBy { it.category }.maxByOrNull { it.value.sumOf { e -> e.amount } }
        val topNote = topCategory?.let { "\n• Khoản chi nhiều nhất: **${it.key}** (${formatMoney(it.value.sumOf { e -> e.amount })})" } ?: ""
        return reply(
            "💰 Thưa $title, tháng ${today.monthValue} này đã chi tổng cộng **${formatMoney(total)}** (${monthExpenses.size} giao dịch).$topNote\n\n$title có thể nhắn nhanh kiểu *\"Vừa ăn sáng 35k\"* để tôi ghi giúp ạ."
        )
    }

    private fun handleScheduleQuery(
        lower: String,
        snapshot: GoContextSnapshot,
        today: LocalDate,
        zoneId: ZoneId
    ): GoChatMessage {
        val title = snapshot.profile.userTitle.ifBlank { "cậu chủ" }
        val daysAhead = if (containsAny(lower, "tuần")) 7L else 1L
        val startMs = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMs = today.plusDays(daysAhead).atStartOfDay(zoneId).toInstant().toEpochMilli()
        val upcoming = snapshot.events.filter { it.startMillis in startMs until endMs }.sortedBy { it.startMillis }
        if (upcoming.isEmpty()) {
            return reply("📅 Thưa $title, trong ${if (daysAhead == 7L) "7 ngày tới" else "hôm nay"} chưa có lịch hẹn nào — rất thuận tiện để tập trung học tập và nghiên cứu ạ.")
        }
        val sb = StringBuilder("📅 **Lịch sắp tới của $title**:\n\n")
        upcoming.take(6).forEach { ev ->
            val dt = Instant.ofEpochMilli(ev.startMillis).atZone(zoneId).toLocalDateTime()
            sb.append("• `${dt.dayOfMonth}/${dt.monthValue} ${"%02d:%02d".format(dt.hour, dt.minute)}` — ${ev.title}\n")
        }
        return reply(sb.toString().trim())
    }

    private fun handleNotesQuery(lower: String, snapshot: GoContextSnapshot): GoChatMessage {
        val title = snapshot.profile.userTitle.ifBlank { "cậu chủ" }
        val activeNotes = snapshot.notes.filter { !it.isTrashed }
        if (activeNotes.isEmpty()) {
            return reply("🗒️ Thưa $title, hiện chưa có ghi chú nào. Cứ nhắn *\"Ghi chú lại: ...\"* là tôi lưu giúp ngay ạ.")
        }
        val starred = activeNotes.filter { it.isStarred }
        val list = if (starred.isNotEmpty() && !lower.contains("tất cả")) starred else activeNotes
        val sb = StringBuilder("🗒️ **Ghi chú gần đây của $title**:\n\n")
        list.take(4).forEach { n ->
            sb.append("• **${n.title}**: ${n.content.take(70).replace('\n', ' ')}\n")
        }
        return reply(sb.toString().trim())
    }

    private fun handleEveningSummary(snapshot: GoContextSnapshot, now: LocalDateTime, zoneId: ZoneId): GoChatMessage {
        val title = snapshot.profile.userTitle.ifBlank { "cậu chủ" }
        val today = now.toLocalDate()
        val todayKey = today.toString()
        val todayStart = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val doneToday = snapshot.tasks.count { it.status == TaskStatus.DONE.name && it.updatedAt >= todayStart }
        val pendingCount = snapshot.tasks.count { it.status != TaskStatus.DONE.name }
        val doneHabits = snapshot.habitRecords.count { it.dateKey == todayKey && it.completed }

        val quote = pickQuote(snapshot)
        return reply(
            "📊 **Báo cáo tổng kết ngày ${today.dayOfMonth}/${today.monthValue} thưa $title**:\n" +
                "• Đã hoàn thành: **$doneToday** việc (còn $pendingCount việc)\n" +
                "• Thói quen đã giữ hôm nay: **$doneHabits/${snapshot.habits.size}**\n\n" +
                "✨ *“${quote.text}”* — ${quote.author}\n\n" +
                "$title đã rất cố gắng hôm nay. Xin phép $title nghỉ ngơi đúng giờ để mai giữ phong độ ạ."
        )
    }

    private fun handleMotivationAndAntiProcrastination(snapshot: GoContextSnapshot): GoChatMessage {
        val title = snapshot.profile.userTitle.ifBlank { "cậu chủ" }
        val pending = snapshot.tasks.filter { it.status != TaskStatus.DONE.name }
            .sortedBy { priorityRank(it.priority) }
            .firstOrNull()
        val quote = pickQuote(snapshot)
        val trick = if (pending != null) {
            "Xin phép $title áp dụng mẹo nhỏ: đừng nghĩ phải làm trọn **“${pending.title}”**, $title chỉ cần mở ra làm đúng **2 phút** thôi ạ. Hết 2 phút $title toàn quyền dừng lại và tự thưởng cho mình một tách trà hoặc 5 phút nghỉ ngơi."
        } else {
            "Nếu đầu óc đang hơi quá tải, xin phép $title nghỉ ngơi 10 phút hít thở sâu rồi quay lại với một bước thật nhẹ nhàng ạ."
        }
        return reply(
            "Dạ thưa $title, ngay cả những người kỷ luật nhất cũng có lúc chững nhịp.\n\n$trick\n\n✨ *“${quote.text}”* — ${quote.author}",
            quickReplies = listOf("Hôm nay tôi phải làm gì?", "Tạo mục tiêu học tập cho tuần tới")
        )
    }

    private fun handleOpportunitiesAndStartup(
        snapshot: GoContextSnapshot,
        now: LocalDateTime,
        zoneId: ZoneId
    ): GoChatMessage {
        val p = snapshot.profile
        val title = p.userTitle.ifBlank { "cậu chủ" }
        val fieldText = p.focusField.ifBlank { "kỹ năng công nghệ" }
        val today = now.toLocalDate()
        val isWeekend = now.dayOfWeek == DayOfWeek.SATURDAY || now.dayOfWeek == DayOfWeek.SUNDAY
        val intro = if (isWeekend && p.weekendFocus.isNotBlank()) {
            "Cuối tuần chính là thời điểm vàng cho **${p.weekendFocus}** của $title ạ."
        } else {
            "Với nền tảng **$fieldText**, $title có lợi thế rất lớn khi tự tay dựng được sản phẩm chạy thật (MVP) ạ."
        }
        val startMs = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMs = today.plusDays(6).atTime(23, 59).atZone(zoneId).toInstant().toEpochMilli()
        return GoChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = "🚀 Dạ thưa $title, $intro\n\n🌟 **5 Cơ hội & Hướng đi thực tế tôi xin đề xuất**:\n" +
                "1. **Micro-Tool cho sinh viên**: Tiện ích nhắc lịch thi, chia nhóm, hoặc tóm tắt PDF học tập.\n" +
                "2. **Automation / AI Agent nhỏ**: Tự động hóa 1 việc lặp đi lặp lại cho chủ shop hoặc freelancer.\n" +
                "3. **Extension trình duyệt / Plugin**: Giải quyết 1 lỗi khó chịu khi học code hoặc đọc tài liệu.\n" +
                "4. **Cuộc thi Hackathon / Startup**: Tham gia để tìm đồng đội và kiểm chứng ý tưởng nhanh.\n" +
                "5. **Dự án Open-source / Portfolio thực chiến**: Đẩy sản phẩm thật lên GitHub để tạo uy tín.\n\n" +
                "Tôi đã soạn sẵn thẻ mục tiêu **Kiểm chứng 1 ý tưởng trong 7 ngày**, mời $title bấm **Lưu** nếu ưng ý ạ:",
            proposal = GoActionProposal.CreateGoal(
                title = "Kiểm chứng 1 ý tưởng sản phẩm mới",
                scope = GoalScope.WEEKLY,
                startDateMillis = startMs,
                endDateMillis = endMs,
                steps = listOf(
                    "Liệt kê 3 vấn đề khó chịu nhất xung quanh người dùng",
                    "Chọn 1 vấn đề giải được bằng phần mềm/AI đơn giản",
                    "Hỏi ý kiến 5 người xem họ có sẵn sàng dùng thử không",
                    "Dựng bản thử nghiệm (MVP) đầu tiên vào khung giờ ${p.peakHour}h"
                )
            ),
            quickReplies = listOf(
                "Tôi đang mất phương hướng, nên làm gì?",
                "Tạo mục tiêu học tập cho tuần tới",
                "Ghi chú lại: Ý tưởng sản phẩm mới"
            )
        )
    }

    private fun isLateNight(hour: Int, sleepHour: Int, wakeHour: Int): Boolean {
        return if (sleepHour < wakeHour) {
            hour in sleepHour until wakeHour
        } else {
            hour >= sleepHour || hour < wakeHour
        }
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

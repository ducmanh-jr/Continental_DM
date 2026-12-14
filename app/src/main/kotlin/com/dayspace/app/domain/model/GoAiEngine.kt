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
    data class MoodCheckInQuiz(
        val userTitle: String = "cậu chủ"
    ) : GoActionProposal
    data class DailyRitualQuiz(
        val isEvening: Boolean = false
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
                "🌙 Khuya rồi đó $title ơi, phố cũng đã lên đèn dịu lại rồi.\n\n" +
                    "☕ $title uống một ngụm nước ấm, buông màn hình sớm để giấc ngủ ghé qua thật êm nhé.\n" +
                    "🍃 Nếu còn điều gì vương trong suy nghĩ, cứ nhắn nhẹ để em cất giúp $title trước khi chợp mắt."
            hour == p.lowEnergyHour || hour == p.lowEnergyHour + 1 ->
                "🌤️ Chào $title nè, tầm ${p.lowEnergyHour}h nhịp ngày thường trôi chậm lại một chút.\n\n" +
                    "💧 $title đứng dậy vươn vai, nhấp thêm ngụm nước mát cho dễ chịu nhé.\n" +
                    "📖 Giờ này mình không cần vội đâu, $title đọc lướt một bài viết ngắn hoặc thu gọn một việc nhỏ cho nhẹ lòng thôi."
            hour == p.peakHour || hour == p.peakHour + 1 ->
                "✨ Chào $title, giờ vàng ${p.peakHour}h ghé tới rồi nè — tâm trí lúc này trong trẻo và nhẹ nhàng nhất.\n\n" +
                    "🌱 Nếu chưa biết mở đầu từ đâu, $title thử dành 25 phút thật êm cho dự án chính hoặc nhặt một ý tưởng nhỏ cùng em nhé."
            hour in 5..11 ->
                "☀️ Chào buổi sáng $title!\n\n" +
                    "🥐 Sáng nay $title đã ăn sáng và uống chút nước ấm chưa?\n" +
                    "📰 Lúc thảnh thơi bên ly trà, $title đọc qua một bài báo công nghệ hay câu chuyện khởi nghiệp mới cho thêm cảm hứng nhé.\n\n" +
                    "🌿 Xong xuôi mình cùng chọn một việc vừa sức để mở đầu ngày mới thật nhẹ nhàng."
            hour in 12..17 ->
                "🍃 Chào buổi chiều $title!\n\n" +
                    "💧 Trưa nay $title có kịp chợp mắt một lát cho đỡ mỏi không? Nhớ uống thêm nước nhé.\n" +
                    "📝 Chiều nay mình thong thả rà lại vài việc sắp đến hạn, hoặc đọc thêm 15 phút tài liệu mới cho vui."
            else ->
                "🌆 Chào buổi tối $title!\n\n" +
                    "🍵 Tối nay $title dùng bữa ngon miệng chứ? Sau một ngày dài, $title nhớ để đôi mắt nghỉ ngơi khỏi màn hình một lát nhé.\n" +
                    "🕯️ Trước khi đi ngủ, nếu thích thì mình cùng nhìn lại nhẹ nhàng xem hôm nay đã đi qua thế nào nha."
        }

        val weekendHint = if (
            (today.dayOfWeek == DayOfWeek.SATURDAY || today.dayOfWeek == DayOfWeek.SUNDAY) &&
            p.weekendFocus.isNotBlank()
        ) "\n\n🌸 Cuối tuần thong dong lắm, rất hợp để $title dành chừng 30 phút chăm chút cho **${p.weekendFocus}**." else ""

        val greetingReplies = when {
            isLateNight(hour, p.sleepHour, p.wakeHour) || hour >= 18 -> listOf(
                "🕯️ Thiết kế nghi thức sống chậm",
                "🌱 Tạo thói quen mới mỗi ngày",
                "🌸 Kể cho tôi một câu chuyện nhỏ",
                "📋 Tổng kết nhẹ ngày hôm nay"
            )
            hour in 5..11 -> listOf(
                "🎯 Tạo mục tiêu mới",
                "🌱 Tạo thói quen mới mỗi ngày",
                "🌤️ Kiểm tra năng lượng hôm nay",
                "🌸 Kể cho tôi một câu chuyện nhỏ"
            )
            else -> listOf(
                "🎯 Tạo mục tiêu mới",
                "🎨 Ý tưởng sáng tạo hôm nay",
                "🌤️ Kiểm tra năng lượng hôm nay",
                "🌸 Gửi tôi một câu thơ cho dịu buổi chiều"
            )
        }

        return GoChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = "$greetingLine$weekendHint",
            quickReplies = greetingReplies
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
                    "🔒 Góc này là khoảng riêng tư của $title nên em không đọc hay chạm vào nội dung bên trong đâu. $title chạm nhẹ nút dưới đây để mở thẳng **Quyển vở Nhật ký** nhé:"
                } else {
                    "🔒 Để giữ trọn sự riêng tư cho $title, em **không truy cập dữ liệu Quyển vở Nhật ký và Nhật ký ngày** (kể cả khi đã mở khóa PIN 4 số). Nhưng $title cứ chạm nút bên dưới là mở thẳng được ngay:"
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
                    text = "🧭 Em đã chuẩn bị sẵn lối tắt qua **${navTarget.labelVi}** ở dưới rồi, $title chạm nhẹ là tới thẳng ngay nhé:",
                    navigateTarget = navTarget
                )
            }
        }

        // 1. Direction Blueprint for someone feeling lost / without direction
        if (containsAny(lower, "phương hướng", "mông lung", "lạc lối", "chênh vênh", "không biết làm gì", "bắt đầu từ đâu", "chưa có định hướng")) {
            return handleDirectionBlueprint(snapshot, today, zoneId)
        }

        // 1a. Poetic story / gentle verse
        if (containsAny(lower, "câu chuyện", "kể chuyện", "câu thơ", "thơ", "nhẹ lòng")) {
            return handlePoeticStoryOrQuote(snapshot, now)
        }

        // 1a2. Creative spark (non-business, playful & imaginative)
        if (containsAny(lower, "sáng tạo", "thú vị", "làm gì cho vui", "vẽ ý tưởng")) {
            return handleCreativeSpark(snapshot, now)
        }

        // 1a3. Mood & Energy Check-in Quiz (4-row A/B/C/D)
        if (containsAny(lower, "tâm trạng", "năng lượng", "hôm nay thế nào", "cảm thấy", "kiểm tra năng lượng")) {
            return GoChatMessage(
                id = System.currentTimeMillis(),
                isUser = false,
                text = "🌤️ Này $title ơi, hôm nay bên trong lòng $title đang ở trạng thái nào?\n\nChọn nhẹ một đáp án A/B/C/D ở dưới để em gợi ý nhịp phù hợp nhất cho $title nha:",
                proposal = GoActionProposal.MoodCheckInQuiz(userTitle = title),
                quickReplies = listOf(
                    "🎯 Tạo mục tiêu mới",
                    "🌱 Tạo thói quen mới mỗi ngày",
                    "🌸 Kể cho tôi một câu chuyện nhỏ"
                )
            )
        }

        // 1a4. Daily Slow-Living Ritual Quiz (4-row A/B/C/D -> creates Habit)
        if (containsAny(lower, "nghi thức", "sống chậm", "tạo nhịp sống")) {
            val isEve = now.hour >= 18 || isLateNight(now.hour, snapshot.profile.sleepHour, snapshot.profile.wakeHour)
            return GoChatMessage(
                id = System.currentTimeMillis(),
                isUser = false,
                text = "🕯️ Một ngày đẹp thường bắt đầu hoặc khép lại bằng một nghi thức thật dịu dàng.\n\n$title chọn một nhịp nhỏ bên dưới để em lưu thành **Thói quen** đồng hành nhé:",
                proposal = GoActionProposal.DailyRitualQuiz(isEvening = isEve),
                quickReplies = listOf(
                    "🎯 Tạo mục tiêu mới",
                    "🌤️ Kiểm tra năng lượng hôm nay"
                )
            )
        }

        // 1b. Focus / Deep Work Challenge ("tập trung", "pomodoro", "15 phút", "25 phút", "thử thách")
        if (containsAny(lower, "tập trung", "pomodoro", "deep work", "15 phút", "25 phút", "thử thách")) {
            val pendingTitle = snapshot.tasks.firstOrNull { it.status != TaskStatus.DONE.name }?.title
                ?: "Nghiên cứu & thực hành ${snapshot.profile.focusField.ifBlank { "dự án" }}"
            return GoChatMessage(
                id = System.currentTimeMillis(),
                isUser = false,
                text = "⏱️ Em đã sắp sẵn **Phiên tập trung** với đầu việc gợi ý bên dưới rồi. $title chọn 15 hay 25 phút rồi bấm **Bắt đầu ngay** để vào nhịp thật êm nhé:",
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
                text = "🎲 Em vừa rút ngẫu nhiên **1 bài toán thực tế** để $title xem thử có dựng được bản nháp (MVP) không. Nếu chưa hợp ý, $title bấm **Đổi ý tưởng**, hoặc lưu thẳng thành Mục tiêu nhé:",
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
                text = "🎯 Em bày sẵn vài câu hỏi nhỏ ở dưới để $title chọn phạm vi, thời hạn và nhịp thực hiện. Chọn xong là em gói gọn thành **Mục tiêu** cho $title ngay:",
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
                text = "🌱 $title chọn nhẹ tần suất và khung biểu đồ ở dưới nhé, em sẽ thiết lập **Thói quen** mới để đồng hành cùng $title mỗi ngày:",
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
            "🌷 Câu vừa rồi em chưa hiểu trọn ý của $title lắm.\n\n" +
                "$title thử chọn nhẹ một trong mấy gợi ý dưới đây để mình trò chuyện tiếp nha:\n\n" +
                "🌿 **Tâm tình**: *\"Kể cho tôi một câu chuyện nhỏ\"*\n" +
                "🎨 **Sáng tạo**: *\"Hôm nay có ý tưởng sáng tạo nào hay không?\"*\n" +
                "📋 **Nhịp ngày**: *\"Nhịp ngày hôm nay nên trôi thế nào?\"*",
            quickReplies = listOf(
                "Kể cho tôi một câu chuyện nhỏ",
                "Hôm nay có ý tưởng sáng tạo nào hay không?",
                "Nhịp ngày hôm nay nên trôi thế nào?"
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
            text = "🌿 Ai rồi cũng có những ngày mây mù che lối như thế mà $title, mình chẳng cần phải vội vàng tìm hết câu trả lời ngay đâu.\n\n" +
                "🍃 Coi như mình đi dạo một vòng thật chậm với **Lộ trình Định hướng 7 ngày** dựa trên **$fieldText** và điều $title hướng tới là **$goalText** nhé:\n\n" +
                "1️⃣ **Ngày 1–2 · Nhặt một điều nhỏ xíu**:\n" +
                "Để ý quanh mình có 3 điều gì hay khiến mọi người hơi bất tiện, rồi chọn **1 điều nhỏ nhất** thôi.\n\n" +
                "2️⃣ **Ngày 3–5 · Thử phác một nét nhẹ**:\n" +
                "Tầm ${p.peakHour}h mỗi ngày dành chừng 45 phút thật êm để dựng thử một giải pháp nhỏ xíu.\n\n" +
                "3️⃣ **Ngày 6–7 · Lắng nghe như kể chuyện**:\n" +
                "Gửi cho **3 người bạn** dùng thử và nghe cảm nhận — chính những lời chia sẻ đó sẽ mở ra con đường tiếp theo.\n\n" +
                "🌸 Em gói sẵn thẻ mục tiêu nhẹ nhàng ở dưới rồi, lúc nào thấy sẵn sàng $title bấm **Lưu** nhé:",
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
                "Kể cho tôi một câu chuyện nhỏ",
                "Hôm nay có ý tưởng sáng tạo nào hay không?",
                "Nhịp ngày hôm nay nên trôi thế nào?"
            )
        )
    }

    private fun handlePoeticStoryOrQuote(
        snapshot: GoContextSnapshot,
        now: LocalDateTime
    ): GoChatMessage {
        val title = snapshot.profile.userTitle.ifBlank { "cậu chủ" }
        val quote = pickQuote(snapshot)
        val stories = listOf(
            "🌧️ Có một người làm vườn già từng nói:\n“Cây không lớn lên nhờ mình kéo ngọn, cây lớn lên nhờ những buổi sớm tưới vừa đủ nước và để đất tự thở.”\n\n🍃 Mình cũng thế thôi $title ạ, có những ngày chẳng cần phải vội nở hoa — chỉ cần giữ cho lòng mình yên và bước từng bước nhỏ là đã đẹp rồi.",
            "🕯️ Người thợ gốm mỗi lần nặn một chiếc bình đều xoay bàn quay thật chậm.\nVì chỉ cần vội một nhịp tay, đất sẽ nghiêng; còn điềm tĩnh giữ nhịp, hình hài tự khắc tròn đầy.\n\n🌸 Hôm nay của $title cũng vậy, cứ thong thả mà làm từng chút một nhé.",
            "🌊 Sóng ngoài khơi có lúc xô cao, có lúc chỉ lăn tăn chạm bờ cát.\nNhưng biển chưa bao giờ tự trách mình vì những khoảng lặng.\n\n🌿 Nếu hôm nay $title thấy lòng hơi chùng xuống, cứ coi đó là một nhịp nghỉ dịu dàng giữa bản nhạc dài nha."
        )
        val seed = (now.dayOfYear + now.hour + (System.currentTimeMillis() / 1000L).toInt())
        val story = stories[seed.mod(stories.size)]
        return reply(
            "$story\n\n✨ *“${quote.text}”* — ${quote.author}",
            quickReplies = listOf(
                "Hôm nay có ý tưởng sáng tạo nào hay không?",
                "Nhịp ngày hôm nay nên trôi thế nào?",
                "Ghi chú lại: Điều làm mình mỉm cười hôm nay"
            )
        )
    }

    private fun handleCreativeSpark(
        snapshot: GoContextSnapshot,
        now: LocalDateTime
    ): GoChatMessage {
        val p = snapshot.profile
        val title = p.userTitle.ifBlank { "cậu chủ" }
        val fieldHint = p.focusField.ifBlank { "công nghệ" }
        val sparks = listOf(
            "🎨 **Vẽ một khung cảnh bằng 3 câu ngắn**:\nMở Ghi chú và tả lại khoảnh khắc đẹp nhất $title thấy từ sáng tới giờ — sau này đọc lại sẽ thấy lòng ấm lắm.",
            "🧩 **Nghĩ một món đồ chơi nhỏ từ $fieldHint**:\nVí dụ một trang web chỉ làm đúng 1 việc dễ thương: đếm ngược tới cuối tuần hoặc phát tiếng mưa rơi khi học.",
            "📷 **Săn 1 góc ánh sáng lạ**:\nDành 5 phút chụp lại một góc nắng, ly nước hay hàng cây bên cửa sổ rồi cất vào Bộ sưu tập.",
            "✍️ **Viết một bức thư cho chính mình sau 30 ngày**:\nChỉ 4–5 dòng nhắn nhủ nhẹ nhàng, không áp lực, như kể chuyện cho một người bạn thân."
        )
        val seed = (now.dayOfYear + now.hour + (System.currentTimeMillis() / 1000L).toInt())
        val picked = sparks[seed.mod(sparks.size)]
        val pickedTitle = picked.substringAfter("**").substringBefore("**").ifBlank { "Thử nghiệm sáng tạo nhỏ" }
        return GoChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = "✨ Hôm nay mình thử đổi gió một chút với một ý tưởng sáng tạo thật nhẹ nha $title:\n\n$picked\n\n🌸 Nếu thấy vui, $title có thể lưu thành một việc nhỏ để thử trong ngày nhé:",
            proposal = GoActionProposal.CreateTask(
                title = pickedTitle,
                priority = TaskPriority.LOW,
                dueAtMillis = now.toLocalDate().atTime(p.peakHour.coerceIn(0, 23), 0)
                    .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            ),
            quickReplies = listOf(
                "Kể cho tôi một câu chuyện nhỏ",
                "Hôm nay có ý tưởng sáng tạo nào hay không?",
                "Nhịp ngày hôm nay nên trôi thế nào?"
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
                sb.append("🌙 Đã qua giờ nghỉ (${p.sleepHour}h) rồi đó $title.\n$title lướt nhẹ qua mấy việc bên dưới rồi đi ngủ sớm cho êm giấc nhé:\n\n")
            hour == p.lowEnergyHour || hour == p.lowEnergyHour + 1 ->
                sb.append("🌤️ Tầm ${p.lowEnergyHour}h nhịp ngày hơi dịu xuống rồi.\nEm lọc sẵn vài việc nhẹ nhàng để $title làm thong thả nhé:\n\n")
            hour == p.peakHour || hour == p.peakHour + 1 ->
                sb.append("✨ Đang ở **giờ vàng ${p.peakHour}h** rồi nè $title.\nLúc này tâm trí sáng rõ lắm, mình ưu tiên việc chính bên dưới nhé:\n\n")
            else ->
                sb.append("📋 Em tổng hợp nhẹ bức tranh hôm nay để $title dễ nhìn qua nè:\n\n")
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
                sb.append("\n💡 **Gợi ý thêm để $title tận dụng trọn vẹn ngày hôm nay**:\n")
                suggestedTasks.forEach { s -> sb.append("• $s\n") }
                autoTaskProposal = GoActionProposal.CreateTask(
                    title = suggestedTasks.first(),
                    priority = TaskPriority.MEDIUM,
                    dueAtMillis = today.atTime(p.peakHour.coerceIn(0, 23), 0).atZone(zoneId).toInstant().toEpochMilli()
                )
            }
        } else if (overdueTasks.isEmpty()) {
            sb.append("🍃 Danh sách việc hôm nay của $title đang rất thoáng.\n\n")
            sb.append("✨ Để ngày trôi qua thêm ý nghĩa, em gợi ý nhẹ **${suggestedTasks.size} việc nhỏ** hợp với khung giờ này:\n\n")
            suggestedTasks.forEachIndexed { idx, s ->
                sb.append("${idx + 1}. $s\n")
            }
            sb.append("\n🌸 Nếu thấy hợp lòng, $title bấm **Lưu & Thực hiện** cho việc đầu tiên nhé:")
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
            sb.append("\n\n📱 *Nhắc nhẹ*: Hôm nay $title dùng điện thoại ${snapshot.todayUsageMinutes / 60}g ${snapshot.todayUsageMinutes % 60}p rồi đấy, $title hạn chế bớt một chút và cho mắt nghỉ 5 phút nhé.")
        }

        return GoChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = sb.toString().trim(),
            proposal = autoTaskProposal,
            navigateTarget = GoNavigationTarget.TASKS,
            quickReplies = listOf(
                "Thêm việc: ${suggestedTasks.getOrElse(1) { "Thực hành 30 phút" }}",
                "Kể cho tôi một câu chuyện nhỏ",
                "Hôm nay có ý tưởng sáng tạo nào hay không?"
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
                text = "🎯 Hiện $title chưa mở mục tiêu nào hết.\n\n" +
                    "🌿 Để bắt đầu thật êm mà vẫn có thành quả, em gợi ý **3 hướng nhẹ nhàng** này nhé:\n\n" +
                    "1. **Xây 1 sản phẩm nhỏ (MVP) giải quyết 1 vấn đề thực tế** (7 ngày)\n" +
                    "2. **Nâng cấp kỹ năng cốt lõi mỗi ngày 45 phút** (Tuần này)\n" +
                    "3. **Khảo sát 5 người dùng thật cho $focusLabel**\n\n" +
                    "✨ Em chuẩn bị sẵn mẫu đầu tiên ở dưới rồi, $title bấm **Lưu** nếu thấy ưng nhé:",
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
                    "Kể cho tôi một câu chuyện nhỏ",
                    "Hôm nay có ý tưởng sáng tạo nào hay không?",
                    "Tạo mục tiêu học tập cho tuần tới"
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
        sb.append("\n💡 *Nhắn nhỏ*: Mỗi ngày chỉ cần nhích thêm một bước nhỏ thôi là $title đã tiến gần hơn tới vạch đích rồi.")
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
            text = "✨ Mình dựng sẵn thẻ mục tiêu kèm các bước làm và gắn lên Lịch tháng cho $title rồi nè. $title xem qua rồi bấm **Lưu** nha:",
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
            text = "🌱 Mình soạn sẵn thẻ thói quen mới cho $userTitle rồi nè. Cứ đều tay mỗi ngày một chút là khác biệt rõ liền — $userTitle bấm **Lưu** nha:",
            proposal = GoActionProposal.CreateHabit(title = title, chartScope = chartScope)
        )
    }

    private fun handleCheckHabitIntent(lower: String, snapshot: GoContextSnapshot, todayKey: String): GoChatMessage {
        val title = snapshot.profile.userTitle.ifBlank { "cậu chủ" }
        val doneIds = snapshot.habitRecords.filter { it.dateKey == todayKey && it.completed }.map { it.habitId }.toSet()
        val match = snapshot.habits.firstOrNull { it.id !in doneIds && lower.contains(it.title.lowercase()) }
            ?: snapshot.habits.firstOrNull { it.id !in doneIds }
            ?: return reply(
                "🎉 Đỉnh quá $title ơi, nay tích hết sạch thói quen rồi nè!\n\nCứ giữ nhịp đều đặn như vậy nhé, hôm nay coi như trọn vẹn phần kỷ luật rồi đó.",
                quickReplies = listOf("Tổng kết hôm nay", "Hôm nay tôi phải làm gì?")
            )

        return GoChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = "👏 Quá ổn luôn! $title bấm xác nhận ở dưới để mình tích xong **${match.title}** cho hôm nay nha, giữ chuỗi đều tay nè:",
            proposal = GoActionProposal.CheckHabitToday(habitId = match.id, habitTitle = match.title)
        )
    }

    private fun handleCompleteTaskIntent(lower: String, snapshot: GoContextSnapshot): GoChatMessage {
        val title = snapshot.profile.userTitle.ifBlank { "cậu chủ" }
        val pending = snapshot.tasks.filter { it.status != TaskStatus.DONE.name }
        val match = pending.firstOrNull { lower.contains(it.title.lowercase()) }
            ?: pending.firstOrNull()
            ?: return reply(
                "🎉 Hiện tại $title chẳng còn việc nào bị kẹt nữa đâu! Tranh thủ lúc rảnh này đọc 1 bài viết hay hoặc thư giãn một chút cho thoải mái nha.",
                quickReplies = listOf("Gợi ý cơ hội phát triển", "Bốc ý tưởng khởi nghiệp")
            )

        return GoChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = "🏆 Ngon lành, xong thêm một việc nữa rồi! $title bấm xác nhận ở dưới để mình đánh dấu hoàn thành **${match.title}** nha:",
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
            text = "📝 Mình soạn sẵn đầu việc mới với giờ nhắc hợp lý cho $userTitle rồi nè. $userTitle ngó qua rồi bấm **Lưu** nha:",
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
            text = "📅 Mình lên sẵn lịch dự kiến lúc **${"%02d:%02d".format(hour, min)} ngày ${date.dayOfMonth}/${date.monthValue}** cho $userTitle rồi nè. Kiểm tra tên sự kiện rồi bấm **Lưu** để ghim lên Lịch nhé:",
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
            text = "💸 Mình chia sẵn khoản **${formatMoney(amount)}** vào mục **$category** cho $userTitle rồi nha. Bấm **Lưu** là vào Sổ chi tiêu ngay:",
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
            text = "🗒️ Mình gói gọn thành thẻ ghi chú mới cho $userTitle rồi nè. Bấm **Lưu** để cất vào Ghi chú, mai mốt tìm lại là có liền:",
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
            "💰 Tháng ${today.monthValue} này $title đã chi tổng cộng **${formatMoney(total)}** qua ${monthExpenses.size} giao dịch.$topNote\n\n" +
                "Lúc nào phát sinh khoản mới, $title cứ nhắn tự nhiên kiểu *\"Vừa ăn sáng 35k\"* hay *\"Đổ xăng 50k\"* là mình ghi giúp liền.",
            quickReplies = listOf("Mở sổ chi tiêu", "Hôm nay tôi phải làm gì?")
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
            return reply(
                "📅 Trong ${if (daysAhead == 7L) "7 ngày tới" else "hôm nay"}, lịch của $title đang trống trơn, chưa có hẹn nào hết.\n\n" +
                    "Khoảng thời gian này rất đẹp để $title học sâu, đọc thêm tài liệu hoặc đẩy tiến độ dự án cá nhân — cần hẹn giờ nào cứ nhắn mình đặt giúp nha.",
                quickReplies = listOf("Sắp xếp lịch hôm nay", "Bắt đầu tập trung 25 phút")
            )
        }
        val sb = StringBuilder("📅 **Lịch sắp tới của $title (${upcoming.size} sự kiện)**:\n\n")
        upcoming.take(6).forEach { ev ->
            val dt = Instant.ofEpochMilli(ev.startMillis).atZone(zoneId).toLocalDateTime()
            sb.append("• `${dt.dayOfMonth}/${dt.monthValue} ${"%02d:%02d".format(dt.hour, dt.minute)}` — ${ev.title}\n")
        }
        sb.append("\n$title nhớ để ý giờ hẹn để chuẩn bị cho thong thả nha!")
        return reply(sb.toString().trim(), quickReplies = listOf("Sắp xếp lịch hôm nay", "Hôm nay tôi phải làm gì?"))
    }

    private fun handleNotesQuery(lower: String, snapshot: GoContextSnapshot): GoChatMessage {
        val title = snapshot.profile.userTitle.ifBlank { "cậu chủ" }
        val activeNotes = snapshot.notes.filter { !it.isTrashed }
        if (activeNotes.isEmpty()) {
            return reply(
                "🗒️ Hiện $title chưa lưu ghi chú nào cả.\n\n" +
                    "Lúc nào chợt nảy ra ý hay hay đọc được câu tâm đắc, $title cứ nhắn *\"Ghi chú lại: ...\"* là mình cất gọn giúp liền.",
                quickReplies = listOf("Bốc ý tưởng khởi nghiệp", "Hôm nay tôi phải làm gì?")
            )
        }
        val starred = activeNotes.filter { it.isStarred }
        val list = if (starred.isNotEmpty() && !lower.contains("tất cả")) starred else activeNotes
        val sb = StringBuilder("🗒️ **Ghi chú gần đây của $title**:\n\n")
        list.take(4).forEach { n ->
            sb.append("• **${n.title}**: ${n.content.take(70).replace('\n', ' ')}\n")
        }
        sb.append("\nNếu muốn xem hết hoặc sửa chi tiết thì bấm nút dưới để mình dẫn qua mục Ghi chú luôn nha.")
        return reply(sb.toString().trim(), quickReplies = listOf("Mở ghi chú", "Bốc ý tưởng khởi nghiệp"))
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
            "📊 **Tổng kết ngày ${today.dayOfMonth}/${today.monthValue} của $title**:\n" +
                "• Việc đã hoàn thành: **$doneToday** việc (còn $pendingCount việc)\n" +
                "• Thói quen đã giữ: **$doneHabits/${snapshot.habits.size}**\n\n" +
                "✨ *“${quote.text}”* — ${quote.author}\n\n" +
                "Hôm nay $title đã cố gắng nhiều rồi. Uống một ngụm nước ấm, thả lỏng đôi mắt rồi nghỉ ngơi sớm để mai giữ phong độ nhé!",
            quickReplies = listOf("Hôm nay tôi phải làm gì?", "Tạo mục tiêu mới")
        )
    }

    private fun handleMotivationAndAntiProcrastination(snapshot: GoContextSnapshot): GoChatMessage {
        val title = snapshot.profile.userTitle.ifBlank { "cậu chủ" }
        val pending = snapshot.tasks.filter { it.status != TaskStatus.DONE.name }
            .sortedBy { priorityRank(it.priority) }
            .firstOrNull()
        val quote = pickQuote(snapshot)
        val trick = if (pending != null) {
            "☕ Mình thử cách này thật nhẹ nhé $title:\nĐừng nghĩ tới chuyện phải làm xong cả **“${pending.title}”**, $title chỉ cần mở ra làm đúng **2 phút** thôi.\n\n🍃 Hết 2 phút đó $title toàn quyền dừng lại, nhấp ngụm trà hoặc nghỉ ngơi 5 phút cho thoải mái."
        } else {
            "🍃 Nếu lòng đang hơi mỏi, $title cứ đứng dậy đi dạo một vòng, uống ly nước mát hoặc nghe một bản nhạc dịu rồi quay lại sau nhé."
        }
        return reply(
            "🌸 Ai cũng có những ngày chùng xuống như thế mà $title, mình cứ dịu dàng với bản thân một chút nha.\n\n$trick\n\n✨ *“${quote.text}”* — ${quote.author}",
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
            "Cuối tuần chính là thời điểm vàng cho **${p.weekendFocus}** của $title đó."
        } else {
            "Với nền tảng **$fieldText**, $title có lợi thế rất lớn khi có thể tự tay dựng được sản phẩm chạy thật (MVP)."
        }
        val startMs = today.atStartOfDay(zoneId).toInstant().toEpochMilli()
        val endMs = today.plusDays(6).atTime(23, 59).atZone(zoneId).toInstant().toEpochMilli()
        return GoChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = "🚀 $intro\n\n🌟 **5 Cơ hội & Hướng đi thực tế mình gợi ý cho $title nè**:\n" +
                "1. **Micro-Tool cho sinh viên**: Tiện ích nhắc lịch thi, chia nhóm, hoặc tóm tắt PDF học tập.\n" +
                "2. **Automation / AI Agent nhỏ**: Tự động hóa 1 việc lặp đi lặp lại cho chủ shop hoặc freelancer.\n" +
                "3. **Extension trình duyệt / Plugin**: Giải quyết 1 lỗi khó chịu khi học code hoặc đọc tài liệu.\n" +
                "4. **Cuộc thi Hackathon / Startup**: Tham gia để tìm đồng đội và kiểm chứng ý tưởng nhanh.\n" +
                "5. **Dự án Open-source / Portfolio thực chiến**: Đẩy sản phẩm thật lên GitHub để tạo uy tín.\n\n" +
                "Mình soạn sẵn thẻ mục tiêu **Kiểm chứng 1 ý tưởng trong 7 ngày** ở dưới, nếu thấy hợp thì $title bấm **Lưu** nha:",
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

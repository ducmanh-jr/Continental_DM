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
                "Chào buổi khuya $title! Đã muộn rồi, $title nhớ uống một ngụm nước ấm và gác lại màn hình sớm để giữ sức cho ngày mai nhé.\n" +
                    "Nếu vẫn còn điều gì vương vấn trong đầu, tôi đã sẵn sàng giúp $title chốt nhanh 1 việc nhẹ cho sáng mai hoặc lưu lại một ý tưởng trước khi đi ngủ."
            hour == p.lowEnergyHour || hour == p.lowEnergyHour + 1 ->
                "Chào $title! Tầm ${p.lowEnergyHour}h nhịp năng lượng thường hơi chùng xuống — $title nhớ đứng dậy vươn vai và uống thêm một ly nước nhé.\n" +
                    "Thay vì ép mình làm việc nặng, $title có thể đọc nhanh 1 bài báo ngắn 10 phút hoặc dọn gọn 1 đầu việc nhỏ để lấy lại đà."
            hour == p.peakHour || hour == p.peakHour + 1 ->
                "Chào $title! Đã vào khung giờ vàng ${p.peakHour}h rồi — lúc này đầu óc đang sắc bén nhất, rất hợp để $title bắt tay ngay vào việc quan trọng nhất trong ngày.\n" +
                    "Nếu $title chưa chọn được việc mở màn, tôi gợi ý $title thử dành 25 phút tập trung cho dự án chính hoặc bốc một bài toán thực tế để khởi động."
            hour in 5..11 ->
                "Chào buổi sáng $title! Sáng nay $title đã ăn sáng và uống đủ nước chưa? Nếu có thời gian, $title hãy đọc qua một bài báo công nghệ hoặc tin tức khởi nghiệp mới để nạp thêm góc nhìn nhé.\n" +
                    "Khi đã sẵn sàng, tôi gợi ý $title chốt 1 đầu việc trọng tâm nhất cho buổi sáng để cả ngày trôi chảy."
            hour in 12..17 ->
                "Chào buổi chiều $title! Không biết trưa nay $title đã kịp nghỉ ngơi một chút chưa? Đừng quên uống thêm nước để giữ tỉnh táo cho nửa ngày còn lại nhé.\n" +
                    "Chiều nay $title có thể rà lại các việc sắp đến hạn, hoàn thành 1 đầu việc vừa sức hoặc dành 15 phút đọc tài liệu chuyên môn."
            else ->
                "Chào buổi tối $title! Tối nay $title đã ăn tối và thư giãn một chút chưa? Sau một ngày dài, $title nhớ cho mắt nghỉ ngơi khỏi màn hình xen kẽ nhé.\n" +
                    "Trước khi kết thúc ngày, tôi có thể giúp $title tổng kết nhanh những việc đã xong hôm nay hoặc chuẩn bị trước 1 mục tiêu nhỏ cho ngày mai."
        }

        val weekendHint = if (
            (today.dayOfWeek == DayOfWeek.SATURDAY || today.dayOfWeek == DayOfWeek.SUNDAY) &&
            p.weekendFocus.isNotBlank()
        ) "\nCuối tuần khá thong thả, rất hợp để $title dành khoảng 30 phút cho **${p.weekendFocus}**." else ""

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
                    "🔒 Để đảm bảo riêng tư cho $title, tôi không đọc hay can thiệp vào nội dung bên trong Nhật ký. $title chỉ cần chạm vào nút bên dưới là sẽ mở thẳng tới **Quyển vở Nhật ký** để viết ngay:"
                } else {
                    "🔒 Để giữ sự riêng tư tuyệt đối cho $title, tôi **không truy cập dữ liệu Quyển vở Nhật ký và Nhật ký ngày** (kể cả khi đã mở khóa PIN 4 số). Tuy nhiên $title vẫn có thể mở trực tiếp ngay bên dưới:"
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
                    text = "🧭 Tôi đã mở sẵn lối tắt dẫn thẳng tới **${navTarget.labelVi}** cho $title rồi đây. $title chỉ cần chạm vào nút bên dưới để chuyển sang ngay mà không cần tìm thủ công:",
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
                text = "⏱️ Tôi đã chuẩn bị sẵn **Phiên tập trung** cho $title với đầu việc gợi ý ngay bên dưới. $title chỉ cần chọn thời lượng phù hợp (15 hoặc 25 phút) rồi bấm **Bắt đầu ngay** để vào guồng nhé:",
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
                text = "🎲 Tôi vừa rút ngẫu nhiên **1 bài toán thực tế** để $title tham khảo làm thử nghiệm (MVP). Nếu chưa ưng góc nhìn này, $title cứ bấm **Đổi ý tưởng** ngay trên thẻ, hoặc chuyển thẳng thành Mục tiêu để triển khai nhé:",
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
                text = "🎯 Tôi đã bày sẵn các câu hỏi nhanh bên dưới để $title chọn phạm vi, thời hạn và nhịp thực hiện. Xong bước này tôi sẽ đóng gói thành **Mục tiêu** hoàn chỉnh cho $title ngay:",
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
                text = "🌱 $title chọn nhanh tần suất và khung hiển thị biểu đồ ở bên dưới nhé, tôi sẽ thiết lập ngay **Thói quen** mới và gắn vào lịch theo dõi cho $title:",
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
            "Tôi chưa nắm hết ý của $title ở câu vừa rồi, nhưng $title có thể thử một trong các hướng sau để tôi hỗ trợ ngay:\n" +
                "• **Định hướng**: *\"Tôi đang mất phương hướng, nên làm gì?\"*\n" +
                "• **Việc & Mục tiêu**: *\"Hôm nay tôi phải làm gì?\"*, *\"Tạo mục tiêu học tập tuần tới\"*\n" +
                "• **Cơ hội & Ý tưởng**: *\"Gợi ý cơ hội phát triển\"*\n\n" +
                "$title cứ chọn nhanh một gợi ý bên dưới hoặc nhắn tự nhiên theo ý mình nhé.",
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
            text = "Khi cảm thấy mông lung chưa rõ phương hướng, điều dễ khiến mình kẹt nhất là cố nghĩ quá xa cùng lúc. Tôi đã soạn sẵn cho $title **Lộ trình Định hướng 7 ngày** bám sát nền tảng **$fieldText** và đích đến **$goalText**:\n\n" +
                "1. **Ngày 1–2 (Chốt 1 vấn đề thật)**: Quan sát và ghi lại đúng 3 việc khiến bản thân hoặc mọi người xung quanh thấy phiền nhất, rồi chọn **1 vấn đề nhỏ nhất**.\n" +
                "2. **Ngày 3–5 (Làm 1 bản thử nhỏ)**: Dành khung giờ tập trung cao nhất (${p.peakHour}h) mỗi ngày 45 phút để dựng 1 giải pháp hoặc sản phẩm tối giản.\n" +
                "3. **Ngày 6–7 (Kiểm chứng thực tế)**: Đưa cho **3 người thật** dùng thử hoặc đọc qua — phản hồi của họ chính là la bàn chỉ hướng tiếp theo.\n\n" +
                "Tôi đã đóng gói sẵn thẻ mục tiêu **Chốt phương hướng 7 ngày** ở dưới, $title bấm **Lưu** là bắt đầu chạy ngay được:",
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
                sb.append("Đã quá giờ nghỉ ngơi thường lệ (${p.sleepHour}h) rồi đó $title. $title xem nhanh qua các đầu việc bên dưới rồi nghỉ sớm để giữ sức nhé:\n\n")
            hour == p.lowEnergyHour || hour == p.lowEnergyHour + 1 ->
                sb.append("Tầm ${p.lowEnergyHour}h thường dễ xuống nhịp — tôi đã lọc trước những việc nhẹ nhàng để $title khởi động êm ái:\n\n")
            hour == p.peakHour || hour == p.peakHour + 1 ->
                sb.append("Đã vào **khung giờ vàng ${p.peakHour}h** tập trung nhất của $title rồi! Đây là lúc đẹp nhất để $title dồn sức cho việc trọng tâm sau:\n\n")
            else ->
                sb.append("Tôi đã tổng hợp nhanh bức tranh công việc hôm nay và vài gợi ý thiết thực cho $title:\n\n")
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
            sb.append("Hiện danh sách việc của $title đang khá thông thoáng. Để không trôi qua khoảng thời gian đẹp này, tôi đề xuất sẵn **${suggestedTasks.size} nhiệm vụ** hợp nhất với khung giờ hiện tại:\n\n")
            suggestedTasks.forEachIndexed { idx, s ->
                sb.append("${idx + 1}. $s\n")
            }
            sb.append("\nNếu $title thấy hợp lý với nhiệm vụ đầu tiên, cứ bấm **Lưu & Thực hiện** ngay bên dưới nhé:")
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
            sb.append("\n\n📱 *Nhắc nhẹ*: Hôm nay $title đã dùng máy ${snapshot.todayUsageMinutes / 60}g ${snapshot.todayUsageMinutes % 60}p rồi, nhớ cho mắt nghỉ 5 phút và uống thêm ngụm nước nhé.")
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
                text = "🎯 Hiện $title chưa có mục tiêu nào đang mở. Để bắt nhịp nhanh mà không bị ngợp, tôi gợi ý **3 hướng mục tiêu thực chiến nhất** ngay lúc này:\n" +
                    "1. **Xây 1 sản phẩm nhỏ (MVP) giải quyết 1 vấn đề thực tế** (7 ngày)\n" +
                    "2. **Nâng cấp kỹ năng cốt lõi mỗi ngày 45 phút** (Tuần này)\n" +
                    "3. **Khảo sát 5 người dùng thật cho $focusLabel**\n\n" +
                    "Tôi đã chuẩn bị sẵn mẫu mục tiêu đầu tiên kèm các bước rõ ràng, $title bấm **Lưu** để khởi động nhé:",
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
            text = "✨ Tôi đã dựng sẵn thẻ mục tiêu kèm các bước hành động cụ thể và gắn lịch hiển thị lên Lịch tháng cho $title rồi. $title xem qua rồi bấm **Lưu** để bắt đầu nhé:",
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
            text = "🌱 Tôi đã chuẩn bị sẵn thẻ thói quen mới cho $userTitle đây. Giữ đều mỗi ngày một chút sẽ tạo ra khác biệt lớn — $userTitle bấm **Lưu** để thêm vào danh sách theo dõi nhé:",
            proposal = GoActionProposal.CreateHabit(title = title, chartScope = chartScope)
        )
    }

    private fun handleCheckHabitIntent(lower: String, snapshot: GoContextSnapshot, todayKey: String): GoChatMessage {
        val title = snapshot.profile.userTitle.ifBlank { "cậu chủ" }
        val doneIds = snapshot.habitRecords.filter { it.dateKey == todayKey && it.completed }.map { it.habitId }.toSet()
        val match = snapshot.habits.firstOrNull { it.id !in doneIds && lower.contains(it.title.lowercase()) }
            ?: snapshot.habits.firstOrNull { it.id !in doneIds }
            ?: return reply(
                "🎉 Tuyệt vời quá $title ơi, tất cả thói quen hôm nay đều đã được tích hoàn thành hết rồi!\n\n$title cứ giữ vững phong độ đều đặn như vậy nhé, hôm nay phần kỷ luật coi như đã trọn vẹn.",
                quickReplies = listOf("Tổng kết hôm nay", "Hôm nay tôi phải làm gì?")
            )

        return GoChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = "👏 Tuyệt vời! $title bấm xác nhận ngay bên dưới để tôi tích hoàn thành **${match.title}** cho hôm nay nhé, giữ chuỗi đều tay luôn nào:",
            proposal = GoActionProposal.CheckHabitToday(habitId = match.id, habitTitle = match.title)
        )
    }

    private fun handleCompleteTaskIntent(lower: String, snapshot: GoContextSnapshot): GoChatMessage {
        val title = snapshot.profile.userTitle.ifBlank { "cậu chủ" }
        val pending = snapshot.tasks.filter { it.status != TaskStatus.DONE.name }
        val match = pending.firstOrNull { lower.contains(it.title.lowercase()) }
            ?: pending.firstOrNull()
            ?: return reply(
                "🎉 Hiện tại $title không còn đầu việc nào đang dang dở nữa! $title có thể tận dụng lúc rảnh này để đọc thêm 1 bài viết hay, hoặc nghỉ ngơi thư giãn một chút nhé.",
                quickReplies = listOf("Gợi ý cơ hội phát triển", "Bốc ý tưởng khởi nghiệp")
            )

        return GoChatMessage(
            id = System.currentTimeMillis(),
            isUser = false,
            text = "🏆 Chúc mừng $title đã xử lý xong thêm một đầu việc nữa! $title bấm xác nhận bên dưới để tôi đánh dấu hoàn thành **${match.title}** nhé:",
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
            text = "📝 Tôi đã soạn sẵn đầu việc mới và gắn khung giờ nhắc phù hợp cho $userTitle rồi đây. $userTitle kiểm tra nhanh rồi bấm **Lưu** để đưa vào danh sách nhé:",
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
            text = "📅 Tôi đã lên sẵn lịch dự kiến lúc **${"%02d:%02d".format(hour, min)} ngày ${date.dayOfMonth}/${date.monthValue}** cho $userTitle. $userTitle xem lại tên sự kiện rồi bấm **Lưu** để ghim lên Lịch nhé:",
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
            text = "💸 Tôi đã phân loại sẵn khoản chi **${formatMoney(amount)}** vào nhóm **$category** cho $userTitle rồi. $userTitle bấm **Lưu** để ghi ngay vào Sổ chi tiêu nhé:",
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
            text = "🗒️ Tôi đã gom gọn nội dung thành thẻ ghi chú mới cho $userTitle rồi đây. $userTitle bấm **Lưu** để cất ngay vào mục Ghi chú, sau cần tra lại là thấy liền:",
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
            "💰 Trong tháng ${today.monthValue} này, $title đã chi tổng cộng **${formatMoney(total)}** qua ${monthExpenses.size} giao dịch.$topNote\n\n" +
                "Nếu muốn ghi nhanh khoản mới phát sinh, $title cứ nhắn tự nhiên kiểu *\"Vừa ăn sáng 35k\"* hoặc *\"Vừa đổ xăng 50k\"* là tôi tự phân loại và lưu giúp ngay.",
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
                "📅 Trong ${if (daysAhead == 7L) "7 ngày tới" else "hôm nay"}, lịch của $title đang hoàn toàn trống, chưa có cuộc hẹn nào.\n\n" +
                    "Khoảng trống này rất đẹp để $title dành cho việc học sâu, đọc thêm tài liệu hoặc đẩy tiến độ dự án cá nhân — nếu cần tôi đặt lịch nhắc giờ nào, $title cứ nhắn nhé.",
                quickReplies = listOf("Sắp xếp lịch hôm nay", "Bắt đầu tập trung 25 phút")
            )
        }
        val sb = StringBuilder("📅 **Lịch sắp tới của $title (${upcoming.size} sự kiện)**:\n\n")
        upcoming.take(6).forEach { ev ->
            val dt = Instant.ofEpochMilli(ev.startMillis).atZone(zoneId).toLocalDateTime()
            sb.append("• `${dt.dayOfMonth}/${dt.monthValue} ${"%02d:%02d".format(dt.hour, dt.minute)}` — ${ev.title}\n")
        }
        sb.append("\n$title nhớ xem trước giờ hẹn để chủ động chuẩn bị nhé!")
        return reply(sb.toString().trim(), quickReplies = listOf("Sắp xếp lịch hôm nay", "Hôm nay tôi phải làm gì?"))
    }

    private fun handleNotesQuery(lower: String, snapshot: GoContextSnapshot): GoChatMessage {
        val title = snapshot.profile.userTitle.ifBlank { "cậu chủ" }
        val activeNotes = snapshot.notes.filter { !it.isTrashed }
        if (activeNotes.isEmpty()) {
            return reply(
                "🗒️ Hiện $title chưa có ghi chú nào được lưu cả.\n\n" +
                    "Mỗi khi chợt nảy ra ý tưởng hay hoặc đọc được câu nào tâm đắc, $title cứ nhắn *\"Ghi chú lại: ...\"* là tôi cất gọn vào kho giúp ngay.",
                quickReplies = listOf("Bốc ý tưởng khởi nghiệp", "Hôm nay tôi phải làm gì?")
            )
        }
        val starred = activeNotes.filter { it.isStarred }
        val list = if (starred.isNotEmpty() && !lower.contains("tất cả")) starred else activeNotes
        val sb = StringBuilder("🗒️ **Ghi chú gần đây của $title**:\n\n")
        list.take(4).forEach { n ->
            sb.append("• **${n.title}**: ${n.content.take(70).replace('\n', ' ')}\n")
        }
        sb.append("\nNếu $title cần mở lại toàn bộ hoặc chỉnh sửa chi tiết, tôi có thể dẫn thẳng sang mục Ghi chú ngay.")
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
                "Hôm nay $title đã rất nỗ lực rồi. $title nhớ uống chút nước, thả lỏng mắt và nghỉ ngơi đúng giờ để mai giữ phong độ nhé!",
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
            "Thử mẹo nhỏ này nhé $title: đừng tự áp lực phải làm xong trọn vẹn **“${pending.title}”**, $title chỉ cần mở ra làm đúng **2 phút** thôi. Hết 2 phút đó $title toàn quyền dừng lại và tự thưởng cho mình một tách trà hoặc 5 phút nghỉ ngơi."
        } else {
            "Nếu đầu óc đang hơi quá tải, $title cứ cho phép mình đứng dậy đi lại, uống một cốc nước hoặc nghe một bản nhạc 10 phút rồi quay lại với một bước thật nhẹ nhàng."
        }
        return reply(
            "Ngay cả những người kỷ luật nhất cũng có lúc chững nhịp mà $title.\n\n$trick\n\n✨ *“${quote.text}”* — ${quote.author}",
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
            text = "🚀 $intro\n\n🌟 **5 Cơ hội & Hướng đi thực tế tôi gợi ý cho $title**:\n" +
                "1. **Micro-Tool cho sinh viên**: Tiện ích nhắc lịch thi, chia nhóm, hoặc tóm tắt PDF học tập.\n" +
                "2. **Automation / AI Agent nhỏ**: Tự động hóa 1 việc lặp đi lặp lại cho chủ shop hoặc freelancer.\n" +
                "3. **Extension trình duyệt / Plugin**: Giải quyết 1 lỗi khó chịu khi học code hoặc đọc tài liệu.\n" +
                "4. **Cuộc thi Hackathon / Startup**: Tham gia để tìm đồng đội và kiểm chứng ý tưởng nhanh.\n" +
                "5. **Dự án Open-source / Portfolio thực chiến**: Đẩy sản phẩm thật lên GitHub để tạo uy tín.\n\n" +
                "Tôi đã soạn sẵn thẻ mục tiêu **Kiểm chứng 1 ý tưởng trong 7 ngày** bên dưới, nếu thấy hợp hướng $title bấm **Lưu** để bắt đầu nhé:",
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

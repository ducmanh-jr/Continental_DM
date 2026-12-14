package com.dayspace.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.dayspace.app.domain.model.GoActionProposal
import com.dayspace.app.domain.model.GoChatMessage
import com.dayspace.app.domain.model.GoNavigationTarget
import com.dayspace.app.domain.model.GoUserProfile
import com.dayspace.app.domain.model.GoalScope
import com.dayspace.app.ui.theme.DaySpaceTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoAiChatSheet(
    messages: List<GoChatMessage>,
    profile: GoUserProfile = GoUserProfile(),
    onUpdateProfile: (GoUserProfile) -> Unit = {},
    onDismiss: () -> Unit,
    onSendMessage: (String) -> Unit,
    onApplyProposal: (messageId: Long, proposal: GoActionProposal) -> Unit,
    onNavigate: (GoNavigationTarget) -> Unit = {},
    onSaveReplyToNote: (String) -> Unit,
    onClearChat: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()
    var inputText by remember { mutableStateOf("") }
    var showProfileDialog by remember { mutableStateOf(false) }
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val accentIndigo = if (isDark) Color(0xFF8B85FF) else Color(0xFF635BFF)
    val softLavender = if (isDark) Color(0xFF252340) else Color(0xFFF1EFFF)

    val avatarBrush = remember(accentIndigo) {
        Brush.linearGradient(listOf(accentIndigo, Color(0xFF06B6D4)))
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val sendNow: () -> Unit = {
        val clean = inputText.trim()
        if (clean.isNotEmpty()) {
            onSendMessage(clean)
            inputText = ""
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.86f)
                .imePadding()
                .navigationBarsPadding()
        ) {
            // Minimalist Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(avatarBrush),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Column {
                        Text(
                            text = "Go · Trợ lý của cậu chủ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = DaySpaceTheme.colors.textPrimary
                        )
                        Text(
                            text = "100% Offline · Không đọc Nhật ký",
                            style = MaterialTheme.typography.labelSmall,
                            color = DaySpaceTheme.colors.textSecondary
                        )
                    }
                }
                Row {
                    IconButton(onClick = { showProfileDialog = true }) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = "Hồ sơ riêng cho Go",
                            tint = DaySpaceTheme.colors.textSecondary
                        )
                    }
                    IconButton(onClick = onClearChat) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = "Xóa cuộc trò chuyện",
                            tint = DaySpaceTheme.colors.textSecondary
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)

            // Clean minimalist layout: no permanent top chip bar cluttering the header

            // Chat Messages
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = messages,
                    key = { it.id },
                    contentType = { if (it.isUser) "user" else "go" }
                ) { msg ->
                    val baseColor = if (msg.isUser) Color.White else DaySpaceTheme.colors.textPrimary
                    val formattedText = remember(msg.id, msg.text, msg.isUser) {
                        formatSimpleMarkdown(msg.text, baseColor = baseColor)
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(
                                fadeInSpec = tween(220),
                                placementSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow)
                            ),
                        horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start
                    ) {
                        Surface(
                            shape = RoundedCornerShape(
                                topStart = 18.dp,
                                topEnd = 18.dp,
                                bottomStart = if (msg.isUser) 18.dp else 4.dp,
                                bottomEnd = if (msg.isUser) 4.dp else 18.dp
                            ),
                            color = if (msg.isUser) accentIndigo else softLavender,
                            modifier = Modifier
                                .widthIn(max = 310.dp)
                                .animateContentSize(
                                    animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                                )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = formattedText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    lineHeight = 20.sp
                                )

                                // Action Preview Card (confirm before writing to DB)
                                if (msg.proposal != null) {
                                    GoActionProposalCard(
                                        proposal = msg.proposal,
                                        applied = msg.proposalApplied,
                                        accentIndigo = accentIndigo,
                                        onApply = { onApplyProposal(msg.id, msg.proposal) },
                                        onNavigate = onNavigate
                                    )
                                }

                                if (msg.navigateTarget != null) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = accentIndigo.copy(alpha = 0.12f),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onNavigate(msg.navigateTarget) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Đi tới ${msg.navigateTarget.labelVi}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = accentIndigo
                                            )
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                contentDescription = null,
                                                tint = accentIndigo,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }

                                if (!msg.isUser && msg.text.length > 90) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        TextButton(
                                            onClick = { onSaveReplyToNote(msg.text) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.BookmarkAdd,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Lưu vào Ghi chú", fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }

                        // Contextual quick replies stacked vertically, flush left under the latest Go message
                        if (!msg.isUser && msg.quickReplies.isNotEmpty() && msg.id == messages.lastOrNull()?.id) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp),
                                horizontalAlignment = Alignment.Start,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                msg.quickReplies.forEach { reply ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color.Transparent,
                                        modifier = Modifier
                                            .border(1.dp, accentIndigo.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onSendMessage(reply) }
                                    ) {
                                        Text(
                                            text = reply,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accentIndigo,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Input Bar
            Surface(
                color = if (isDark) MaterialTheme.colorScheme.surfaceVariant else Color(0xFFF6F7FB),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .border(1.dp, DaySpaceTheme.colors.divider.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BasicTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        maxLines = 4,
                        textStyle = TextStyle(
                            color = DaySpaceTheme.colors.textPrimary,
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        ),
                        cursorBrush = SolidColor(accentIndigo),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { sendNow() }),
                        decorationBox = { inner ->
                            if (inputText.isEmpty()) {
                                Text(
                                    text = "Nhắn cho Go (ví dụ: Hôm nay tôi phải làm gì?)...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DaySpaceTheme.colors.textSecondary.copy(alpha = 0.65f)
                                )
                            }
                            inner()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    val canSend = inputText.isNotBlank()
                    Surface(
                        shape = CircleShape,
                        color = if (canSend) accentIndigo else accentIndigo.copy(alpha = 0.22f),
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(enabled = canSend) { sendNow() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Gửi",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showProfileDialog) {
        GoProfileEditorDialog(
            initial = profile,
            onDismiss = { showProfileDialog = false },
            onSave = { updated ->
                onUpdateProfile(updated)
                showProfileDialog = false
            }
        )
    }
}

@Composable
private fun GoProfileEditorDialog(
    initial: GoUserProfile,
    onDismiss: () -> Unit,
    onSave: (GoUserProfile) -> Unit
) {
    var userTitle by remember(initial) { mutableStateOf(initial.userTitle) }
    var focusField by remember(initial) { mutableStateOf(initial.focusField) }
    var mainGoal by remember(initial) { mutableStateOf(initial.mainGoal) }
    var weekendFocus by remember(initial) { mutableStateOf(initial.weekendFocus) }
    var wakeHour by remember(initial) { mutableIntStateOf(initial.wakeHour) }
    var sleepHour by remember(initial) { mutableIntStateOf(initial.sleepHour) }
    var peakHour by remember(initial) { mutableIntStateOf(initial.peakHour) }
    var lowEnergyHour by remember(initial) { mutableIntStateOf(initial.lowEnergyHour) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Hồ sơ riêng cho Go (Mã hóa AES)") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Lưu cục bộ & mã hóa bằng Android Keystore trên máy này, không đẩy lên GitHub.",
                    style = MaterialTheme.typography.bodySmall,
                    color = DaySpaceTheme.colors.textSecondary
                )
                OutlinedTextField(
                    value = userTitle,
                    onValueChange = { userTitle = it },
                    label = { Text("Cách Go gọi bạn") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = focusField,
                    onValueChange = { focusField = it },
                    label = { Text("Chuyên môn / Lĩnh vực") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = mainGoal,
                    onValueChange = { mainGoal = it },
                    label = { Text("Đích đến trọng tâm") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = weekendFocus,
                    onValueChange = { weekendFocus = it },
                    label = { Text("Việc ưu tiên cuối tuần") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = wakeHour.toString(),
                        onValueChange = { v -> wakeHour = v.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 23) ?: wakeHour },
                        label = { Text("Giờ dậy") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sleepHour.toString(),
                        onValueChange = { v -> sleepHour = v.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 23) ?: sleepHour },
                        label = { Text("Giờ ngủ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = peakHour.toString(),
                        onValueChange = { v -> peakHour = v.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 23) ?: peakHour },
                        label = { Text("Giờ hiệu quả") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lowEnergyHour.toString(),
                        onValueChange = { v -> lowEnergyHour = v.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 23) ?: lowEnergyHour },
                        label = { Text("Giờ dễ mệt") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        GoUserProfile(
                            userTitle = userTitle.trim().ifBlank { "cậu chủ" },
                            focusField = focusField.trim(),
                            mainGoal = mainGoal.trim(),
                            wakeHour = wakeHour,
                            sleepHour = sleepHour,
                            peakHour = peakHour,
                            lowEnergyHour = lowEnergyHour,
                            weekendFocus = weekendFocus.trim()
                        )
                    )
                }
            ) {
                Text("Lưu mã hóa")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Hủy")
            }
        }
    )
}

@Composable
private fun GoActionProposalCard(
    proposal: GoActionProposal,
    applied: Boolean,
    accentIndigo: Color,
    onApply: () -> Unit,
    onNavigate: (GoNavigationTarget) -> Unit
) {
    val navTarget = when (proposal) {
        is GoActionProposal.CreateGoal -> GoNavigationTarget.PLANS_GOALS
        is GoActionProposal.CreateTask, is GoActionProposal.CompleteTask -> GoNavigationTarget.TASKS
        is GoActionProposal.CreateHabit, is GoActionProposal.CheckHabitToday -> GoNavigationTarget.PLANS_HABITS
        is GoActionProposal.CreateEvent -> GoNavigationTarget.PLANS_CALENDAR
        is GoActionProposal.CreateExpense -> GoNavigationTarget.EXPENSES
        is GoActionProposal.CreateNote -> GoNavigationTarget.NOTES
    }
    val zone = ZoneId.systemDefault()
    val dateFmt = DateTimeFormatter.ofPattern("dd/MM")
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accentIndigo.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            when (proposal) {
                is GoActionProposal.CreateGoal -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Flag, contentDescription = null, tint = accentIndigo, modifier = Modifier.size(16.dp))
                        Text(
                            text = proposal.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = DaySpaceTheme.colors.textPrimary
                        )
                    }
                    val scopeLabel = when (proposal.scope) {
                        GoalScope.DAILY -> "Ngày"
                        GoalScope.WEEKLY -> "Tuần"
                        GoalScope.MONTHLY -> "Tháng"
                        else -> "Dài hạn"
                    }
                    val sDate = Instant.ofEpochMilli(proposal.startDateMillis).atZone(zone).toLocalDate().format(dateFmt)
                    val eDate = Instant.ofEpochMilli(proposal.endDateMillis).atZone(zone).toLocalDate().format(dateFmt)
                    Text(
                        text = "Phạm vi: $scopeLabel ($sDate – $eDate)",
                        style = MaterialTheme.typography.labelSmall,
                        color = accentIndigo
                    )
                    proposal.steps.forEachIndexed { idx, step ->
                        Text(
                            text = "${idx + 1}. $step",
                            style = MaterialTheme.typography.bodySmall,
                            color = DaySpaceTheme.colors.textSecondary
                        )
                    }
                }
                is GoActionProposal.CreateTask -> {
                    Text(proposal.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Ưu tiên: ${proposal.priority.name}", style = MaterialTheme.typography.labelSmall, color = accentIndigo)
                }
                is GoActionProposal.CompleteTask -> {
                    Text("Hoàn thành: ${proposal.taskTitle}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                is GoActionProposal.CreateHabit -> {
                    Text("Thói quen: ${proposal.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                is GoActionProposal.CheckHabitToday -> {
                    Text("Tích hôm nay: ${proposal.habitTitle}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                is GoActionProposal.CreateEvent -> {
                    val dt = Instant.ofEpochMilli(proposal.startMillis).atZone(zone).toLocalDateTime()
                    Text(proposal.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "${"%02d:%02d".format(dt.hour, dt.minute)} · ${dt.dayOfMonth}/${dt.monthValue}",
                        style = MaterialTheme.typography.labelSmall,
                        color = accentIndigo
                    )
                }
                is GoActionProposal.CreateExpense -> {
                    Text(proposal.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "${"%,dđ".format(proposal.amount.toLong()).replace(',', '.')} · ${proposal.category}",
                        style = MaterialTheme.typography.labelSmall,
                        color = accentIndigo
                    )
                }
                is GoActionProposal.CreateNote -> {
                    Text(proposal.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(proposal.content, style = MaterialTheme.typography.bodySmall, maxLines = 3, color = DaySpaceTheme.colors.textSecondary)
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    enabled = !applied,
                    onClick = onApply,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1.3f)
                ) {
                    AnimatedContent(
                        targetState = applied,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
                        label = "applyBtnAnim"
                    ) { isApplied ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isApplied) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Đã lưu", fontSize = 12.sp)
                            } else {
                                Text("Lưu & Thực hiện", fontSize = 12.sp)
                            }
                        }
                    }
                }
                TextButton(
                    onClick = { onNavigate(navTarget) },
                    modifier = Modifier.weight(0.9f)
                ) {
                    Text("Mở ${navTarget.labelVi}", fontSize = 11.sp, maxLines = 1)
                }
            }
        }
    }
}

private fun formatSimpleMarkdown(text: String, baseColor: Color): AnnotatedString {
    return buildAnnotatedString {
        var idx = 0
        while (idx < text.length) {
            when {
                text.startsWith("**", idx) -> {
                    val end = text.indexOf("**", idx + 2)
                    if (end != -1) {
                        withStyle(SpanStyle(color = baseColor, fontWeight = FontWeight.Bold)) {
                            append(text.substring(idx + 2, end))
                        }
                        idx = end + 2
                    } else {
                        withStyle(SpanStyle(color = baseColor)) { append("**") }
                        idx += 2
                    }
                }
                text[idx] == '*' -> {
                    val end = text.indexOf('*', idx + 1)
                    if (end != -1) {
                        withStyle(SpanStyle(color = baseColor, fontStyle = FontStyle.Italic)) {
                            append(text.substring(idx + 1, end))
                        }
                        idx = end + 1
                    } else {
                        withStyle(SpanStyle(color = baseColor)) { append('*') }
                        idx += 1
                    }
                }
                else -> {
                    withStyle(SpanStyle(color = baseColor)) { append(text[idx]) }
                    idx += 1
                }
            }
        }
    }
}

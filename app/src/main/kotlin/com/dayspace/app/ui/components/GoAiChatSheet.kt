package com.dayspace.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dayspace.app.domain.model.GoActionProposal
import com.dayspace.app.domain.model.GoChatMessage
import com.dayspace.app.domain.model.GoNavigationTarget
import com.dayspace.app.domain.model.GoUserProfile
import com.dayspace.app.domain.model.GoalScope
import com.dayspace.app.ui.theme.DaySpaceTheme
import java.time.Instant
import java.time.LocalDate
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
    onStartFocusMinutes: (title: String, minutes: Int) -> Unit = { _, _ -> },
    onNavigate: (GoNavigationTarget) -> Unit = {},
    onSaveReplyToNote: (String) -> Unit,
    onClearChat: () -> Unit,
    dynamicPrompts: List<String> = emptyList()
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val listState = rememberLazyListState()
    var showProfileDialog by remember { mutableStateOf(false) }
    val accentIndigo = MaterialTheme.colorScheme.primary
    val secondaryAccent = MaterialTheme.colorScheme.tertiary
    val softLavender = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    val avatarBrush = remember(accentIndigo, secondaryAccent) {
        Brush.linearGradient(listOf(accentIndigo, secondaryAccent))
    }
    val lastMessageId = messages.lastOrNull()?.id

    LaunchedEffect(messages.size) {
        if (messages.size > 1) {
            withFrameNanos { }
            listState.animateScrollToItem(messages.lastIndex)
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
                        Icon(
                            Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "Go",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DaySpaceTheme.colors.textPrimary
                    )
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
                    GoChatMessageItem(
                        msg = msg,
                        isLatest = msg.id == lastMessageId,
                        accentIndigo = accentIndigo,
                        softLavender = softLavender,
                        onSendMessage = onSendMessage,
                        onApplyProposal = onApplyProposal,
                        onStartFocusMinutes = onStartFocusMinutes,
                        onNavigate = onNavigate,
                        onSaveReplyToNote = onSaveReplyToNote,
                        modifier = Modifier.animateItem(
                            fadeInSpec = tween(180, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)),
                            placementSpec = tween(220, easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f))
                        )
                    )
                }
            }

            if (dynamicPrompts.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    dynamicPrompts.forEach { prompt ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = softLavender,
                            modifier = Modifier
                                .border(0.8.dp, accentIndigo.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSendMessage(prompt) }
                        ) {
                            Text(
                                text = prompt,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = accentIndigo,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            GoChatInputBar(
                accentIndigo = accentIndigo,
                onSendMessage = onSendMessage
            )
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
private fun GoChatMessageItem(
    msg: GoChatMessage,
    isLatest: Boolean,
    accentIndigo: Color,
    softLavender: Color,
    onSendMessage: (String) -> Unit,
    onApplyProposal: (messageId: Long, proposal: GoActionProposal) -> Unit,
    onStartFocusMinutes: (title: String, minutes: Int) -> Unit,
    onNavigate: (GoNavigationTarget) -> Unit,
    onSaveReplyToNote: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val reduceMotion = LocalReduceMotion.current
    val baseColor = if (msg.isUser) MaterialTheme.colorScheme.onPrimary else DaySpaceTheme.colors.textPrimary
    val formattedText = remember(msg.id, msg.text, msg.isUser, baseColor) {
        formatSimpleMarkdown(msg.text, baseColor = baseColor)
    }
    val enterProgress = remember(msg.id) {
        Animatable(if (isLatest && !reduceMotion) 0f else 1f)
    }
    LaunchedEffect(msg.id) {
        if (enterProgress.value < 1f) {
            enterProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = if (msg.isUser) 170 else 230,
                    easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                )
            )
        }
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                val p = enterProgress.value
                alpha = p
                translationY = (1f - p) * (if (msg.isUser) 18f else 26f)
                val s = if (msg.isUser) 1f else 0.965f + (0.035f * p)
                scaleX = s
                scaleY = s
            },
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
            modifier = Modifier.widthIn(max = if (msg.isUser) 280.dp else 332.dp)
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

                when (val prop = msg.proposal) {
                    is GoActionProposal.GoalQuiz -> GoalQuizProposalCard(
                        suggestedTitle = prop.suggestedTitle,
                        applied = msg.proposalApplied,
                        accentIndigo = accentIndigo,
                        onCreateGoal = { created -> onApplyProposal(msg.id, created) },
                        onNavigate = { onNavigate(GoNavigationTarget.PLANS_GOALS) }
                    )
                    is GoActionProposal.HabitQuiz -> HabitQuizProposalCard(
                        suggestedTitle = prop.suggestedTitle,
                        applied = msg.proposalApplied,
                        accentIndigo = accentIndigo,
                        onCreateHabit = { created -> onApplyProposal(msg.id, created) },
                        onNavigate = { onNavigate(GoNavigationTarget.PLANS_HABITS) }
                    )
                    is GoActionProposal.FocusChallenge -> FocusChallengeProposalCard(
                        suggestedTitle = prop.suggestedTitle,
                        accentIndigo = accentIndigo,
                        onStartFocus = onStartFocusMinutes
                    )
                    is GoActionProposal.StartupIdeaRoulette -> StartupIdeaRouletteCard(
                        seedIndex = prop.seedIndex,
                        applied = msg.proposalApplied,
                        accentIndigo = accentIndigo,
                        onCreateGoal = { created -> onApplyProposal(msg.id, created) }
                    )
                    is GoActionProposal.MoodCheckInQuiz -> MoodCheckInQuizCard(
                        userTitle = prop.userTitle,
                        applied = msg.proposalApplied,
                        accentIndigo = accentIndigo,
                        onSaveMoodNote = { note -> onApplyProposal(msg.id, note) }
                    )
                    is GoActionProposal.DailyRitualQuiz -> DailyRitualQuizCard(
                        isEvening = prop.isEvening,
                        applied = msg.proposalApplied,
                        accentIndigo = accentIndigo,
                        onCreateHabit = { habit -> onApplyProposal(msg.id, habit) },
                        onNavigate = { onNavigate(GoNavigationTarget.PLANS_HABITS) }
                    )
                    null -> Unit
                    else -> GoActionProposalCard(
                        proposal = prop,
                        applied = msg.proposalApplied,
                        accentIndigo = accentIndigo,
                        onApply = { onApplyProposal(msg.id, prop) },
                        onNavigate = onNavigate
                    )
                }

                if (msg.navigateTarget != null && msg.proposal == null) {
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
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier.heightIn(min = 24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.BookmarkAdd,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Lưu vào Ghi chú", fontSize = 10.5.sp)
                        }
                    }
                }
            }
        }

        if (!msg.isUser && msg.quickReplies.isNotEmpty() && isLatest) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                msg.quickReplies.forEach { reply ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Transparent,
                        modifier = Modifier
                            .border(1.dp, accentIndigo.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSendMessage(reply) }
                    ) {
                        Text(
                            text = reply,
                            style = MaterialTheme.typography.labelSmall,
                            color = accentIndigo,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GoChatInputBar(
    accentIndigo: Color,
    onSendMessage: (String) -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    val sendNow: () -> Unit = {
        val clean = inputText.trim()
        if (clean.isNotEmpty()) {
            onSendMessage(clean)
            inputText = ""
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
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
                            text = "Nhắn cho Go...",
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
                        tint = if (canSend) MaterialTheme.colorScheme.onPrimary else accentIndigo,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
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
        is GoActionProposal.CreateTask, is GoActionProposal.CompleteTask -> GoNavigationTarget.TASKS
        is GoActionProposal.CreateHabit, is GoActionProposal.CheckHabitToday -> GoNavigationTarget.PLANS_HABITS
        is GoActionProposal.CreateEvent -> GoNavigationTarget.PLANS_CALENDAR
        is GoActionProposal.CreateExpense -> GoNavigationTarget.EXPENSES
        is GoActionProposal.CreateNote -> GoNavigationTarget.NOTES
        else -> GoNavigationTarget.PLANS_GOALS
    }
    val zone = ZoneId.systemDefault()
    val dateFmt = DateTimeFormatter.ofPattern("dd/MM")
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(0.8.dp, accentIndigo.copy(alpha = 0.24f), RoundedCornerShape(12.dp))
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            when (proposal) {
                is GoActionProposal.CreateGoal -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Filled.Flag, contentDescription = null, tint = accentIndigo, modifier = Modifier.size(16.dp))
                        Text(proposal.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                    val scopeLabel = when (proposal.scope) {
                        GoalScope.DAILY -> "Ngày"
                        GoalScope.WEEKLY -> "Tuần"
                        GoalScope.MONTHLY -> "Tháng"
                        else -> "Dài hạn"
                    }
                    val sDate = Instant.ofEpochMilli(proposal.startDateMillis).atZone(zone).toLocalDate().format(dateFmt)
                    val eDate = Instant.ofEpochMilli(proposal.endDateMillis).atZone(zone).toLocalDate().format(dateFmt)
                    Text("Phạm vi: $scopeLabel ($sDate – $eDate)", style = MaterialTheme.typography.labelSmall, color = accentIndigo)
                    proposal.steps.forEachIndexed { idx, step ->
                        Text("${idx + 1}. $step", style = MaterialTheme.typography.bodySmall, color = DaySpaceTheme.colors.textSecondary)
                    }
                }
                is GoActionProposal.CreateTask -> {
                    Text(proposal.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Ưu tiên: ${proposal.priority.name}", style = MaterialTheme.typography.labelSmall, color = accentIndigo)
                }
                is GoActionProposal.CompleteTask -> Text("Hoàn thành: ${proposal.taskTitle}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                is GoActionProposal.CreateHabit -> Text("Thói quen: ${proposal.title}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                is GoActionProposal.CheckHabitToday -> Text("Tích hôm nay: ${proposal.habitTitle}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                is GoActionProposal.CreateEvent -> {
                    val dt = Instant.ofEpochMilli(proposal.startMillis).atZone(zone).toLocalDateTime()
                    Text(proposal.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("${"%02d:%02d".format(dt.hour, dt.minute)} · ${dt.dayOfMonth}/${dt.monthValue}", style = MaterialTheme.typography.labelSmall, color = accentIndigo)
                }
                is GoActionProposal.CreateExpense -> {
                    Text(proposal.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("${"%,dđ".format(proposal.amount.toLong()).replace(',', '.')} · ${proposal.category}", style = MaterialTheme.typography.labelSmall, color = accentIndigo)
                }
                is GoActionProposal.CreateNote -> {
                    Text(proposal.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(proposal.content, style = MaterialTheme.typography.bodySmall, maxLines = 3, color = DaySpaceTheme.colors.textSecondary)
                }
                else -> Unit
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    enabled = !applied,
                    onClick = onApply,
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                    modifier = Modifier.heightIn(min = 32.dp)
                ) {
                    if (applied) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Đã lưu", fontSize = 11.sp)
                    } else {
                        Text("Lưu & Thực hiện", fontSize = 11.sp)
                    }
                }
                TextButton(
                    onClick = { onNavigate(navTarget) },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.heightIn(min = 32.dp)
                ) {
                    Text("Mở ${navTarget.labelVi}", fontSize = 11.sp, maxLines = 1)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuizOptionRow(
    badge: String,
    label: String,
    selected: Boolean,
    enabled: Boolean,
    accentColor: Color,
    onClick: () -> Unit
) {
    val bgColor = if (selected) accentColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    val borderColor = if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = bgColor,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(11.dp))
            .border(if (selected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(11.dp))
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (selected) accentColor else MaterialTheme.colorScheme.surface)
                    .border(1.dp, if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant, CircleShape)
            ) {
                Text(
                    text = badge,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun GoalQuizProposalCard(
    suggestedTitle: String,
    applied: Boolean,
    accentIndigo: Color,
    onCreateGoal: (GoActionProposal.CreateGoal) -> Unit,
    onNavigate: () -> Unit
) {
    val topics = listOf(
        "A" to ("Học tập" to "📚 Học tập & Nâng cấp kiến thức"),
        "B" to ("Khởi nghiệp" to "🚀 Khởi nghiệp & Xây sản phẩm nhỏ"),
        "C" to ("Kỹ năng / Tiếng Anh" to "🌍 Ngoại ngữ & Kỹ năng mềm"),
        "D" to ("Cá nhân" to "🌿 Sức khỏe & Cân bằng cá nhân")
    )
    val scopes = listOf(
        "A" to (GoalScope.DAILY to "☀️ Trong hôm nay (1 ngày)"),
        "B" to (GoalScope.WEEKLY to "📅 Tuần này (7 ngày)"),
        "C" to (GoalScope.MONTHLY to "🗓️ Trọn tháng này"),
        "D" to (GoalScope.YEARLY to "🌟 Dài hạn cả năm")
    )
    val stepCounts = listOf(
        "A" to (3 to "⚡ 3 bước gọn nhẹ"),
        "B" to (4 to "✨ 4 bước vừa vặn"),
        "C" to (5 to "📋 5 bước chi tiết"),
        "D" to (4 to "🌸 4 bước nhẹ nhàng (tùy chỉnh tên)")
    )

    var stepIndex by remember { mutableIntStateOf(0) }
    var selectedTopic by remember { mutableStateOf(topics.first().second.first) }
    var selectedScope by remember { mutableStateOf(GoalScope.WEEKLY) }
    var selectedStepCount by remember { mutableIntStateOf(4) }
    var showCustomTitle by remember { mutableStateOf(suggestedTitle.isNotBlank()) }
    var customTitle by remember { mutableStateOf(suggestedTitle) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accentIndigo.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "🎯 Câu ${stepIndex + 1}/3",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = accentIndigo
                )
                if (stepIndex > 0 && !applied) {
                    TextButton(
                        onClick = { stepIndex = (stepIndex - 1).coerceAtLeast(0) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("Quay lại", fontSize = 11.sp)
                    }
                }
            }

            androidx.compose.animation.AnimatedContent(
                targetState = stepIndex,
                label = "goalQuizStepTransition"
            ) { currentStep ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    when (currentStep) {
                        0 -> {
                            Text(
                                "Cậu chủ muốn đặt mục tiêu theo hướng nào?",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            topics.forEach { (badge, pair) ->
                                val (topicKey, displayLabel) = pair
                                QuizOptionRow(
                                    badge = badge,
                                    label = displayLabel,
                                    selected = selectedTopic == topicKey,
                                    enabled = !applied,
                                    accentColor = accentIndigo,
                                    onClick = {
                                        selectedTopic = topicKey
                                        stepIndex = 1
                                    }
                                )
                            }
                        }
                        1 -> {
                            Text(
                                "Mình đặt nhịp thời gian bao lâu cho vừa vặn?",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            scopes.forEach { (badge, pair) ->
                                val (scopeVal, displayLabel) = pair
                                QuizOptionRow(
                                    badge = badge,
                                    label = displayLabel,
                                    selected = selectedScope == scopeVal,
                                    enabled = !applied,
                                    accentColor = accentIndigo,
                                    onClick = {
                                        selectedScope = scopeVal
                                        stepIndex = 2
                                    }
                                )
                            }
                        }
                        else -> {
                            Text(
                                "Chia thành mấy bước nhỏ cho dễ đi?",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            stepCounts.forEach { (badge, pair) ->
                                val (cnt, displayLabel) = pair
                                QuizOptionRow(
                                    badge = badge,
                                    label = displayLabel,
                                    selected = selectedStepCount == cnt && ((badge == "D") == showCustomTitle),
                                    enabled = !applied,
                                    accentColor = accentIndigo,
                                    onClick = {
                                        selectedStepCount = cnt
                                        if (badge == "D") showCustomTitle = true
                                    }
                                )
                            }
                            if (showCustomTitle) {
                                OutlinedTextField(
                                    value = customTitle,
                                    onValueChange = { customTitle = it },
                                    enabled = !applied,
                                    placeholder = { Text("Tên riêng (bỏ trống sẽ tự đặt)", fontSize = 12.sp) },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }

            if (stepIndex == 2 || applied) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        enabled = !applied,
                        onClick = {
                            val zone = ZoneId.systemDefault()
                            val today = LocalDate.now(zone)
                            val end = when (selectedScope) {
                                GoalScope.DAILY -> today
                                GoalScope.WEEKLY -> today.plusDays(6)
                                GoalScope.MONTHLY -> today.withDayOfMonth(today.lengthOfMonth())
                                else -> LocalDate.of(today.year, 12, 31)
                            }
                            val baseSteps = when (selectedTopic) {
                                "Khởi nghiệp" -> listOf(
                                    "Chọn 1 vấn đề thực tế quanh mình",
                                    "Hỏi nhu cầu 3–5 người dùng tiềm năng",
                                    "Phác thảo giải pháp MVP tối giản",
                                    "Làm bản thử đầu tiên",
                                    "Đánh giá phản hồi & cải tiến"
                                )
                                "Kỹ năng / Tiếng Anh" -> listOf(
                                    "Chốt tài liệu/chủ đề trọng tâm",
                                    "Luyện tập đều 30 phút mỗi ngày",
                                    "Áp dụng vào 1 bài thực tế",
                                    "Ghi lại lỗi sai thường gặp",
                                    "Kiểm tra lại kết quả cuối kỳ"
                                )
                                else -> listOf(
                                    "Xác định 1 mục tiêu cụ thể cần đạt",
                                    "Chia nhỏ thành phiên tập trung 45 phút",
                                    "Thực hành qua bài tập hoặc dự án nhỏ",
                                    "Ôn lại các điểm còn yếu",
                                    "Tổng kết thành quả đạt được"
                                )
                            }
                            onCreateGoal(
                                GoActionProposal.CreateGoal(
                                    title = customTitle.trim().ifBlank { "Mục tiêu $selectedTopic" },
                                    scope = selectedScope,
                                    startDateMillis = today.atStartOfDay(zone).toInstant().toEpochMilli(),
                                    endDateMillis = end.atTime(23, 59).atZone(zone).toInstant().toEpochMilli(),
                                    steps = baseSteps.take(selectedStepCount)
                                )
                            )
                        },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                        modifier = Modifier.heightIn(min = 32.dp)
                    ) {
                        if (applied) {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Đã tạo thành công!", fontSize = 11.sp)
                        } else {
                            Text("Tạo Mục tiêu", fontSize = 11.sp)
                        }
                    }
                    TextButton(
                        onClick = onNavigate,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.heightIn(min = 32.dp)
                    ) {
                        Text("Mở Mục tiêu", fontSize = 11.sp, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitQuizProposalCard(
    suggestedTitle: String,
    applied: Boolean,
    accentIndigo: Color,
    onCreateHabit: (GoActionProposal.CreateHabit) -> Unit,
    onNavigate: () -> Unit
) {
    val habitTypes = listOf(
        "A" to ("Đọc & Nghiên cứu" to "📖 Đọc & Nghiên cứu mỗi ngày"),
        "B" to ("Học & Code mỗi ngày" to "💻 Học & Code đều đặn"),
        "C" to ("Vận động sức khỏe" to "🏃 Vận động & Chăm sóc sức khỏe"),
        "D" to ("Ngủ đúng giờ" to "🌙 Ngủ sớm & Giữ nhịp nghỉ ngơi")
    )
    val chartScopes = listOf(
        "A" to ("DAY" to "☀️ Theo ngày"),
        "B" to ("WEEK" to "📅 Theo tuần"),
        "C" to ("MONTH" to "🗓️ Theo tháng"),
        "D" to ("YEAR" to "📈 Theo năm")
    )

    var stepIndex by remember { mutableIntStateOf(0) }
    var selectedType by remember { mutableStateOf(habitTypes.first().second.first) }
    var selectedChartScope by remember { mutableStateOf("MONTH") }
    var customTitle by remember { mutableStateOf(suggestedTitle) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accentIndigo.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "🌱 Câu ${stepIndex + 1}/2",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = accentIndigo
                )
                if (stepIndex > 0 && !applied) {
                    TextButton(
                        onClick = { stepIndex = 0 },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text("Quay lại", fontSize = 11.sp)
                    }
                }
            }

            androidx.compose.animation.AnimatedContent(
                targetState = stepIndex,
                label = "habitQuizStepTransition"
            ) { currentStep ->
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (currentStep == 0) {
                        Text(
                            "Cậu chủ muốn nuôi dưỡng thói quen nào?",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        habitTypes.forEach { (badge, pair) ->
                            val (typeKey, displayLabel) = pair
                            QuizOptionRow(
                                badge = badge,
                                label = displayLabel,
                                selected = selectedType == typeKey,
                                enabled = !applied,
                                accentColor = accentIndigo,
                                onClick = {
                                    selectedType = typeKey
                                    stepIndex = 1
                                }
                            )
                        }
                    } else {
                        Text(
                            "Theo dõi biểu đồ theo khung nào cho tiện?",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        chartScopes.forEach { (badge, pair) ->
                            val (scopeKey, displayLabel) = pair
                            QuizOptionRow(
                                badge = badge,
                                label = displayLabel,
                                selected = selectedChartScope == scopeKey,
                                enabled = !applied,
                                accentColor = accentIndigo,
                                onClick = { selectedChartScope = scopeKey }
                            )
                        }
                        if (suggestedTitle.isNotBlank()) {
                            OutlinedTextField(
                                value = customTitle,
                                onValueChange = { customTitle = it },
                                enabled = !applied,
                                placeholder = { Text("Tên riêng (bỏ trống sẽ dùng tên đã chọn)", fontSize = 12.sp) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            if (stepIndex == 1 || applied) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        enabled = !applied,
                        onClick = {
                            onCreateHabit(
                                GoActionProposal.CreateHabit(
                                    title = customTitle.trim().ifBlank { selectedType },
                                    chartScope = selectedChartScope
                                )
                            )
                        },
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                        modifier = Modifier.heightIn(min = 32.dp)
                    ) {
                        if (applied) {
                            Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Đã tạo thành công!", fontSize = 11.sp)
                        } else {
                            Text("Tạo Thói quen", fontSize = 11.sp)
                        }
                    }
                    TextButton(
                        onClick = onNavigate,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.heightIn(min = 32.dp)
                    ) {
                        Text("Mở Thói quen", fontSize = 11.sp, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusChallengeProposalCard(
    suggestedTitle: String,
    accentIndigo: Color,
    onStartFocus: (title: String, minutes: Int) -> Unit
) {
    var focusTitle by remember { mutableStateOf(suggestedTitle) }
    var minutes by remember { mutableIntStateOf(25) }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accentIndigo.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Filled.Timer, contentDescription = null, tint = accentIndigo, modifier = Modifier.size(16.dp))
                Text("Thử thách tập trung", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            OutlinedTextField(
                value = focusTitle,
                onValueChange = { focusTitle = it },
                label = { Text("Nội dung tập trung") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(15, 25, 45).forEach { m ->
                    FilterChip(selected = minutes == m, onClick = { minutes = m }, label = { Text("${m}p", fontSize = 11.sp) })
                }
            }
            Button(
                onClick = { onStartFocus(focusTitle.trim().ifBlank { suggestedTitle }, minutes) },
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                modifier = Modifier.heightIn(min = 32.dp)
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Bắt đầu $minutes phút", fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun StartupIdeaRouletteCard(
    seedIndex: Int,
    applied: Boolean,
    accentIndigo: Color,
    onCreateGoal: (GoActionProposal.CreateGoal) -> Unit
) {
    val ideas = listOf(
        Triple("Trợ lý chia nhóm & nhắc deadline cho sinh viên", "Sinh viên đại học", "App/Web đơn giản tự động chia nhóm và nhắc tiến độ"),
        Triple("Extension tóm tắt tài liệu PDF kỹ thuật", "Sinh viên CS & lập trình viên", "Tóm tắt mục lục + trích ý chính 1 trang"),
        Triple("Công cụ quản lý đơn & nhắc khách cho shop nhỏ", "Chủ shop online mới mở", "Nhắc lịch hẹn và tính lời/lỗ theo ngày"),
        Triple("Bot tổng hợp câu hỏi phỏng vấn thực tập IT", "Sinh viên năm 2–4", "Luyện 5 câu phỏng vấn nhanh mỗi tối 22h")
    )
    var idx by remember(seedIndex) { mutableIntStateOf(seedIndex.mod(ideas.size)) }
    val (ideaTitle, targetUser, mvp) = ideas[idx]

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accentIndigo.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(ideaTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text("Đối tượng: $targetUser", style = MaterialTheme.typography.labelSmall, color = accentIndigo)
            Text("MVP gợi ý: $mvp", style = MaterialTheme.typography.bodySmall, color = DaySpaceTheme.colors.textSecondary)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    enabled = !applied,
                    onClick = { idx = (idx + 1).mod(ideas.size) },
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                    modifier = Modifier.heightIn(min = 32.dp)
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Đổi ý tưởng", fontSize = 11.sp)
                }
                Button(
                    enabled = !applied,
                    onClick = {
                        val zone = ZoneId.systemDefault()
                        val today = LocalDate.now(zone)
                        onCreateGoal(
                            GoActionProposal.CreateGoal(
                                title = "Thử nghiệm: $ideaTitle",
                                scope = GoalScope.WEEKLY,
                                startDateMillis = today.atStartOfDay(zone).toInstant().toEpochMilli(),
                                endDateMillis = today.plusDays(6).atTime(23, 59).atZone(zone).toInstant().toEpochMilli(),
                                steps = listOf(
                                    "Hỏi 3 $targetUser xem có gặp vấn đề này không",
                                    "Phác thảo $mvp trên 1 trang",
                                    "Code bản chạy thử đầu tiên",
                                    "Gửi dùng thử và thu phản hồi"
                                )
                            )
                        )
                    },
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                    modifier = Modifier.heightIn(min = 32.dp)
                ) {
                    Text(if (applied) "✓ Đã tạo" else "Tạo Mục tiêu", fontSize = 11.sp)
                }
            }
        }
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
                OutlinedTextField(value = userTitle, onValueChange = { userTitle = it }, label = { Text("Cách Go gọi bạn") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = focusField, onValueChange = { focusField = it }, label = { Text("Chuyên môn / Lĩnh vực") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = mainGoal, onValueChange = { mainGoal = it }, label = { Text("Đích đến trọng tâm") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = weekendFocus, onValueChange = { weekendFocus = it }, label = { Text("Việc ưu tiên cuối tuần") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = wakeHour.toString(), onValueChange = { v -> wakeHour = v.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 23) ?: wakeHour }, label = { Text("Giờ dậy") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = sleepHour.toString(), onValueChange = { v -> sleepHour = v.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 23) ?: sleepHour }, label = { Text("Giờ ngủ") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = peakHour.toString(), onValueChange = { v -> peakHour = v.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 23) ?: peakHour }, label = { Text("Giờ hiệu quả") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = lowEnergyHour.toString(), onValueChange = { v -> lowEnergyHour = v.filter { it.isDigit() }.toIntOrNull()?.coerceIn(0, 23) ?: lowEnergyHour }, label = { Text("Giờ dễ mệt") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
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
            ) { Text("Lưu mã hóa") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Hủy") } }
    )
}

@Composable
private fun MoodCheckInQuizCard(
    userTitle: String,
    applied: Boolean,
    accentIndigo: Color,
    onSaveMoodNote: (GoActionProposal.CreateNote) -> Unit
) {
    val moods = listOf(
        "A" to ("Tràn đầy năng lượng" to "☀️ Tràn đầy năng lượng & hứng khởi"),
        "B" to ("Bình yên nhẹ nhàng" to "🍃 Bình yên, nhẹ nhàng vừa đủ"),
        "C" to ("Hơi mệt một chút" to "🌤️ Hơi mệt hoặc chùng nhịp một chút"),
        "D" to ("Cần chậm lại nghỉ ngơi" to "🌧️ Căng thẳng, muốn chậm lại nghỉ ngơi")
    )
    var selectedBadge by remember { mutableStateOf<String?>(null) }

    val adviceText = when (selectedBadge) {
        "A" -> "✨ Tuyệt quá $userTitle! Năng lượng đang lên cao thế này, rất hợp để bắt tay vào một việc sáng tạo hoặc học sâu 25 phút đấy."
        "B" -> "🌿 Nhịp bình yên thế này là đẹp nhất rồi. Mình cứ thong thả làm từng việc nhỏ, chẳng cần vội vàng gì đâu $userTitle nhé."
        "C" -> "☕ Tầm này $userTitle đứng dậy uống một ngụm nước mát, thả lỏng vai gáy 3 phút rồi hẵng làm tiếp nhẹ nhàng nha."
        "D" -> "🕯️ Hôm nay $userTitle vất vả rồi. Cho phép mình buông bớt việc, nghe một bản nhạc êm hoặc chợp mắt một lát cho lại sức nhé."
        else -> null
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accentIndigo.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("🌤️ Nhịp năng lượng hiện tại của $userTitle?", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
            moods.forEach { (badge, pair) ->
                val (_, label) = pair
                QuizOptionRow(
                    badge = badge,
                    label = label,
                    selected = selectedBadge == badge,
                    enabled = !applied,
                    accentColor = accentIndigo,
                    onClick = { selectedBadge = badge }
                )
            }
            if (adviceText != null) {
                Text(
                    text = adviceText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp)
                )
                val pickedTitle = moods.firstOrNull { it.first == selectedBadge }?.second?.first ?: "Cảm nhận hôm nay"
                Button(
                    enabled = !applied,
                    onClick = {
                        onSaveMoodNote(
                            GoActionProposal.CreateNote(
                                title = "Nhịp năng lượng · $pickedTitle",
                                content = "$pickedTitle\n\n$adviceText"
                            )
                        )
                    },
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                    modifier = Modifier.heightIn(min = 32.dp)
                ) {
                    if (applied) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Đã cất vào Ghi chú!", fontSize = 11.sp)
                    } else {
                        Text("Lưu cảm nhận vào Ghi chú", fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyRitualQuizCard(
    isEvening: Boolean,
    applied: Boolean,
    accentIndigo: Color,
    onCreateHabit: (GoActionProposal.CreateHabit) -> Unit,
    onNavigate: () -> Unit
) {
    val rituals = if (isEvening) {
        listOf(
            "A" to ("Tắt màn hình trước 22h30" to "🌙 Tắt màn hình trước 22h30 & nghỉ mắt"),
            "B" to ("Đọc 10 trang sách trước khi ngủ" to "📖 Đọc 10 trang sách giấy dịu mắt"),
            "C" to ("Uống nước ấm & nghe nhạc êm" to "🍵 Uống ngụm nước ấm & nghe nhạc nhẹ"),
            "D" to ("Viết 3 điều biết ơn trong ngày" to "🕯️ Ghi lại 3 điều nhẹ lòng cuối ngày")
        )
    } else {
        listOf(
            "A" to ("Uống nước ấm & đọc tin sáng" to "☀️ Uống nước ấm & đọc 1 bài viết hay"),
            "B" to ("45 phút học sâu không chạm máy" to "💻 45 phút học sâu buổi sáng"),
            "C" to ("Đi bộ nhẹ nhàng 20 phút" to "🚶 Đi bộ hít thở không khí 20 phút"),
            "D" to ("Dọn gọn bàn học trước khi làm" to "🌿 Dọn gọn góc làm việc 5 phút")
        )
    }
    var selectedBadge by remember { mutableStateOf("A") }
    val selectedTitle = rituals.firstOrNull { it.first == selectedBadge }?.second?.first ?: rituals.first().second.first

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accentIndigo.copy(alpha = 0.30f), RoundedCornerShape(14.dp))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = if (isEvening) "🕯️ Chọn 1 nghi thức buổi tối thật êm:" else "☀️ Chọn 1 nghi thức mở đầu ngày mới:",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )
            rituals.forEach { (badge, pair) ->
                QuizOptionRow(
                    badge = badge,
                    label = pair.second,
                    selected = selectedBadge == badge,
                    enabled = !applied,
                    accentColor = accentIndigo,
                    onClick = { selectedBadge = badge }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    enabled = !applied,
                    onClick = {
                        onCreateHabit(GoActionProposal.CreateHabit(title = selectedTitle, chartScope = "MONTH"))
                    },
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 5.dp),
                    modifier = Modifier.heightIn(min = 32.dp)
                ) {
                    if (applied) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Đã tạo thành công!", fontSize = 11.sp)
                    } else {
                        Text("Tạo Thói quen", fontSize = 11.sp)
                    }
                }
                TextButton(
                    onClick = onNavigate,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.heightIn(min = 32.dp)
                ) {
                    Text("Mở Thói quen", fontSize = 11.sp, maxLines = 1)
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

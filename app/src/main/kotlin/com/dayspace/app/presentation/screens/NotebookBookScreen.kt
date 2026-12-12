package com.dayspace.app.presentation.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dayspace.app.domain.model.NotebookEntry
import com.dayspace.app.domain.model.NotebookKind
import com.dayspace.app.domain.model.NotebookLineKind
import com.dayspace.app.domain.model.NotebookPage
import com.dayspace.app.domain.model.NotebookPaginator
import com.dayspace.app.ui.theme.DaySpaceTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NotebookBookScreen(
    kind: NotebookKind,
    entries: List<NotebookEntry>,
    hasTrailingBlankPage: Boolean,
    isEnglish: Boolean,
    onAddEntry: (title: String, body: String) -> Unit,
    onNewPage: () -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val pages = remember(entries, hasTrailingBlankPage, isEnglish) {
        NotebookPaginator.paginate(
            entries = entries,
            isEnglish = isEnglish,
            hasTrailingBlankPage = hasTrailingBlankPage
        )
    }

    val pagerState = rememberPagerState(
        initialPage = (pages.lastIndex).coerceAtLeast(0),
        pageCount = { pages.size }
    )

    // Auto-jump to the latest active page whenever a new page is added or entry overflows
    LaunchedEffect(pages.size) {
        if (pages.isNotEmpty()) {
            pagerState.animateScrollToPage(pages.lastIndex)
        }
    }

    var titleInput by remember { mutableStateOf("") }
    var bodyInput by remember { mutableStateOf("") }
    var deleteConfirmEntryId by remember { mutableStateOf<Long?>(null) }

    val submitEntry: () -> Unit = {
        val cleanBody = bodyInput.trim()
        val cleanTitle = titleInput.trim()
        if (cleanBody.isNotEmpty() || cleanTitle.isNotEmpty()) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onAddEntry(cleanTitle, cleanBody.ifEmpty { cleanTitle })
            titleInput = ""
            bodyInput = ""
        }
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val canvasTint = if (isDark) MaterialTheme.colorScheme.background else Color(0xFFF3F4FC)
    val accentIndigo = if (isDark) Color(0xFF8B85FF) else Color(0xFF635BFF)
    val softLavender = if (isDark) Color(0xFF2D2A4A) else Color(0xFFE7E5FF)
    val paperBg = if (isDark) Color(0xFF1A192B) else Color(0xFFFFFDF8)
    val ruleColor = if (isDark) Color(0xFF2E2C4A) else Color(0xFFE0DEF5)
    val marginLineColor = if (isDark) Color(0xFFF43F5E).copy(alpha = 0.28f) else Color(0xFFF43F5E).copy(alpha = 0.28f)
    val binderHoleColor = if (isDark) Color(0xFF12111F) else Color(0xFFE8E9F5)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasTint)
    ) {
        // Compact Pastel Notebook Sub-header (stays inside Không gian content area)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = if (isDark) MaterialTheme.colorScheme.surface else Color.White,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(softLavender)
                            .clickable(onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = accentIndigo,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (isEnglish) kind.titleEn else kind.titleVi,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = DaySpaceTheme.colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isEnglish) {
                                "Page ${pagerState.currentPage + 1}/${pages.size} · 20 lines"
                            } else {
                                "Trang ${pagerState.currentPage + 1}/${pages.size} · 20 dòng/trang"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 11.sp,
                            color = DaySpaceTheme.colors.textSecondary
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        enabled = pagerState.currentPage > 0,
                        onClick = {
                            scope.launch { pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0)) }
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Prev page",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        enabled = pagerState.currentPage < pages.lastIndex,
                        onClick = {
                            scope.launch { pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(pages.lastIndex)) }
                        },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next page",
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = softLavender,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onNewPage()
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.NoteAdd,
                                contentDescription = null,
                                tint = accentIndigo,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (isEnglish) "New page" else "Sang trang",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = accentIndigo
                            )
                        }
                    }
                }
            }
        }

        // Ruled-Paper HorizontalPager (20 fixed-height lines per page)
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp)
        ) { pageIdx ->
            val page = pages[pageIdx]
            RuledNotebookPageCard(
                page = page,
                paperBg = paperBg,
                ruleColor = ruleColor,
                marginLineColor = marginLineColor,
                binderHoleColor = binderHoleColor,
                accentIndigo = accentIndigo,
                isDark = isDark,
                isEnglish = isEnglish,
                onLongPressEntry = { entryId ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    deleteConfirmEntryId = entryId
                }
            )
        }

        // Floating Feed-Style Composer Bar (Press Enter to write directly into the book)
        Surface(
            color = if (isDark) MaterialTheme.colorScheme.surface else Color.White,
            shadowElevation = 4.dp,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .navigationBarsPadding()
                .border(
                    width = 1.dp,
                    color = ruleColor,
                    shape = RoundedCornerShape(22.dp)
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BasicTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = DaySpaceTheme.colors.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    cursorBrush = SolidColor(accentIndigo),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    decorationBox = { inner ->
                        if (titleInput.isEmpty()) {
                            Text(
                                text = if (isEnglish) "Entry title (optional)..." else "Tiêu đề mục (tùy chọn)...",
                                style = MaterialTheme.typography.bodySmall,
                                color = DaySpaceTheme.colors.textSecondary.copy(alpha = 0.65f)
                            )
                        }
                        inner()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider(thickness = 0.75.dp, color = ruleColor.copy(alpha = 0.75f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BasicTextField(
                        value = bodyInput,
                        onValueChange = { next ->
                            if (next.endsWith("\n") && !next.dropLast(1).contains("\n")) {
                                bodyInput = next.dropLast(1)
                                submitEntry()
                            } else {
                                bodyInput = next
                            }
                        },
                        maxLines = 3,
                        textStyle = TextStyle(
                            color = DaySpaceTheme.colors.textPrimary,
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        ),
                        cursorBrush = SolidColor(accentIndigo),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { submitEntry() }),
                        decorationBox = { inner ->
                            if (bodyInput.isEmpty()) {
                                Text(
                                    text = if (isEnglish) "Write & press Enter to log..." else "Viết nội dung & nhấn Enter để ghi vào vở...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DaySpaceTheme.colors.textSecondary.copy(alpha = 0.65f)
                                )
                            }
                            inner()
                        },
                        modifier = Modifier.weight(1f)
                    )
                    val canSend = bodyInput.isNotBlank() || titleInput.isNotBlank()
                    Surface(
                        shape = CircleShape,
                        color = if (canSend) accentIndigo else softLavender,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(enabled = canSend) { submitEntry() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Write",
                                tint = if (canSend) Color.White else accentIndigo.copy(alpha = 0.6f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    deleteConfirmEntryId?.let { targetId ->
        AlertDialog(
            onDismissRequest = { deleteConfirmEntryId = null },
            title = { Text(if (isEnglish) "Delete entry?" else "Xóa đoạn ghi này?") },
            text = { Text(if (isEnglish) "This entry will be removed from the notebook." else "Đoạn nội dung này sẽ được xóa khỏi quyển vở.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteEntry(targetId)
                        deleteConfirmEntryId = null
                    }
                ) {
                    Text(if (isEnglish) "Delete" else "Xóa")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmEntryId = null }) {
                    Text(if (isEnglish) "Cancel" else "Hủy")
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RuledNotebookPageCard(
    page: NotebookPage,
    paperBg: Color,
    ruleColor: Color,
    marginLineColor: Color,
    binderHoleColor: Color,
    accentIndigo: Color,
    isDark: Boolean,
    isEnglish: Boolean,
    onLongPressEntry: (Long) -> Unit
) {
    val lineHeightDp = 28.dp
    val scrollState = rememberScrollState()

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = paperBg,
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxSize()
            .border(1.dp, ruleColor, RoundedCornerShape(22.dp))
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(top = 12.dp, bottom = 32.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Binder holes + double rose-pink margin line spanning all 20 lines
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val marginX1 = 36.dp.toPx()
                        val marginX2 = 39.dp.toPx()
                        drawLine(
                            color = marginLineColor,
                            start = Offset(marginX1, 0f),
                            end = Offset(marginX1, size.height),
                            strokeWidth = 1.dp.toPx()
                        )
                        drawLine(
                            color = marginLineColor.copy(alpha = 0.55f),
                            start = Offset(marginX2, 0f),
                            end = Offset(marginX2, size.height),
                            strokeWidth = 0.75.dp.toPx()
                        )
                        // Subtle binder punch holes on left edge
                        val holeX = 16.dp.toPx()
                        val holeR = 4.5.dp.toPx()
                        val step = size.height / 7f
                        for (h in 1..6) {
                            drawCircle(
                                color = binderHoleColor,
                                radius = holeR,
                                center = Offset(holeX, step * h)
                            )
                        }
                    }

                    Column(modifier = Modifier.fillMaxWidth()) {
                        for (rowIdx in 0 until NotebookPaginator.LINES_PER_PAGE) {
                            val line = page.lines.getOrNull(rowIdx)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(lineHeightDp)
                                    .then(
                                        if (line != null && line.kind != NotebookLineKind.SPACER) {
                                            Modifier.combinedClickable(
                                                onClick = {},
                                                onLongClick = { onLongPressEntry(line.entryId) }
                                            )
                                        } else Modifier
                                    )
                            ) {
                                // Horizontal ruled line at the exact bottom of this 28.dp row
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawLine(
                                        color = ruleColor,
                                        start = Offset(0f, size.height - 0.5.dp.toPx()),
                                        end = Offset(size.width, size.height - 0.5.dp.toPx()),
                                        strokeWidth = 0.85.dp.toPx()
                                    )
                                }

                                if (line != null && line.text.isNotEmpty()) {
                                    val textColor = when (line.kind) {
                                        NotebookLineKind.META -> accentIndigo
                                        NotebookLineKind.TITLE -> if (isDark) Color(0xFFF3F2FF) else Color(0xFF19192B)
                                        NotebookLineKind.BODY -> if (isDark) Color(0xFFDAD8EE) else Color(0xFF2D2C44)
                                        NotebookLineKind.SPACER -> Color.Transparent
                                    }
                                    val fontWeight = when (line.kind) {
                                        NotebookLineKind.META -> FontWeight.SemiBold
                                        NotebookLineKind.TITLE -> FontWeight.Bold
                                        NotebookLineKind.BODY -> FontWeight.Normal
                                        NotebookLineKind.SPACER -> FontWeight.Normal
                                    }
                                    val fontSize = when (line.kind) {
                                        NotebookLineKind.META -> 11.sp
                                        NotebookLineKind.TITLE -> 13.5.sp
                                        NotebookLineKind.BODY -> 13.5.sp
                                        NotebookLineKind.SPACER -> 13.sp
                                    }
                                    Text(
                                        text = line.text,
                                        style = TextStyle(
                                            fontSize = fontSize,
                                            fontWeight = fontWeight,
                                            color = textColor,
                                            lineHeight = fontSize,
                                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(start = 46.dp, end = 16.dp, bottom = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (page.lines.isEmpty()) {
                Text(
                    text = if (isEnglish) {
                        "Blank page ${page.pageNumber}\nWrite below and press Enter to start..."
                    } else {
                        "Trang ${page.pageNumber} trống\nNhập ở khung bên dưới rồi nhấn Enter để viết..."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = DaySpaceTheme.colors.textSecondary.copy(alpha = 0.65f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 48.dp, top = 42.dp, end = 20.dp)
                )
            }

            // Clean page number badge at bottom-right
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isDark) Color(0xFF28254A) else Color(0xFFEDEBFF),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = 8.dp)
            ) {
                Text(
                    text = if (isEnglish) "Page ${page.pageNumber}" else "Trang ${page.pageNumber}",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accentIndigo,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

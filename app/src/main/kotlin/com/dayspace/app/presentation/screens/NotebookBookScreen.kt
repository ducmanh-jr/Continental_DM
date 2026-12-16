package com.dayspace.app.presentation.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.dayspace.app.domain.model.DailyMomentChip
import com.dayspace.app.domain.model.NotebookEntry
import com.dayspace.app.domain.model.NotebookImageAspect
import com.dayspace.app.domain.model.NotebookImageAttachment
import com.dayspace.app.domain.model.NotebookKind
import com.dayspace.app.domain.model.NotebookLineKind
import com.dayspace.app.domain.model.NotebookPage
import com.dayspace.app.domain.model.NotebookPaginator
import com.dayspace.app.ui.components.TodayMomentsStrip
import com.dayspace.app.ui.theme.DaySpaceTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NotebookBookScreen(
    kind: NotebookKind,
    entries: List<NotebookEntry>,
    images: List<NotebookImageAttachment> = emptyList(),
    hasTrailingBlankPage: Boolean,
    isEnglish: Boolean,
    todayMoments: List<DailyMomentChip> = emptyList(),
    onAddEntry: (title: String, body: String, insertAfterEntryId: Long?) -> Unit,
    onUpdateEntry: (entryId: Long, title: String, body: String) -> Unit = { _, _, _ -> },
    onNewPage: () -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onImportImage: (suspend (Uri) -> String?)? = null,
    onSaveImage: (NotebookImageAttachment) -> Unit = {},
    onDeleteImage: (Long) -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val textMeasurer = rememberTextMeasurer()
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val bodyFocusRequester = remember { FocusRequester() }
    val availableLineWidthPx = remember(configuration.screenWidthDp, density) {
        with(density) { (configuration.screenWidthDp.dp - 92.dp).toPx().roundToInt().coerceAtLeast(120) }
    }
    val lineWrapCache = remember(availableLineWidthPx) {
        object : LinkedHashMap<String, List<String>>(256, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<String>>?): Boolean =
                size > 2000
        }
    }
    val pages = remember(entries, hasTrailingBlankPage, isEnglish, availableLineWidthPx, lineWrapCache) {
        NotebookPaginator.paginate(
            entries = entries,
            isEnglish = isEnglish,
            hasTrailingBlankPage = hasTrailingBlankPage,
            lineWrapper = { text, isBold ->
                lineWrapCache.getOrPut("$isBold|$text") {
                    val layout = textMeasurer.measure(
                        text = text,
                        style = TextStyle(
                            fontSize = 13.5.sp,
                            fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        constraints = Constraints(maxWidth = availableLineWidthPx)
                    )
                    (0 until layout.lineCount).map { lineIdx ->
                        val start = layout.getLineStart(lineIdx)
                        val end = layout.getLineEnd(lineIdx, visibleEnd = true)
                        text.substring(start, end).trimEnd()
                    }.filter { it.isNotEmpty() }.ifEmpty { listOf(text) }
                }
            }
        )
    }

    val pagerState = rememberPagerState(
        initialPage = (pages.lastIndex).coerceAtLeast(0),
        pageCount = { pages.size }
    )

    var titleInput by remember { mutableStateOf("") }
    var bodyInput by remember { mutableStateOf("") }
    var editingEntry by remember { mutableStateOf<NotebookEntry?>(null) }
    var deleteConfirmEntryId by remember { mutableStateOf<Long?>(null) }
    var editingImageDraft by remember { mutableStateOf<NotebookImageAttachment?>(null) }
    var prevPageCount by remember { mutableIntStateOf(pages.size) }
    var suppressNextAutoScroll by remember { mutableStateOf(false) }
    var targetInsertAfterEntryId by remember { mutableStateOf<Long?>(null) }
    var targetInsertPageNum by remember { mutableStateOf<Int?>(null) }
    var selectedSlotPageNum by remember { mutableStateOf<Int?>(null) }
    var selectedMetaRow by remember { mutableIntStateOf(-1) }
    var selectedContentRow by remember { mutableIntStateOf(-1) }
    var pulsedCellPageNum by remember { mutableStateOf<Int?>(null) }
    var pulsedCellRow by remember { mutableIntStateOf(-1) }
    var pulsedCellAccepted by remember { mutableStateOf(true) }
    var pulseToken by remember { mutableIntStateOf(0) }
    var slotNoticeText by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(pulseToken) {
        if (pulseToken > 0) {
            delay(440L)
            pulsedCellRow = -1
        }
    }

    LaunchedEffect(slotNoticeText) {
        if (slotNoticeText != null) {
            delay(2800L)
            slotNoticeText = null
        }
    }

    // Only auto-jump to latest page when pages grow from appending/new page, never on mid-book inserts or deletes
    LaunchedEffect(pages.size) {
        if (pages.size > prevPageCount && !suppressNextAutoScroll && pages.isNotEmpty()) {
            pagerState.animateScrollToPage(pages.lastIndex)
        }
        suppressNextAutoScroll = false
        prevPageCount = pages.size
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val savedPath = if (onImportImage != null) {
                    onImportImage(uri)
                } else {
                    withContext(Dispatchers.IO) { copyNotebookImageToFiles(context, uri) }
                }
                if (savedPath != null) {
                    val currentPageNum = (pagerState.currentPage + 1).coerceAtLeast(1)
                    editingImageDraft = NotebookImageAttachment(
                        id = System.currentTimeMillis(),
                        imagePath = savedPath,
                        targetEntryId = entries.lastOrNull()?.id,
                        pageNumber = currentPageNum,
                        roundedCorners = true,
                        aspectRatio = NotebookImageAspect.FREE,
                        widthFraction = 0.48f,
                        rotationDegrees = 0f,
                        offsetXFraction = 0.55f,
                        offsetYFraction = 0.52f
                    )
                }
            }
        }
    }

    val submitEntry: () -> Unit = {
        val cleanBody = bodyInput.trim()
        val cleanTitle = titleInput.trim()
        if (cleanBody.isNotEmpty() || cleanTitle.isNotEmpty()) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            val anchorId = targetInsertAfterEntryId
            suppressNextAutoScroll = anchorId != null
            onAddEntry(cleanTitle, cleanBody, anchorId)
            titleInput = ""
            bodyInput = ""
            targetInsertAfterEntryId = null
            targetInsertPageNum = null
            selectedSlotPageNum = null
            selectedMetaRow = -1
            selectedContentRow = -1
        }
    }

    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val canvasTint = if (isDark) MaterialTheme.colorScheme.background else Color(0xFFF3F4FC)
    val accentIndigo = if (isDark) Color(0xFF8B85FF) else Color(0xFF635BFF)
    val softLavender = if (isDark) Color(0xFF2D2A4A) else Color(0xFFE7E5FF)
    val paperBg = if (isDark) Color(0xFF1A192B) else Color(0xFFFFFDF8)
    val ruleColor = if (isDark) Color(0xFF2E2C4A) else Color(0xFFE0DEF5)
    val marginLineColor = Color(0xFFF43F5E).copy(alpha = 0.28f)
    val binderHoleColor = if (isDark) Color(0xFF12111F) else Color(0xFFE8E9F5)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(canvasTint)
            .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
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
                                targetInsertAfterEntryId = null
                                targetInsertPageNum = null
                                selectedSlotPageNum = null
                                selectedMetaRow = -1
                                selectedContentRow = -1
                                if (entries.isEmpty()) {
                                    slotNoticeText = if (isEnglish) {
                                        "Already on blank page 1"
                                    } else {
                                        "Bạn đang ở trang 1 trống"
                                    }
                                } else if (hasTrailingBlankPage) {
                                    scope.launch { pagerState.animateScrollToPage(pages.lastIndex) }
                                    slotNoticeText = if (isEnglish) {
                                        "Already on a new blank page"
                                    } else {
                                        "Đã mở sẵn trang trống mới"
                                    }
                                } else {
                                    suppressNextAutoScroll = false
                                    onNewPage()
                                }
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

    // Keep draft image on whichever page the user navigates to & reset stale slot highlight on page change
    LaunchedEffect(pagerState.currentPage) {
        val currentPageNum = pagerState.currentPage + 1
        if (targetInsertPageNum != null && targetInsertPageNum != currentPageNum) {
            targetInsertAfterEntryId = null
            targetInsertPageNum = null
        }
        if (selectedSlotPageNum != null && selectedSlotPageNum != currentPageNum) {
            selectedSlotPageNum = null
            selectedMetaRow = -1
            selectedContentRow = -1
        }
        val draft = editingImageDraft
        if (draft != null) {
            if (draft.pageNumber != currentPageNum) {
                editingImageDraft = draft.copy(pageNumber = currentPageNum)
            }
        }
    }

    // Ruled-Paper HorizontalPager (20 fixed-height lines per page + attached images)
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = editingImageDraft == null,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp)
        ) { pageIdx ->
            val page = pages[pageIdx]
            val draft = editingImageDraft
            val pageImages = remember(images, page.pageNumber, pages.size, draft?.id) {
                images.filter {
                    it.id != draft?.id && it.pageNumber.coerceIn(1, pages.size) == page.pageNumber
                }
            }
            RuledNotebookPageCard(
                page = page,
                pageImages = pageImages,
                draftImage = draft?.takeIf { it.pageNumber == page.pageNumber },
                paperBg = paperBg,
                ruleColor = ruleColor,
                marginLineColor = marginLineColor,
                binderHoleColor = binderHoleColor,
                accentIndigo = accentIndigo,
                isDark = isDark,
                isEnglish = isEnglish,
                selectedMetaRow = if (selectedSlotPageNum == page.pageNumber) selectedMetaRow else -1,
                selectedContentRow = if (selectedSlotPageNum == page.pageNumber) selectedContentRow else -1,
                pulsedRow = if (pulsedCellPageNum == page.pageNumber) pulsedCellRow else -1,
                pulsedAccepted = pulsedCellAccepted,
                onTapEmptyRow = { tappedRow ->
                    if (editingImageDraft != null) return@RuledNotebookPageCard
                    val eval = NotebookPaginator.evaluateEmptyRowTap(page, tappedRow)
                    pulsedCellPageNum = page.pageNumber
                    pulsedCellRow = tappedRow
                    pulsedCellAccepted = eval.canWrite
                    pulseToken += 1
                    if (eval.canWrite) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        selectedSlotPageNum = page.pageNumber
                        selectedMetaRow = eval.metaRowIndex
                        selectedContentRow = eval.contentRowIndex
                        slotNoticeText = null
                        if (page.pageNumber < pages.size) {
                            targetInsertAfterEntryId = page.lines.lastOrNull()?.entryId
                            targetInsertPageNum = page.pageNumber
                        } else {
                            targetInsertAfterEntryId = null
                            targetInsertPageNum = null
                        }
                        runCatching { bodyFocusRequester.requestFocus() }
                        keyboardController?.show()
                    } else {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        selectedSlotPageNum = null
                        selectedMetaRow = -1
                        selectedContentRow = -1
                        slotNoticeText = if (isEnglish) {
                            "Need at least 2 free lines (1 for date/time + 1 for text). Tap 'New page' to continue."
                        } else {
                            "Cần ít nhất 2 dòng trống (1 dòng thứ/ngày/giờ + 1 dòng nội dung). Bấm 'Sang trang' để viết tiếp."
                        }
                    }
                },
                onTapEntry = { entryId ->
                    if (editingImageDraft == null) {
                        editingEntry = entries.firstOrNull { it.id == entryId }
                    }
                },
                onLongPressEntry = { entryId ->
                    if (editingImageDraft == null) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        editingEntry = entries.firstOrNull { it.id == entryId }
                    }
                },
                onTapImage = { img -> editingImageDraft = img },
                onMoveImage = { img, newX, newY ->
                    onSaveImage(img.copy(offsetXFraction = newX, offsetYFraction = newY))
                },
                onUpdateDraftImage = { updatedDraft -> editingImageDraft = updatedDraft }
            )
        }

        val activeDraft = editingImageDraft
        if (activeDraft != null) {
            val isExisting = images.any { it.id == activeDraft.id }
            NotebookImageInlineControlsBar(
                draft = activeDraft,
                entries = entries,
                pages = pages,
                isExisting = isExisting,
                isEnglish = isEnglish,
                accentIndigo = accentIndigo,
                ruleColor = ruleColor,
                isDark = isDark,
                onUpdateDraft = { updated ->
                    editingImageDraft = updated
                    val targetIdx = (updated.pageNumber - 1).coerceIn(0, pages.lastIndex.coerceAtLeast(0))
                    if (targetIdx != pagerState.currentPage) {
                        scope.launch { pagerState.animateScrollToPage(targetIdx) }
                    }
                },
                onCancel = {
                    if (!isExisting) {
                        val orphanPath = activeDraft.imagePath
                        scope.launch(Dispatchers.IO) { runCatching { File(orphanPath).delete() } }
                    }
                    editingImageDraft = null
                },
                onDelete = if (isExisting) {
                    {
                        onDeleteImage(activeDraft.id)
                        editingImageDraft = null
                    }
                } else null,
                onSave = {
                    onSaveImage(activeDraft)
                    editingImageDraft = null
                }
            )
        } else {
        if (slotNoticeText != null || targetInsertPageNum != null) {
            val noticeIsWarn = slotNoticeText != null
            Surface(
                color = if (noticeIsWarn) {
                    Color(0xFFF59E0B).copy(alpha = if (isDark) 0.18f else 0.12f)
                } else {
                    softLavender
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = slotNoticeText ?: if (isEnglish) {
                            "Writing on Page $targetInsertPageNum"
                        } else {
                            "Đang viết tiếp vào Trang $targetInsertPageNum"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (noticeIsWarn) {
                            if (isDark) Color(0xFFFCD34D) else Color(0xFFB45309)
                        } else {
                            accentIndigo
                        },
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = null,
                        tint = if (noticeIsWarn) {
                            if (isDark) Color(0xFFFCD34D) else Color(0xFFB45309)
                        } else {
                            accentIndigo
                        },
                        modifier = Modifier
                            .size(16.dp)
                            .clickable {
                                slotNoticeText = null
                                targetInsertAfterEntryId = null
                                targetInsertPageNum = null
                                selectedSlotPageNum = null
                                selectedMetaRow = -1
                                selectedContentRow = -1
                            }
                    )
                }
            }
        }
        if (todayMoments.isNotEmpty()) {
            TodayMomentsStrip(
                moments = todayMoments,
                isEnglish = isEnglish,
                onChipClick = { chip ->
                    bodyInput = if (bodyInput.isBlank()) {
                        chip.insertText
                    } else {
                        "${bodyInput.trimEnd()}\n${chip.insertText}"
                    }
                },
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
        }
        // Floating Feed-Style Composer Bar (stays above IME keyboard)
        Surface(
            color = if (isDark) MaterialTheme.colorScheme.surface else Color.White,
            shadowElevation = 4.dp,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp)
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
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BasicTextField(
                        value = bodyInput,
                        onValueChange = { bodyInput = it },
                        maxLines = 5,
                        textStyle = TextStyle(
                            color = DaySpaceTheme.colors.textPrimary,
                            fontSize = 14.sp,
                            lineHeight = 20.sp
                        ),
                        cursorBrush = SolidColor(accentIndigo),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
                        decorationBox = { inner ->
                            if (bodyInput.isEmpty()) {
                                Text(
                                    text = if (isEnglish) "Write content (Enter for new line)..." else "Viết nội dung (nhấn Enter để xuống dòng)...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DaySpaceTheme.colors.textSecondary.copy(alpha = 0.65f)
                                )
                            }
                            inner()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(bodyFocusRequester)
                            .padding(vertical = 4.dp)
                    )
                    Surface(
                        shape = CircleShape,
                        color = softLavender,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable {
                                imagePickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.AddPhotoAlternate,
                                contentDescription = if (isEnglish) "Add image" else "Thêm ảnh",
                                tint = accentIndigo,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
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
    }

    editingEntry?.let { entry ->
        NotebookEntryEditDialog(
            entry = entry,
            isEnglish = isEnglish,
            onDismiss = { editingEntry = null },
            onSave = { newTitle, newBody ->
                onUpdateEntry(entry.id, newTitle, newBody)
                editingEntry = null
            },
            onRequestDelete = {
                editingEntry = null
                deleteConfirmEntryId = entry.id
            }
        )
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

@Composable
private fun NotebookEntryEditDialog(
    entry: NotebookEntry,
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    onSave: (title: String, body: String) -> Unit,
    onRequestDelete: () -> Unit
) {
    var title by remember(entry.id) { mutableStateOf(entry.title) }
    var body by remember(entry.id) { mutableStateOf(entry.body) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEnglish) "Edit entry" else "Sửa đoạn ghi",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = null)
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (isEnglish) "Title (optional)" else "Tiêu đề (tùy chọn)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text(if (isEnglish) "Content" else "Nội dung") },
                    minLines = 3,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onRequestDelete,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isEnglish) "Delete" else "Xóa")
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onDismiss) {
                            Text(if (isEnglish) "Cancel" else "Hủy")
                        }
                        Button(
                            enabled = body.isNotBlank() || title.isNotBlank(),
                            onClick = { onSave(title, body) }
                        ) {
                            Text(if (isEnglish) "Save" else "Lưu")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotebookImageInlineControlsBar(
    draft: NotebookImageAttachment,
    entries: List<NotebookEntry>,
    pages: List<NotebookPage>,
    isExisting: Boolean,
    isEnglish: Boolean,
    accentIndigo: Color,
    ruleColor: Color,
    isDark: Boolean,
    onUpdateDraft: (NotebookImageAttachment) -> Unit,
    onCancel: () -> Unit,
    onDelete: (() -> Unit)?,
    onSave: () -> Unit
) {
    Surface(
        color = if (isDark) MaterialTheme.colorScheme.surface else Color.White,
        shadowElevation = 6.dp,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .border(1.dp, ruleColor, RoundedCornerShape(22.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Top bar: Title + Remove/Cancel/Save
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEnglish) "Place on Page ${draft.pageNumber}" else "Đặt ảnh · Trang ${draft.pageNumber}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = accentIndigo
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isExisting && onDelete != null) {
                        TextButton(
                            onClick = onDelete,
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text(if (isEnglish) "Remove" else "Xóa", fontSize = 12.sp)
                        }
                    }
                    TextButton(onClick = onCancel) {
                        Text(if (isEnglish) "Cancel" else "Hủy", fontSize = 12.sp)
                    }
                    Button(
                        onClick = onSave,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(if (isEnglish) "Save" else "Lưu", fontSize = 12.sp)
                    }
                }
            }

            // Target entry quick-snap chips ("Đặt cho mục nào")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = draft.targetEntryId == null,
                    onClick = { onUpdateDraft(draft.copy(targetEntryId = null)) },
                    label = { Text(if (isEnglish) "Free" else "Tự do", fontSize = 11.sp) }
                )
                entries.forEach { entry ->
                    val label = entry.title.ifBlank { entry.body.lineSequence().firstOrNull().orEmpty() }.take(18)
                    FilterChip(
                        selected = draft.targetEntryId == entry.id,
                        onClick = {
                            val foundPage = pages.firstOrNull { p -> p.lines.any { it.entryId == entry.id } }
                            val nextPage = foundPage?.pageNumber ?: draft.pageNumber
                            val firstIdx = foundPage?.lines?.indexOfFirst { it.entryId == entry.id }?.coerceAtLeast(0) ?: 0
                            val nextY = if (foundPage != null) {
                                ((firstIdx + 2f) / NotebookPaginator.LINES_PER_PAGE).coerceIn(0.12f, 0.85f)
                            } else draft.offsetYFraction
                            onUpdateDraft(
                                draft.copy(
                                    targetEntryId = entry.id,
                                    pageNumber = nextPage,
                                    offsetYFraction = nextY
                                )
                            )
                        },
                        label = { Text(label.ifBlank { "#${entry.id}" }, maxLines = 1, fontSize = 11.sp) }
                    )
                }
            }

            // Rounded corners + Aspect ratio chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = draft.roundedCorners,
                    onClick = { onUpdateDraft(draft.copy(roundedCorners = !draft.roundedCorners)) },
                    label = {
                        Text(
                            if (draft.roundedCorners) (if (isEnglish) "Rounded" else "Bo góc")
                            else (if (isEnglish) "Square" else "Vuông"),
                            fontSize = 11.sp
                        )
                    }
                )
                NotebookImageAspect.entries.forEach { ratio ->
                    FilterChip(
                        selected = draft.aspectRatio == ratio,
                        onClick = { onUpdateDraft(draft.copy(aspectRatio = ratio)) },
                        label = { Text(if (isEnglish) ratio.labelEn else ratio.labelVi, fontSize = 11.sp) }
                    )
                }
            }

            // Compact Size + Rotation sliders side-by-side
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isEnglish) "Size" else "Kích thước",
                            style = MaterialTheme.typography.labelSmall,
                            color = DaySpaceTheme.colors.textSecondary
                        )
                        Text(
                            text = "${(draft.widthFraction * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = accentIndigo,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Slider(
                        value = draft.widthFraction,
                        onValueChange = { onUpdateDraft(draft.copy(widthFraction = it)) },
                        valueRange = 0.2f..0.9f
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isEnglish) "Rotate" else "Xoay góc",
                            style = MaterialTheme.typography.labelSmall,
                            color = DaySpaceTheme.colors.textSecondary
                        )
                        Text(
                            text = "${draft.rotationDegrees.roundToInt()}°",
                            style = MaterialTheme.typography.labelSmall,
                            color = accentIndigo,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clickable {
                                onUpdateDraft(draft.copy(rotationDegrees = 0f))
                            }
                        )
                    }
                    Slider(
                        value = draft.rotationDegrees,
                        onValueChange = { onUpdateDraft(draft.copy(rotationDegrees = it)) },
                        valueRange = -180f..180f
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RuledNotebookPageCard(
    page: NotebookPage,
    pageImages: List<NotebookImageAttachment>,
    draftImage: NotebookImageAttachment? = null,
    paperBg: Color,
    ruleColor: Color,
    marginLineColor: Color,
    binderHoleColor: Color,
    accentIndigo: Color,
    isDark: Boolean,
    isEnglish: Boolean,
    selectedMetaRow: Int = -1,
    selectedContentRow: Int = -1,
    pulsedRow: Int = -1,
    pulsedAccepted: Boolean = true,
    onTapEmptyRow: (Int) -> Unit = {},
    onTapEntry: (Long) -> Unit,
    onLongPressEntry: (Long) -> Unit,
    onTapImage: (NotebookImageAttachment) -> Unit,
    onMoveImage: (NotebookImageAttachment, Float, Float) -> Unit,
    onUpdateDraftImage: (NotebookImageAttachment) -> Unit = {}
) {
    val lineHeightDp = 28.dp
    val scrollState = rememberScrollState()
    val density = LocalDensity.current

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = paperBg,
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxSize()
            .border(1.dp, ruleColor, RoundedCornerShape(22.dp))
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val pageWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val pageHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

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
                            val isEmptyRow = line == null
                            val isPulsed = pulsedRow == rowIdx
                            val isSelectedTarget = isEmptyRow && (rowIdx == selectedMetaRow || rowIdx == selectedContentRow)
                            val targetSlotBg = when {
                                isPulsed && pulsedAccepted -> accentIndigo.copy(alpha = if (isDark) 0.24f else 0.16f)
                                isPulsed && !pulsedAccepted -> Color(0xFFF59E0B).copy(alpha = if (isDark) 0.24f else 0.18f)
                                isSelectedTarget -> accentIndigo.copy(alpha = if (isDark) 0.14f else 0.08f)
                                isEmptyRow -> ruleColor.copy(alpha = if (isDark) 0.14f else 0.20f)
                                else -> Color.Transparent
                            }
                            val slotBg by animateColorAsState(
                                targetValue = targetSlotBg,
                                animationSpec = tween(durationMillis = 280),
                                label = "notebookSlotBg_$rowIdx"
                            )
                            val slotBorder = when {
                                isPulsed && pulsedAccepted -> accentIndigo.copy(alpha = 0.45f)
                                isPulsed && !pulsedAccepted -> Color(0xFFF59E0B).copy(alpha = 0.55f)
                                isSelectedTarget -> accentIndigo.copy(alpha = 0.28f)
                                isEmptyRow -> ruleColor.copy(alpha = if (isDark) 0.28f else 0.36f)
                                else -> Color.Transparent
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(lineHeightDp)
                                    .then(
                                        when {
                                            line != null && line.kind != NotebookLineKind.SPACER -> {
                                                Modifier.combinedClickable(
                                                    onClick = { onTapEntry(line.entryId) },
                                                    onLongClick = { onLongPressEntry(line.entryId) }
                                                )
                                            }
                                            isEmptyRow -> {
                                                Modifier.clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null,
                                                    onClick = { onTapEmptyRow(rowIdx) }
                                                )
                                            }
                                            else -> Modifier
                                        }
                                    )
                            ) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    drawLine(
                                        color = ruleColor,
                                        start = Offset(0f, size.height - 0.5.dp.toPx()),
                                        end = Offset(size.width, size.height - 0.5.dp.toPx()),
                                        strokeWidth = 0.85.dp.toPx()
                                    )
                                }

                                if (isEmptyRow) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(start = 42.dp, end = 10.dp, top = 2.dp, bottom = 3.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(slotBg)
                                            .border(0.6.dp, slotBorder, RoundedCornerShape(6.dp))
                                    ) {
                                        if (rowIdx == selectedMetaRow || rowIdx == selectedContentRow) {
                                            val previewHint = remember(rowIdx, selectedMetaRow, isEnglish) {
                                                if (rowIdx == selectedMetaRow) {
                                                    NotebookPaginator.formatTimestampMeta(System.currentTimeMillis(), isEnglish)
                                                } else {
                                                    if (isEnglish) "Write content..." else "Viết nội dung vào dòng này..."
                                                }
                                            }
                                            Text(
                                                text = previewHint,
                                                style = TextStyle(
                                                    fontSize = if (rowIdx == selectedMetaRow) 10.5.sp else 12.sp,
                                                    fontWeight = if (rowIdx == selectedMetaRow) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = accentIndigo.copy(alpha = 0.65f),
                                                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier
                                                    .align(Alignment.CenterStart)
                                                    .padding(horizontal = 6.dp)
                                            )
                                        }
                                    }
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

            if (page.lines.isEmpty() && pageImages.isEmpty() && selectedMetaRow < 0) {
                Text(
                    text = if (isEnglish) {
                        "Blank page ${page.pageNumber}\nWrite below to start..."
                    } else {
                        "Trang ${page.pageNumber} trống\nNhập ở khung bên dưới để viết..."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = DaySpaceTheme.colors.textSecondary.copy(alpha = 0.65f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 48.dp, top = 42.dp, end = 20.dp)
                )
            }

            // Attached customizable images overlaid on the page (draggable + tappable to edit)
            pageImages.forEach { img ->
                var dragX by remember(img.id, img.offsetXFraction) { mutableFloatStateOf(img.offsetXFraction) }
                var dragY by remember(img.id, img.offsetYFraction) { mutableFloatStateOf(img.offsetYFraction) }
                val imgShape = if (img.roundedCorners) RoundedCornerShape(14.dp) else RectangleShape
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = ((dragX - img.widthFraction / 2f) * pageWidthPx).roundToInt(),
                                y = ((dragY - 0.15f) * pageHeightPx).roundToInt()
                            )
                        }
                        .width(maxWidth * img.widthFraction)
                        .then(if (img.aspectRatio.ratio != null) Modifier.aspectRatio(img.aspectRatio.ratio) else Modifier)
                        .graphicsLayer { rotationZ = img.rotationDegrees }
                        .shadow(4.dp, imgShape)
                        .clip(imgShape)
                        .clickable { onTapImage(img) }
                        .pointerInput(img.id) {
                            detectDragGestures(
                                onDragEnd = { onMoveImage(img, dragX, dragY) }
                            ) { change, dragAmount ->
                                change.consume()
                                dragX = (dragX + dragAmount.x / pageWidthPx).coerceIn(0.08f, 0.92f)
                                dragY = (dragY + dragAmount.y / pageHeightPx).coerceIn(0.08f, 0.92f)
                            }
                        }
                ) {
                    AsyncImage(
                        model = File(img.imagePath),
                        contentDescription = null,
                        contentScale = if (img.aspectRatio == NotebookImageAspect.FREE) ContentScale.Fit else ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Active live draft image being placed/resized/rotated directly on this real notebook page
            if (draftImage != null) {
                val draftShape = if (draftImage.roundedCorners) RoundedCornerShape(14.dp) else RectangleShape
                val latestDraft by androidx.compose.runtime.rememberUpdatedState(draftImage)
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = ((draftImage.offsetXFraction - draftImage.widthFraction / 2f) * pageWidthPx).roundToInt(),
                                y = ((draftImage.offsetYFraction - 0.15f) * pageHeightPx).roundToInt()
                            )
                        }
                        .width(maxWidth * draftImage.widthFraction)
                        .then(if (draftImage.aspectRatio.ratio != null) Modifier.aspectRatio(draftImage.aspectRatio.ratio) else Modifier)
                        .graphicsLayer { rotationZ = draftImage.rotationDegrees }
                        .shadow(8.dp, draftShape)
                        .clip(draftShape)
                        .border(2.dp, accentIndigo, draftShape)
                        .pointerInput(draftImage.id) {
                            detectTransformGestures { _, pan, zoom, rotation ->
                                val cur = latestDraft
                                val nextX = (cur.offsetXFraction + pan.x / pageWidthPx).coerceIn(0.08f, 0.92f)
                                val nextY = (cur.offsetYFraction + pan.y / pageHeightPx).coerceIn(0.08f, 0.92f)
                                val nextWidth = (cur.widthFraction * zoom).coerceIn(0.2f, 0.9f)
                                val nextRot = ((cur.rotationDegrees + rotation + 180f).mod(360f)) - 180f
                                onUpdateDraftImage(
                                    cur.copy(
                                        offsetXFraction = nextX,
                                        offsetYFraction = nextY,
                                        widthFraction = nextWidth,
                                        rotationDegrees = nextRot
                                    )
                                )
                            }
                        }
                ) {
                    AsyncImage(
                        model = File(draftImage.imagePath),
                        contentDescription = null,
                        contentScale = if (draftImage.aspectRatio == NotebookImageAspect.FREE) ContentScale.Fit else ContentScale.Crop,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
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

private fun copyNotebookImageToFiles(context: Context, uri: Uri): String? {
    return runCatching {
        val dir = File(context.filesDir, "notebook_images").apply { mkdirs() }
        val outFile = File(dir, "nb_${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            outFile.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: return null
        outFile.absolutePath
    }.getOrNull()
}

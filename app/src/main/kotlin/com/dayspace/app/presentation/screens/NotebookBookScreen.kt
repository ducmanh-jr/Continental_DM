package com.dayspace.app.presentation.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import com.dayspace.app.domain.model.NotebookEntry
import com.dayspace.app.domain.model.NotebookImageAspect
import com.dayspace.app.domain.model.NotebookImageAttachment
import com.dayspace.app.domain.model.NotebookKind
import com.dayspace.app.domain.model.NotebookLineKind
import com.dayspace.app.domain.model.NotebookPage
import com.dayspace.app.domain.model.NotebookPaginator
import com.dayspace.app.ui.theme.DaySpaceTheme
import kotlinx.coroutines.launch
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
    onAddEntry: (title: String, body: String) -> Unit,
    onUpdateEntry: (entryId: Long, title: String, body: String) -> Unit = { _, _, _ -> },
    onNewPage: () -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onSaveImage: (NotebookImageAttachment) -> Unit = {},
    onDeleteImage: (Long) -> Unit = {},
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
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
    var editingEntry by remember { mutableStateOf<NotebookEntry?>(null) }
    var deleteConfirmEntryId by remember { mutableStateOf<Long?>(null) }
    var editingImageDraft by remember { mutableStateOf<NotebookImageAttachment?>(null) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val savedPath = copyNotebookImageToFiles(context, uri)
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

        // Ruled-Paper HorizontalPager (20 fixed-height lines per page + attached images)
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp)
        ) { pageIdx ->
            val page = pages[pageIdx]
            val pageImages = remember(images, page.pageNumber) {
                images.filter { it.pageNumber == page.pageNumber }
            }
            RuledNotebookPageCard(
                page = page,
                pageImages = pageImages,
                paperBg = paperBg,
                ruleColor = ruleColor,
                marginLineColor = marginLineColor,
                binderHoleColor = binderHoleColor,
                accentIndigo = accentIndigo,
                isDark = isDark,
                isEnglish = isEnglish,
                onTapEntry = { entryId ->
                    editingEntry = entries.firstOrNull { it.id == entryId }
                },
                onLongPressEntry = { entryId ->
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    editingEntry = entries.firstOrNull { it.id == entryId }
                },
                onTapImage = { img -> editingImageDraft = img },
                onMoveImage = { img, newX, newY ->
                    onSaveImage(img.copy(offsetXFraction = newX, offsetYFraction = newY))
                }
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

    editingImageDraft?.let { draft ->
        val isExisting = images.any { it.id == draft.id }
        NotebookImageEditorDialog(
            initial = draft,
            entries = entries,
            pages = pages,
            isExisting = isExisting,
            isEnglish = isEnglish,
            onDismiss = { editingImageDraft = null },
            onSave = { saved ->
                onSaveImage(saved)
                editingImageDraft = null
                val targetPageIndex = (saved.pageNumber - 1).coerceIn(0, pages.lastIndex.coerceAtLeast(0))
                scope.launch { pagerState.animateScrollToPage(targetPageIndex) }
            },
            onDelete = if (isExisting) {
                {
                    onDeleteImage(draft.id)
                    editingImageDraft = null
                }
            } else null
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
private fun NotebookImageEditorDialog(
    initial: NotebookImageAttachment,
    entries: List<NotebookEntry>,
    pages: List<NotebookPage>,
    isExisting: Boolean,
    isEnglish: Boolean,
    onDismiss: () -> Unit,
    onSave: (NotebookImageAttachment) -> Unit,
    onDelete: (() -> Unit)?
) {
    var targetEntryId by remember(initial.id) { mutableStateOf(initial.targetEntryId) }
    var pageNumber by remember(initial.id) { mutableIntStateOf(initial.pageNumber) }
    var roundedCorners by remember(initial.id) { mutableStateOf(initial.roundedCorners) }
    var aspectRatio by remember(initial.id) { mutableStateOf(initial.aspectRatio) }
    var widthFraction by remember(initial.id) { mutableFloatStateOf(initial.widthFraction) }
    var rotationDegrees by remember(initial.id) { mutableFloatStateOf(initial.rotationDegrees) }
    var offsetXFraction by remember(initial.id) { mutableFloatStateOf(initial.offsetXFraction) }
    var offsetYFraction by remember(initial.id) { mutableFloatStateOf(initial.offsetYFraction) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEnglish) "Customize notebook image" else "Tùy chỉnh ảnh vào vở",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = null)
                    }
                }

                // Live interactive preview (supports drag, pinch-resize, two-finger rotate)
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFFFFFDF8))
                        .border(1.dp, Color(0xFFE0DEF5), RoundedCornerShape(18.dp))
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, rotation ->
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                offsetXFraction = (offsetXFraction + pan.x / w).coerceIn(0.08f, 0.92f)
                                offsetYFraction = (offsetYFraction + pan.y / h).coerceIn(0.08f, 0.92f)
                                widthFraction = (widthFraction * zoom).coerceIn(0.2f, 0.9f)
                                rotationDegrees = ((rotationDegrees + rotation + 180f).mod(360f)) - 180f
                            }
                        }
                ) {
                    val boxW = constraints.maxWidth.toFloat()
                    val boxH = constraints.maxHeight.toFloat()
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val step = 22.dp.toPx()
                        var y = step
                        while (y < size.height) {
                            drawLine(
                                color = Color(0xFFE0DEF5),
                                start = Offset(0f, y),
                                end = Offset(size.width, y),
                                strokeWidth = 0.8.dp.toPx()
                            )
                            y += step
                        }
                    }
                    val imgShape = if (roundedCorners) RoundedCornerShape(14.dp) else RectangleShape
                    val imgModifier = Modifier
                        .width(maxWidth * widthFraction)
                        .then(if (aspectRatio.ratio != null) Modifier.aspectRatio(aspectRatio.ratio!!) else Modifier)
                        .graphicsLayer {
                            rotationZ = rotationDegrees
                        }
                        .shadow(4.dp, imgShape)
                        .clip(imgShape)
                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = ((offsetXFraction - widthFraction / 2f) * boxW).roundToInt(),
                                    y = ((offsetYFraction - 0.25f) * boxH).roundToInt()
                                )
                            }
                    ) {
                        AsyncImage(
                            model = File(initial.imagePath),
                            contentDescription = null,
                            contentScale = if (aspectRatio == NotebookImageAspect.FREE) ContentScale.Fit else ContentScale.Crop,
                            modifier = imgModifier
                        )
                    }
                }
                Text(
                    text = if (isEnglish) {
                        "Tip: Drag, pinch, or rotate with 2 fingers on preview"
                    } else {
                        "Mẹo: Kéo, phóng to/thu nhỏ hoặc xoay bằng 2 ngón ngay trên khung xem trước"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = DaySpaceTheme.colors.textSecondary
                )

                // 1. Target entry selector ("Đặt cho mục nào")
                Text(
                    text = if (isEnglish) "Place for entry" else "Đặt cho mục nào",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = DaySpaceTheme.colors.textPrimary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = targetEntryId == null,
                        onClick = { targetEntryId = null },
                        label = {
                            Text(if (isEnglish) "Page $pageNumber (Free)" else "Trang $pageNumber (Tự do)")
                        }
                    )
                    entries.forEach { entry ->
                        val label = entry.title.ifBlank { entry.body.lineSequence().firstOrNull().orEmpty() }.take(20)
                        FilterChip(
                            selected = targetEntryId == entry.id,
                            onClick = {
                                targetEntryId = entry.id
                                val foundPage = pages.firstOrNull { p -> p.lines.any { it.entryId == entry.id } }
                                if (foundPage != null) {
                                    pageNumber = foundPage.pageNumber
                                    val firstIdx = foundPage.lines.indexOfFirst { it.entryId == entry.id }.coerceAtLeast(0)
                                    offsetYFraction = ((firstIdx + 2f) / NotebookPaginator.LINES_PER_PAGE).coerceIn(0.12f, 0.85f)
                                }
                            },
                            label = { Text(label.ifBlank { "#${entry.id}" }, maxLines = 1) }
                        )
                    }
                }

                // 2. Rounded corners toggle ("Bo góc hoặc không")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isEnglish) "Rounded corners" else "Bo góc ảnh",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    Switch(
                        checked = roundedCorners,
                        onCheckedChange = { roundedCorners = it }
                    )
                }

                // 3. Aspect ratio selector ("Chọn tỷ lệ")
                Text(
                    text = if (isEnglish) "Aspect ratio" else "Tỷ lệ khung ảnh",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = DaySpaceTheme.colors.textPrimary
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NotebookImageAspect.entries.forEach { ratio ->
                        FilterChip(
                            selected = aspectRatio == ratio,
                            onClick = { aspectRatio = ratio },
                            label = { Text(if (isEnglish) ratio.labelEn else ratio.labelVi) }
                        )
                    }
                }

                // 4. Size slider ("Kích thước")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isEnglish) "Size" else "Kích thước",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = DaySpaceTheme.colors.textPrimary
                    )
                    Text(
                        text = "${(widthFraction * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = widthFraction,
                    onValueChange = { widthFraction = it },
                    valueRange = 0.2f..0.9f
                )

                // 5. Free rotation angle ("Xoay mọi góc độ")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Icon(Icons.Filled.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(
                            text = if (isEnglish) "Rotation angle" else "Góc xoay tùy chỉnh",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = DaySpaceTheme.colors.textPrimary
                        )
                    }
                    Text(
                        text = "${rotationDegrees.roundToInt()}°",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Slider(
                    value = rotationDegrees,
                    onValueChange = { rotationDegrees = it },
                    valueRange = -180f..180f
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(-45f, -15f, 0f, 15f, 45f, 90f).forEach { preset ->
                        FilterChip(
                            selected = rotationDegrees.roundToInt() == preset.roundToInt(),
                            onClick = { rotationDegrees = preset },
                            label = { Text("${preset.roundToInt()}°") }
                        )
                    }
                }

                HorizontalDivider(thickness = 0.5.dp, color = DaySpaceTheme.colors.divider)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isExisting && onDelete != null) {
                        TextButton(
                            onClick = onDelete,
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Text(if (isEnglish) "Remove" else "Xóa ảnh")
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = onDismiss) {
                            Text(if (isEnglish) "Cancel" else "Hủy")
                        }
                        Button(
                            onClick = {
                                onSave(
                                    initial.copy(
                                        targetEntryId = targetEntryId,
                                        pageNumber = pageNumber,
                                        roundedCorners = roundedCorners,
                                        aspectRatio = aspectRatio,
                                        widthFraction = widthFraction,
                                        rotationDegrees = rotationDegrees,
                                        offsetXFraction = offsetXFraction,
                                        offsetYFraction = offsetYFraction
                                    )
                                )
                            }
                        ) {
                            Text(if (isEnglish) "Save" else "Lưu")
                        }
                    }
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
    paperBg: Color,
    ruleColor: Color,
    marginLineColor: Color,
    binderHoleColor: Color,
    accentIndigo: Color,
    isDark: Boolean,
    isEnglish: Boolean,
    onTapEntry: (Long) -> Unit,
    onLongPressEntry: (Long) -> Unit,
    onTapImage: (NotebookImageAttachment) -> Unit,
    onMoveImage: (NotebookImageAttachment, Float, Float) -> Unit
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
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(lineHeightDp)
                                    .then(
                                        if (line != null && line.kind != NotebookLineKind.SPACER) {
                                            Modifier.combinedClickable(
                                                onClick = { onTapEntry(line.entryId) },
                                                onLongClick = { onLongPressEntry(line.entryId) }
                                            )
                                        } else Modifier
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

            if (page.lines.isEmpty() && pageImages.isEmpty()) {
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

package com.dayspace.app.domain.model

import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

enum class NotebookKind(val titleVi: String, val titleEn: String) {
    JOURNAL("Quyển vở Nhật ký", "Journal Notebook"),
    NOTE("Quyển vở Ghi chú", "Notes Notebook")
}

data class NotebookEntry(
    val id: Long,
    val timestampMillis: Long,
    val title: String = "",
    val body: String,
    val startsNewPage: Boolean = false
)

enum class NotebookImageAspect(val labelVi: String, val labelEn: String, val ratio: Float?) {
    FREE("Tự do", "Free", null),
    SQUARE("1:1", "1:1", 1f),
    LANDSCAPE_4_3("4:3", "4:3", 4f / 3f),
    PORTRAIT_3_4("3:4", "3:4", 3f / 4f),
    WIDE_16_9("16:9", "16:9", 16f / 9f)
}

data class NotebookImageAttachment(
    val id: Long,
    val imagePath: String,
    val targetEntryId: Long? = null,
    val pageNumber: Int = 1,
    val roundedCorners: Boolean = true,
    val aspectRatio: NotebookImageAspect = NotebookImageAspect.FREE,
    val widthFraction: Float = 0.48f,
    val rotationDegrees: Float = 0f,
    val offsetXFraction: Float = 0.5f,
    val offsetYFraction: Float = 0.45f
)

enum class NotebookLineKind {
    META,
    TITLE,
    BODY,
    SPACER
}

data class NotebookRenderedLine(
    val entryId: Long,
    val text: String,
    val kind: NotebookLineKind
)

data class NotebookPage(
    val pageNumber: Int,
    val lines: List<NotebookRenderedLine>
)

data class NotebookTapEvaluation(
    val canWrite: Boolean,
    val metaRowIndex: Int,
    val contentRowIndex: Int,
    val freeRowsOnPage: Int
)

object NotebookPaginator {
    const val LINES_PER_PAGE = 20
    private const val MAX_CHARS_PER_LINE = 38

    fun formatTimestampMeta(
        timestampMillis: Long,
        isEnglish: Boolean,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val zdt = Instant.ofEpochMilli(timestampMillis).atZone(zoneId)
        val dayLabel = when (zdt.dayOfWeek) {
            DayOfWeek.MONDAY -> if (isEnglish) "Mon" else "Thứ 2"
            DayOfWeek.TUESDAY -> if (isEnglish) "Tue" else "Thứ 3"
            DayOfWeek.WEDNESDAY -> if (isEnglish) "Wed" else "Thứ 4"
            DayOfWeek.THURSDAY -> if (isEnglish) "Thu" else "Thứ 5"
            DayOfWeek.FRIDAY -> if (isEnglish) "Fri" else "Thứ 6"
            DayOfWeek.SATURDAY -> if (isEnglish) "Sat" else "Thứ 7"
            DayOfWeek.SUNDAY -> if (isEnglish) "Sun" else "CN"
        }
        val dateStr = zdt.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
        val timeStr = zdt.format(DateTimeFormatter.ofPattern("HH:mm"))
        return "$dayLabel · $dateStr · $timeStr"
    }

    fun paginate(
        entries: List<NotebookEntry>,
        isEnglish: Boolean,
        hasTrailingBlankPage: Boolean = false,
        maxLinesPerPage: Int = LINES_PER_PAGE,
        maxCharsPerLine: Int = MAX_CHARS_PER_LINE,
        lineWrapper: ((text: String, isBold: Boolean) -> List<String>)? = null
    ): List<NotebookPage> {
        if (entries.isEmpty()) {
            return listOf(NotebookPage(pageNumber = 1, lines = emptyList()))
        }

        val pages = mutableListOf<MutableList<NotebookRenderedLine>>()
        var currentPage = mutableListOf<NotebookRenderedLine>()
        pages += currentPage

        entries.forEachIndexed { index, entry ->
            val entryLines = buildEntryLines(entry, isEnglish, maxCharsPerLine, lineWrapper)
            val minLinesToStart = entryLines.size.coerceAtMost(2)
            if (currentPage.isNotEmpty() && (entry.startsNewPage || currentPage.size + minLinesToStart > maxLinesPerPage)) {
                currentPage = mutableListOf()
                pages += currentPage
            }

            entryLines.forEach { line ->
                if (currentPage.size >= maxLinesPerPage) {
                    currentPage = mutableListOf()
                    pages += currentPage
                }
                currentPage += line
            }

            val nextEntry = entries.getOrNull(index + 1)
            if (nextEntry != null && !nextEntry.startsNewPage && currentPage.size <= maxLinesPerPage - 3) {
                currentPage += NotebookRenderedLine(
                    entryId = entry.id,
                    text = "",
                    kind = NotebookLineKind.SPACER
                )
            }
        }

        if (hasTrailingBlankPage && pages.last().isNotEmpty()) {
            pages.add(mutableListOf())
        }

        return pages.mapIndexed { idx, lines ->
            NotebookPage(pageNumber = idx + 1, lines = lines)
        }
    }

    fun evaluateEmptyRowTap(
        page: NotebookPage,
        tappedRowIndex: Int,
        maxLinesPerPage: Int = LINES_PER_PAGE
    ): NotebookTapEvaluation {
        val used = page.lines.size.coerceIn(0, maxLinesPerPage)
        val freeRows = (maxLinesPerPage - used).coerceAtLeast(0)
        if (tappedRowIndex !in used until maxLinesPerPage || freeRows < 2) {
            return NotebookTapEvaluation(
                canWrite = false,
                metaRowIndex = -1,
                contentRowIndex = -1,
                freeRowsOnPage = freeRows
            )
        }
        val metaRow = when {
            used == 0 -> 0
            used <= maxLinesPerPage - 3 -> used + 1
            else -> used
        }
        return NotebookTapEvaluation(
            canWrite = true,
            metaRowIndex = metaRow,
            contentRowIndex = metaRow + 1,
            freeRowsOnPage = freeRows
        )
    }

    private fun buildEntryLines(
        entry: NotebookEntry,
        isEnglish: Boolean,
        maxCharsPerLine: Int,
        lineWrapper: ((text: String, isBold: Boolean) -> List<String>)? = null
    ): List<NotebookRenderedLine> {
        val out = mutableListOf<NotebookRenderedLine>()
        out += NotebookRenderedLine(
            entryId = entry.id,
            text = formatTimestampMeta(entry.timestampMillis, isEnglish),
            kind = NotebookLineKind.META
        )
        val cleanTitle = entry.title.trim()
        val normalizedBody = entry.body.replace("\r\n", "\n").replace('\r', '\n').trimEnd()
        val bodyDuplicatesTitle = cleanTitle.isNotEmpty() && normalizedBody.trim() == cleanTitle
        if (cleanTitle.isNotEmpty()) {
            val wrappedTitle = lineWrapper?.invoke(cleanTitle, true) ?: wrapText(cleanTitle, maxCharsPerLine)
            wrappedTitle.forEach { line ->
                out += NotebookRenderedLine(
                    entryId = entry.id,
                    text = line,
                    kind = NotebookLineKind.TITLE
                )
            }
        }
        if (normalizedBody.isNotBlank() && !bodyDuplicatesTitle) {
            val bodyParagraphs = normalizedBody.split('\n')
            bodyParagraphs.forEach { para ->
                if (para.isBlank()) {
                    out += NotebookRenderedLine(
                        entryId = entry.id,
                        text = "",
                        kind = NotebookLineKind.BODY
                    )
                } else {
                    val trimmed = para.trim()
                    val wrappedBody = lineWrapper?.invoke(trimmed, false) ?: wrapText(trimmed, maxCharsPerLine)
                    wrappedBody.forEach { wrapped ->
                        out += NotebookRenderedLine(
                            entryId = entry.id,
                            text = wrapped,
                            kind = NotebookLineKind.BODY
                        )
                    }
                }
            }
        }
        return out
    }

    private fun wrapText(text: String, maxChars: Int): List<String> {
        if (text.length <= maxChars) return listOf(text)
        val result = mutableListOf<String>()
        val words = text.split(Regex("\\s+"))
        val current = StringBuilder()
        for (word in words) {
            if (word.length > maxChars) {
                if (current.isNotEmpty()) {
                    result += current.toString()
                    current.clear()
                }
                var idx = 0
                while (idx < word.length) {
                    val end = (idx + maxChars).coerceAtMost(word.length)
                    result += word.substring(idx, end)
                    idx = end
                }
            } else if (current.isEmpty()) {
                current.append(word)
            } else if (current.length + 1 + word.length <= maxChars) {
                current.append(' ').append(word)
            } else {
                result += current.toString()
                current.clear()
                current.append(word)
            }
        }
        if (current.isNotEmpty()) {
            result += current.toString()
        }
        return result
    }
}

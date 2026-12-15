package com.dayspace.app

import com.dayspace.app.domain.model.NotebookEntry
import com.dayspace.app.domain.model.NotebookPaginator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NotebookPaginatorTest {

    @Test
    fun paginate_continuesNextEntryOnSamePageWhenStartsNewPageIsFalse() {
        val firstEntryBody = (1..11).joinToString("\n") { "Dòng đầu $it" } // 1 meta + 11 body = 12 lines
        val secondEntryBody = (1..9).joinToString("\n") { "Dòng sau $it" } // 1 meta + 9 body = 10 lines

        val entries = listOf(
            NotebookEntry(id = 1L, timestampMillis = 1_700_000_000_000L, body = firstEntryBody, startsNewPage = false),
            NotebookEntry(id = 2L, timestampMillis = 1_700_010_000_000L, body = secondEntryBody, startsNewPage = false)
        )

        val pages = NotebookPaginator.paginate(entries = entries, isEnglish = false)

        assertEquals(2, pages.size)
        // Page 1 must be filled completely to 20 lines (12 from entry 1 + 1 spacer + 7 from entry 2)
        assertEquals(NotebookPaginator.LINES_PER_PAGE, pages[0].lines.size)
        assertTrue(
            "Entry 2 should continue on Page 1 instead of jumping to Page 2",
            pages[0].lines.any { it.entryId == 2L }
        )
        // Only the remaining 3 lines of entry 2 spill onto Page 2
        assertEquals(3, pages[1].lines.size)
        assertTrue(pages[1].lines.all { it.entryId == 2L })
    }

    @Test
    fun paginate_startsNewPageOnlyWhenStartsNewPageIsTrue() {
        val entries = listOf(
            NotebookEntry(id = 1L, timestampMillis = 1_700_000_000_000L, body = "Buổi sáng", startsNewPage = false),
            NotebookEntry(id = 2L, timestampMillis = 1_700_010_000_000L, body = "Buổi tối", startsNewPage = true)
        )

        val pages = NotebookPaginator.paginate(entries = entries, isEnglish = false)

        assertEquals(2, pages.size)
        assertTrue(pages[0].lines.all { it.entryId == 1L })
        assertTrue(pages[1].lines.all { it.entryId == 2L })
    }

    @Test
    fun paginate_packsMultipleShortEntriesFromDifferentTimesOntoSamePage() {
        val entries = listOf(
            NotebookEntry(id = 1L, timestampMillis = 1_700_000_000_000L, body = "Sáng nay đi chạy bộ", startsNewPage = false),
            NotebookEntry(id = 2L, timestampMillis = 1_700_015_000_000L, body = "Chiều làm xong báo cáo", startsNewPage = false),
            NotebookEntry(id = 3L, timestampMillis = 1_700_030_000_000L, body = "Tối đọc thêm 20 trang sách", startsNewPage = false)
        )

        val pages = NotebookPaginator.paginate(entries = entries, isEnglish = false)

        assertEquals(1, pages.size)
        assertTrue(pages[0].lines.any { it.entryId == 1L })
        assertTrue(pages[0].lines.any { it.entryId == 2L })
        assertTrue(pages[0].lines.any { it.entryId == 3L })
    }
}

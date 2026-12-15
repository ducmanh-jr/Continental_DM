package com.dayspace.app

import com.dayspace.app.domain.model.NotebookEntry
import com.dayspace.app.domain.model.NotebookLineKind
import com.dayspace.app.domain.model.NotebookPaginator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        assertEquals(NotebookPaginator.LINES_PER_PAGE, pages[0].lines.size)
        assertTrue(
            "Entry 2 should continue on Page 1 instead of jumping to Page 2",
            pages[0].lines.any { it.entryId == 2L }
        )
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

    @Test
    fun paginate_neverOrphansMetaLineAloneWhenOnlyOneLineRemains() {
        // Entry 1 uses 19 lines (1 meta + 18 body = 19 lines), leaving only 1 line on Page 1.
        val firstEntryBody = (1..18).joinToString("\n") { "Dòng $it" }
        val entries = listOf(
            NotebookEntry(id = 1L, timestampMillis = 1_700_000_000_000L, body = firstEntryBody, startsNewPage = false),
            NotebookEntry(id = 2L, timestampMillis = 1_700_010_000_000L, body = "Mục tiếp theo", startsNewPage = false)
        )

        val pages = NotebookPaginator.paginate(entries = entries, isEnglish = false)

        assertEquals(2, pages.size)
        assertEquals(19, pages[0].lines.size)
        assertTrue(pages[0].lines.all { it.entryId == 1L })
        assertEquals(2, pages[1].lines.size)
        assertEquals(NotebookLineKind.META, pages[1].lines[0].kind)
        assertEquals(NotebookLineKind.BODY, pages[1].lines[1].kind)
    }

    @Test
    fun paginate_allowsWritingEntryWhenExactlyTwoLinesRemainOnPage() {
        // Entry 1 uses 18 lines (1 meta + 17 body = 18 lines), leaving exactly 2 lines on Page 1.
        val firstEntryBody = (1..17).joinToString("\n") { "Dòng $it" }
        val entries = listOf(
            NotebookEntry(id = 1L, timestampMillis = 1_700_000_000_000L, body = firstEntryBody, startsNewPage = false),
            NotebookEntry(id = 2L, timestampMillis = 1_700_010_000_000L, body = "Ghi nhanh", startsNewPage = false)
        )

        val pages = NotebookPaginator.paginate(entries = entries, isEnglish = false)

        assertEquals(1, pages.size)
        assertEquals(20, pages[0].lines.size)
        assertEquals(2L, pages[0].lines[18].entryId)
        assertEquals(NotebookLineKind.META, pages[0].lines[18].kind)
        assertEquals(2L, pages[0].lines[19].entryId)
        assertEquals(NotebookLineKind.BODY, pages[0].lines[19].kind)
    }

    @Test
    fun paginate_doesNotDuplicateTitleWhenBodyMatchesTitle() {
        val entries = listOf(
            NotebookEntry(id = 1L, timestampMillis = 1_700_000_000_000L, title = "Tiêu đề ngắn", body = "Tiêu đề ngắn")
        )

        val pages = NotebookPaginator.paginate(entries = entries, isEnglish = false)

        assertEquals(1, pages.size)
        assertEquals(2, pages[0].lines.size)
        assertEquals(NotebookLineKind.META, pages[0].lines[0].kind)
        assertEquals(NotebookLineKind.TITLE, pages[0].lines[1].kind)
    }

    @Test
    fun evaluateEmptyRowTap_requiresAtLeastTwoFreeCellsForDateAndContent() {
        val body18 = (1..17).joinToString("\n") { "L$it" } // 18 lines used -> rows 18, 19 free (2 cells)
        val page18 = NotebookPaginator.paginate(
            listOf(NotebookEntry(1L, 1_700_000_000_000L, body = body18)),
            isEnglish = false
        ).first()
        val okEval = NotebookPaginator.evaluateEmptyRowTap(page18, tappedRowIndex = 18)
        assertTrue(okEval.canWrite)
        assertEquals(18, okEval.metaRowIndex)
        assertEquals(19, okEval.contentRowIndex)
        assertEquals(2, okEval.freeRowsOnPage)

        val body19 = (1..18).joinToString("\n") { "L$it" } // 19 lines used -> only row 19 free (1 cell)
        val page19 = NotebookPaginator.paginate(
            listOf(NotebookEntry(1L, 1_700_000_000_000L, body = body19)),
            isEnglish = false
        ).first()
        val rejectedEval = NotebookPaginator.evaluateEmptyRowTap(page19, tappedRowIndex = 19)
        assertFalse(rejectedEval.canWrite)
        assertEquals(1, rejectedEval.freeRowsOnPage)
    }
}

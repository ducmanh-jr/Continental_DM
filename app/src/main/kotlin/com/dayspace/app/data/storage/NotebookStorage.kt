package com.dayspace.app.data.storage

import android.content.Context
import com.dayspace.app.domain.model.NotebookEntry
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class NotebookBookData(
    val journalEntries: List<NotebookEntry> = emptyList(),
    val noteEntries: List<NotebookEntry> = emptyList(),
    val journalTrailingBlankPage: Boolean = false,
    val noteTrailingBlankPage: Boolean = false
)

object NotebookStorage {
    private const val FILE_NAME = "dayspace_notebooks_v1.json"

    fun load(context: Context): NotebookBookData {
        val file = File(context.filesDir, FILE_NAME)
        if (!file.exists()) return NotebookBookData()
        return runCatching {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            NotebookBookData(
                journalEntries = decodeList(root.optJSONArray("journals")),
                noteEntries = decodeList(root.optJSONArray("notes")),
                journalTrailingBlankPage = root.optBoolean("journalBlank", false),
                noteTrailingBlankPage = root.optBoolean("noteBlank", false)
            )
        }.getOrElse { NotebookBookData() }
    }

    fun save(context: Context, data: NotebookBookData) {
        runCatching {
            val root = JSONObject().apply {
                put("journals", encodeList(data.journalEntries))
                put("notes", encodeList(data.noteEntries))
                put("journalBlank", data.journalTrailingBlankPage)
                put("noteBlank", data.noteTrailingBlankPage)
            }
            val file = File(context.filesDir, FILE_NAME)
            val tmp = File(context.filesDir, "$FILE_NAME.tmp")
            tmp.writeText(root.toString(), Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                tmp.copyTo(file, overwrite = true)
                tmp.delete()
            }
        }
    }

    private fun decodeList(arr: JSONArray?): List<NotebookEntry> {
        if (arr == null) return emptyList()
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val body = obj.optString("body", "")
                if (body.isBlank()) continue
                add(
                    NotebookEntry(
                        id = obj.optLong("id", System.currentTimeMillis() + i),
                        timestampMillis = obj.optLong("ts", System.currentTimeMillis()),
                        title = obj.optString("title", ""),
                        body = body,
                        startsNewPage = obj.optBoolean("newPage", false)
                    )
                )
            }
        }
    }

    private fun encodeList(entries: List<NotebookEntry>): JSONArray {
        val arr = JSONArray()
        entries.forEach { e ->
            arr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("ts", e.timestampMillis)
                    put("title", e.title)
                    put("body", e.body)
                    put("newPage", e.startsNewPage)
                }
            )
        }
        return arr
    }
}

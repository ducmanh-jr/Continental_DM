package com.dayspace.app.data.storage

import android.content.Context
import com.dayspace.app.domain.model.NotebookEntry
import com.dayspace.app.domain.model.NotebookImageAspect
import com.dayspace.app.domain.model.NotebookImageAttachment
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class NotebookBookData(
    val journalEntries: List<NotebookEntry> = emptyList(),
    val noteEntries: List<NotebookEntry> = emptyList(),
    val journalImages: List<NotebookImageAttachment> = emptyList(),
    val noteImages: List<NotebookImageAttachment> = emptyList(),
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
                journalImages = decodeImages(root.optJSONArray("journalImages")),
                noteImages = decodeImages(root.optJSONArray("noteImages")),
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
                put("journalImages", encodeImages(data.journalImages))
                put("noteImages", encodeImages(data.noteImages))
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
                val title = obj.optString("title", "")
                val body = obj.optString("body", "")
                if (body.isBlank() && title.isBlank()) continue
                add(
                    NotebookEntry(
                        id = obj.optLong("id", System.currentTimeMillis() + i),
                        timestampMillis = obj.optLong("ts", System.currentTimeMillis()),
                        title = title,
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

    private fun decodeImages(arr: JSONArray?): List<NotebookImageAttachment> {
        if (arr == null) return emptyList()
        return buildList(arr.length()) {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val path = obj.optString("path", "")
                if (path.isBlank()) continue
                val aspectName = obj.optString("aspect", NotebookImageAspect.FREE.name)
                val aspect = runCatching { NotebookImageAspect.valueOf(aspectName) }.getOrDefault(NotebookImageAspect.FREE)
                val targetId = if (obj.has("targetEntryId") && !obj.isNull("targetEntryId")) {
                    obj.optLong("targetEntryId", -1L).takeIf { it > 0L }
                } else null
                add(
                    NotebookImageAttachment(
                        id = obj.optLong("id", System.currentTimeMillis() + i),
                        imagePath = path,
                        targetEntryId = targetId,
                        pageNumber = obj.optInt("page", 1).coerceAtLeast(1),
                        roundedCorners = obj.optBoolean("rounded", true),
                        aspectRatio = aspect,
                        widthFraction = obj.optDouble("widthFrac", 0.48).toFloat().coerceIn(0.2f, 0.92f),
                        rotationDegrees = obj.optDouble("rotation", 0.0).toFloat(),
                        offsetXFraction = obj.optDouble("offsetX", 0.5).toFloat().coerceIn(0.05f, 0.95f),
                        offsetYFraction = obj.optDouble("offsetY", 0.45).toFloat().coerceIn(0.05f, 0.95f)
                    )
                )
            }
        }
    }

    private fun encodeImages(images: List<NotebookImageAttachment>): JSONArray {
        val arr = JSONArray()
        images.forEach { img ->
            arr.put(
                JSONObject().apply {
                    put("id", img.id)
                    put("path", img.imagePath)
                    if (img.targetEntryId != null) {
                        put("targetEntryId", img.targetEntryId)
                    } else {
                        put("targetEntryId", JSONObject.NULL)
                    }
                    put("page", img.pageNumber)
                    put("rounded", img.roundedCorners)
                    put("aspect", img.aspectRatio.name)
                    put("widthFrac", img.widthFraction.toDouble())
                    put("rotation", img.rotationDegrees.toDouble())
                    put("offsetX", img.offsetXFraction.toDouble())
                    put("offsetY", img.offsetYFraction.toDouble())
                }
            )
        }
        return arr
    }
}

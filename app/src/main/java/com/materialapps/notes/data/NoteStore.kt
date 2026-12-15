package com.materialapps.notes.data

import android.content.Context
import com.materialapps.notes.model.Note
import com.materialapps.notes.model.NoteSpan
import org.json.JSONArray
import java.io.File

object NoteStore {

    private const val NOTES_DIR = "notes"
    private const val QUARANTINE_DIR = "notes-quarantine"
    private const val LEGACY_FILE = "notes.json"
    private const val LEGACY_BACKUP = "notes.json.migrated"

    // Unreadable files that could not be moved out of the notes directory must never be
    // removed by save()'s cleanup of stale files.
    private val unreadableNames = mutableSetOf<String>()

    fun load(context: Context): List<Note> {
        unreadableNames.clear()
        val dir = notesDir(context)
        val files = markdownFiles(dir)

        if (files.isEmpty()) {
            val migrated = migrateLegacy(context, dir)
            if (migrated.isNotEmpty()) return migrated
        }

        return files.mapNotNull { file ->
            val id = file.name.removeSuffix(".md")
            val note = if (id.isBlank()) {
                null
            } else {
                try {
                    MarkdownCodec.decode(id, file.readText())
                } catch (_: Exception) {
                    null
                }
            }
            if (note == null) {
                if (!quarantine(context, file)) {
                    unreadableNames.add(file.name)
                }
                null
            } else {
                note
            }
        }.sortedWith(compareBy({ it.order }, { it.id }))
    }

    fun save(context: Context, notes: List<Note>) {
        val dir = notesDir(context)
        val ids = notes.mapTo(HashSet()) { it.id }

        notes.forEach { note ->
            if (!MarkdownCodec.isSafeId(note.id)) return@forEach
            writeNote(dir, note)
        }

        dir.listFiles()?.forEach { file ->
            if (!file.isFile) return@forEach
            if (file.name.endsWith(".tmp")) {
                file.delete()
            } else if (file.name.endsWith(".md") &&
                file.name.removeSuffix(".md") !in ids &&
                file.name !in unreadableNames
            ) {
                file.delete()
            }
        }
    }

    /** Incremental write for a single note; does not touch other note files. */
    fun saveNote(context: Context, note: Note) {
        if (!MarkdownCodec.isSafeId(note.id)) return
        writeNote(notesDir(context), note)
    }

    private fun notesDir(context: Context): File =
        File(context.filesDir, NOTES_DIR).apply { mkdirs() }

    /** Moves an unreadable note file aside so a later save() cannot delete it. */
    private fun quarantine(context: Context, file: File): Boolean {
        return try {
            val dir = File(context.filesDir, QUARANTINE_DIR).apply { mkdirs() }
            var target = File(dir, file.name)
            if (target.exists()) {
                val base = file.name.removeSuffix(".md")
                var stamp = System.currentTimeMillis()
                while (target.exists()) {
                    target = File(dir, "$base-$stamp.md")
                    stamp++
                }
            }
            if (file.renameTo(target)) {
                true
            } else {
                file.copyTo(target, overwrite = true)
                file.delete()
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun writeNote(dir: File, note: Note) {
        val target = File(dir, "${note.id}.md")
        val temp = File(dir, "${note.id}.md.tmp")
        val content = MarkdownCodec.encode(note)
        temp.writeText(content)
        if (!temp.renameTo(target)) {
            target.writeText(content)
            temp.delete()
        }
    }

    private fun markdownFiles(dir: File): List<File> =
        dir.listFiles { file -> file.isFile && file.name.endsWith(".md") }
            ?.sortedBy { it.name }
            .orEmpty()

    private fun migrateLegacy(context: Context, dir: File): List<Note> {
        val legacy = File(context.filesDir, LEGACY_FILE)
        if (!legacy.exists()) return emptyList()

        val notes = try {
            decodeLegacy(JSONArray(legacy.readText()))
        } catch (_: Exception) {
            emptyList()
        }
        if (notes.isEmpty()) return emptyList()

        notes.forEach { note ->
            if (MarkdownCodec.isSafeId(note.id)) writeNote(dir, note)
        }

        val backup = File(context.filesDir, LEGACY_BACKUP)
        try {
            legacy.copyTo(backup, overwrite = true)
            legacy.delete()
        } catch (_: Exception) {
            // Keep the legacy file if the backup cannot be written.
        }
        return notes.map { note ->
            MarkdownCodec.decode(note.id, MarkdownCodec.encode(note)) ?: note
        }
    }

    fun decodeLegacy(array: JSONArray): List<Note> = buildList {
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val body = item.optString("body")
            val id = item.optString("id")
            if (id.isBlank()) continue
            add(
                Note(
                    id = id,
                    title = item.optString("title"),
                    body = body,
                    createdAt = item.optLong("createdAt", item.optLong("updatedAt")),
                    updatedAt = item.optLong("updatedAt"),
                    spans = decodeLegacySpans(item.optJSONArray("spans"), body.length),
                    labelIds = item.optString("folderId")
                        .takeIf { it.isNotBlank() }
                        ?.let { listOf(it) }
                        .orEmpty(),
                    tint = item.optString("tint"),
                ),
            )
        }
    }

    private fun decodeLegacySpans(array: JSONArray?, length: Int): List<NoteSpan> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val type = item.optString("type")
                if (type !in NoteSpan.TYPES) continue
                val start = item.optInt("start").coerceIn(0, length)
                val end = item.optInt("end").coerceIn(0, length)
                if (start < end) add(NoteSpan(type, start, end))
            }
        }.distinct().sortedWith(compareBy({ it.start }, { it.end }, { it.type }))
    }
}

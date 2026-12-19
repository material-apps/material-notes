package com.materialapps.notes.data

import android.content.Context
import com.materialapps.notes.model.Note
import java.io.File

/**
 * Persistent Bin notes live under `filesDir/trash/<id>.md` and are encoded with
 * [MarkdownCodec], including the optional `deletedAt` frontmatter field. This directory is
 * separate from the active notes directory, so active load/save/cleanup and backups never
 * touch trashed notes.
 */
object TrashStore {

    private const val TRASH_DIR = "trash"

    private val ORDER = compareByDescending<Note> { it.deletedAt }.thenBy { it.id }

    /** Loads trashed notes sorted by deletion time, newest first. */
    fun load(context: Context): List<Note> {
        val dir = trashDir(context, create = false)
        val files = dir.listFiles { file -> file.isFile && file.name.endsWith(".md") }
            ?.sortedBy { it.name }
            .orEmpty()
        return files.mapNotNull { file ->
            val id = file.name.removeSuffix(".md")
            if (!MarkdownCodec.isSafeId(id)) return@mapNotNull null
            val decoded = try {
                MarkdownCodec.decode(id, file.readText())
            } catch (_: Exception) {
                null
            } ?: return@mapNotNull null
            // Older or hand-edited trash files without a timestamp fall back to the file's
            // last-modified time so retention still applies.
            val deletedAt = if (decoded.deletedAt > 0) {
                decoded.deletedAt
            } else {
                file.lastModified().takeIf { it > 0L } ?: System.currentTimeMillis()
            }
            decoded.copy(deletedAt = deletedAt)
        }.let { sorted(it) }
    }

    /** Writes one trashed note atomically using `<id>.md.tmp` then rename. */
    fun save(context: Context, note: Note) {
        if (!MarkdownCodec.isSafeId(note.id)) return
        val dir = trashDir(context, create = true)
        val target = File(dir, "${note.id}.md")
        val temp = File(dir, "${note.id}.md.tmp")
        val content = MarkdownCodec.encode(note)
        temp.writeText(content)
        if (!temp.renameTo(target)) {
            target.writeText(content)
            temp.delete()
        }
    }

    /** Removes one trashed note file; idempotent (true when the file is already gone). */
    fun remove(context: Context, id: String): Boolean {
        if (!MarkdownCodec.isSafeId(id)) return true
        return try {
            val target = File(trashDir(context, create = false), "$id.md")
            !target.exists() || target.delete()
        } catch (_: Exception) {
            false
        }
    }

    /** Removes every trashed note file. */
    fun clear(context: Context) {
        try {
            trashDir(context, create = false).deleteRecursively()
        } catch (_: Exception) {
            // Best effort cleanup.
        }
    }

    fun sorted(notes: List<Note>): List<Note> = notes.sortedWith(ORDER)

    private fun trashDir(context: Context, create: Boolean): File {
        val dir = File(context.filesDir, TRASH_DIR)
        if (create && !dir.exists()) dir.mkdirs()
        return dir
    }
}

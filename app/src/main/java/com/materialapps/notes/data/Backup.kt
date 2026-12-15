package com.materialapps.notes.data

import com.materialapps.notes.model.Folder
import com.materialapps.notes.model.Note
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

object Backup {

    private const val FORMAT = "material-notes"
    private const val VERSION = 3
    // ZIP backups v1-v3 share the notes/folders layout; v3 only adds attachments.
    private const val MIN_VERSION = 1

    // Import limits (hostile-ZIP hardening): maxEntries=10000, maxEntryBytes=64MB,
    // maxTotalExpandedBytes=512MB. All entries count, including ignored ones.
    private const val MAX_ENTRIES = 10000
    private const val MAX_ENTRY_BYTES = 64L * 1024 * 1024
    private const val MAX_TOTAL_EXPANDED_BYTES = 512L * 1024 * 1024

    fun encode(
        notes: List<Note>,
        folders: List<Folder>,
        readAttachment: (String) -> ByteArray? = { null },
    ): ByteArray {
        val bytes = ByteArrayOutputStream()
        ZipOutputStream(bytes).use { zip ->
            zip.putNextEntry(ZipEntry("manifest.json"))
            zip.write(
                JSONObject()
                    .put("format", FORMAT)
                    .put("version", VERSION)
                    .toString()
                    .toByteArray(),
            )
            zip.closeEntry()

            zip.putNextEntry(ZipEntry("folders.json"))
            zip.write(FolderStore.encode(folders).toString().toByteArray())
            zip.closeEntry()

            notes.forEach { note ->
                if (!MarkdownCodec.isSafeId(note.id)) return@forEach
                val id = note.id
                zip.putNextEntry(ZipEntry("notes/$id.md"))
                zip.write(MarkdownCodec.encode(note).toByteArray())
                zip.closeEntry()
            }

            val paths = notes
                .flatMap { it.images }
                .distinct()
                .filter { AttachmentStore.isSafePath(it) }
            paths.forEach { path ->
                val data = runCatching { readAttachment(path) }.getOrNull() ?: return@forEach
                zip.putNextEntry(ZipEntry(path))
                zip.write(data)
                zip.closeEntry()
            }
        }
        return bytes.toByteArray()
    }

    fun decode(bytes: ByteArray): BackupData? {
        if (bytes.isEmpty()) return null
        val first = bytes.firstOrNull { !it.toInt().toChar().isWhitespace() }
        return if (first?.toInt() == '{'.code) {
            decodeLegacyJson(String(bytes, Charsets.UTF_8))
        } else {
            decodeZip(bytes)
        }
    }

    private fun decodeZip(bytes: ByteArray): BackupData? {
        var manifestBytes: ByteArray? = null
        var folders: List<Folder> = emptyList()
        val notes = mutableListOf<Note>()
        val attachments = mutableMapOf<String, ByteArray>()
        try {
            ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
                val buffer = ByteArray(8 * 1024)
                var entryCount = 0
                var totalExpandedBytes = 0L
                var entry = zip.nextEntry
                while (entry != null) {
                    entryCount++
                    if (entryCount > MAX_ENTRIES) {
                        throw IllegalArgumentException(
                            "Backup contains too many entries (max $MAX_ENTRIES).",
                        )
                    }
                    if (!entry.isDirectory) {
                        val name = entry.name
                        val store = name == "manifest.json" ||
                            name == "folders.json" ||
                            (name.startsWith("attachments/") &&
                                AttachmentStore.isSafePath(name)) ||
                            name.endsWith(".md")
                        var entryBytes = 0L
                        val out = if (store) ByteArrayOutputStream() else null
                        while (true) {
                            val read = zip.read(buffer)
                            if (read == -1) break
                            entryBytes += read
                            totalExpandedBytes += read
                            if (entryBytes > MAX_ENTRY_BYTES) {
                                throw IllegalArgumentException(
                                    "Backup entry exceeds the ${MAX_ENTRY_BYTES / (1024 * 1024)}MB per-entry limit.",
                                )
                            }
                            if (totalExpandedBytes > MAX_TOTAL_EXPANDED_BYTES) {
                                throw IllegalArgumentException(
                                    "Backup expands beyond the ${MAX_TOTAL_EXPANDED_BYTES / (1024 * 1024)}MB total limit.",
                                )
                            }
                            out?.write(buffer, 0, read)
                        }
                        val data = out?.toByteArray()
                        if (data != null) {
                            when {
                                name == "manifest.json" -> manifestBytes = data

                                name == "folders.json" ->
                                    folders = FolderStore.decode(
                                        JSONArray(String(data, Charsets.UTF_8)),
                                    )

                                name.startsWith("attachments/") -> {
                                    attachments[name] = data
                                }

                                name.endsWith(".md") -> {
                                    val id = name.substringAfterLast('/').removeSuffix(".md")
                                    MarkdownCodec.decode(
                                        id,
                                        String(data, Charsets.UTF_8),
                                    )?.let { notes.add(it) }
                                }
                            }
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
        } catch (e: IllegalArgumentException) {
            // Our size-limit violations abort the decode; other bad input returns null below.
            if (e.message?.startsWith("Backup") == true) throw e
            return null
        } catch (_: Exception) {
            return null
        }
        val manifest = try {
            manifestBytes?.let { JSONObject(String(it, Charsets.UTF_8)) }
        } catch (_: Exception) {
            null
        } ?: return null
        if (manifest.optString("format") != FORMAT) return null
        val version = manifest.optInt("version", -1)
        if (version < MIN_VERSION || version > VERSION) return null
        val distinctNotes = notes.distinctBy { it.id }
        val referenced = distinctNotes.flatMap { it.images }.toSet()
        return BackupData(
            notes = distinctNotes,
            folders = folders,
            attachments = attachments.filterKeys { it in referenced },
        )
    }

    private fun decodeLegacyJson(text: String): BackupData? = try {
        val root = JSONObject(text)
        if (root.optString("format") != FORMAT) {
            null
        } else {
            BackupData(
                notes = root.optJSONArray("notes")
                    ?.let(NoteStore::decodeLegacy)
                    .orEmpty()
                    .map { note ->
                        MarkdownCodec.decode(note.id, MarkdownCodec.encode(note)) ?: note
                    }
                    .distinctBy { it.id },
                folders = root.optJSONArray("folders")
                    ?.let(FolderStore::decode)
                    .orEmpty(),
                attachments = emptyMap(),
            )
        }
    } catch (_: Exception) {
        null
    }

    data class BackupData(
        val notes: List<Note>,
        val folders: List<Folder>,
        val attachments: Map<String, ByteArray> = emptyMap(),
    )
}

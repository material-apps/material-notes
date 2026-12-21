package com.materialapps.notes.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import com.materialapps.notes.model.Folder
import com.materialapps.notes.model.Note
import java.io.File
import java.util.UUID

/**
 * Local image attachments live under `filesDir/attachments/<noteId>/<uuid>.webp`.
 * Relative paths are stored in note frontmatter and backup ZIP entries.
 */
object AttachmentStore {

    private const val ROOT = "attachments"
    private const val TRASH_ROOT = "trash-attachments"
    private const val LEGACY_CACHE_TRASH = "attachment-trash"
    private const val MAX_SIDE = 2048
    private const val MAX_PATH_LENGTH = 200
    private val SEGMENT = Regex("[A-Za-z0-9._-]+")

    fun isSafePath(path: String): Boolean {
        if (path.length >= MAX_PATH_LENGTH) return false
        if (!path.startsWith("$ROOT/")) return false
        if (path.startsWith("/")) return false
        if (path.contains("..")) return false
        if (path.contains('\\')) return false
        val rest = path.removePrefix("$ROOT/")
        val segments = rest.split('/')
        if (segments.size != 2) return false
        return segments.all { isSafeSegment(it) }
    }

    private fun isSafeSegment(value: String): Boolean =
        value.isNotEmpty() && value != "." && value != ".." && SEGMENT.matches(value)

    fun saveFromUri(context: Context, noteId: String, uri: Uri): String? {
        val temp = try {
            File.createTempFile("attachment", ".tmp", context.cacheDir)
        } catch (_: Exception) {
            return null
        }
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                temp.outputStream().use { output -> input.copyTo(output) }
            } ?: return null
            saveFromFile(context, noteId, temp)
        } catch (_: Exception) {
            null
        } finally {
            temp.delete()
        }
    }

    fun saveFromFile(context: Context, noteId: String, source: File): String? = try {
        if (!source.isFile) {
            null
        } else if (!isSafeSegment(noteId)) {
            null
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(source.absolutePath, bounds)
            val sampled = decodeSampled(source, bounds.outWidth, bounds.outHeight)
            if (sampled == null) {
                null
            } else {
                val rotated = applyOrientation(sampled, source)
                val scaled = scaleDown(rotated)
                val dir = File(attachmentsDir(context), noteId).apply { mkdirs() }
                val target = File(dir, "${UUID.randomUUID()}.webp")
                val written = target.outputStream().use { output ->
                    scaled.compress(webpFormat(), 90, output)
                }
                if (written) {
                    "$ROOT/$noteId/${target.name}"
                } else {
                    target.delete()
                    null
                }
            }
        }
    } catch (_: Exception) {
        null
    }

    fun file(context: Context, relativePath: String): File? {
        if (!isSafePath(relativePath)) return null
        return try {
            val root = attachmentsDir(context).canonicalFile
            val target = File(context.filesDir, relativePath).canonicalFile
            if (!target.startsWith(root) || target == root) {
                null
            } else if (target.exists()) {
                target
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun load(context: Context, relativePath: String, maxSize: Int = 512): Bitmap? {
        val target = file(context, relativePath) ?: return null
        return try {
            if (!target.isFile) return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(target.absolutePath, bounds)
            decodeSampled(target, bounds.outWidth, bounds.outHeight, maxSize)
        } catch (_: Exception) {
            null
        }
    }

    /** Width / height of a stored image from its header, without decoding pixels. */
    fun aspect(context: Context, relativePath: String): Float? {
        val target = file(context, relativePath) ?: return null
        return try {
            if (!target.isFile) return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(target.absolutePath, bounds)
            if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                bounds.outWidth.toFloat() / bounds.outHeight
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Trashed photo lookup: the same safe relative path layout as [file], resolved under
     * `filesDir/trash-attachments/<noteId>/<name>` by basename only.
     */
    private fun trashFile(context: Context, noteId: String, relativePath: String): File? {
        if (!isSafeSegment(noteId) || !isSafePath(relativePath)) return null
        val name = relativePath.substringAfterLast('/')
        if (!isSafeSegment(name)) return null
        return try {
            val root = trashAttachmentsDir(context).canonicalFile
            val target = File(File(trashAttachmentsDir(context), noteId), name).canonicalFile
            if (!target.startsWith(root) || target == root) {
                null
            } else if (target.exists()) {
                target
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun trashLoad(
        context: Context,
        noteId: String,
        relativePath: String,
        maxSize: Int = 512,
    ): Bitmap? {
        val target = trashFile(context, noteId, relativePath) ?: return null
        return try {
            if (!target.isFile) return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(target.absolutePath, bounds)
            decodeSampled(target, bounds.outWidth, bounds.outHeight, maxSize)
        } catch (_: Exception) {
            null
        }
    }

    /** Width / height of a trashed image from its header, without decoding pixels. */
    fun trashAspect(context: Context, noteId: String, relativePath: String): Float? {
        val target = trashFile(context, noteId, relativePath) ?: return null
        return try {
            if (!target.isFile) return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(target.absolutePath, bounds)
            if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                bounds.outWidth.toFloat() / bounds.outHeight
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    fun delete(context: Context, relativePath: String) {
        try {
            val target = file(context, relativePath) ?: return
            if (target.isFile) target.delete()
            target.parentFile?.takeIf { it.listFiles().isNullOrEmpty() }?.delete()
        } catch (_: Exception) {
            // Best effort cleanup.
        }
    }

    fun deleteNote(context: Context, noteId: String) {
        if (!isSafeSegment(noteId)) return
        try {
            File(attachmentsDir(context), noteId).deleteRecursively()
        } catch (_: Exception) {
            // Best effort cleanup.
        }
    }

    /**
     * Copies a note's photos into a new note folder, keeping the original file names.
     * Paths outside `attachments/<sourceNoteId>/`, duplicates, and missing files are skipped.
     */
    fun copyNote(
        context: Context,
        sourceNoteId: String,
        targetNoteId: String,
        paths: List<String>,
    ): List<String> {
        if (!isSafeSegment(sourceNoteId) || !isSafeSegment(targetNoteId)) return emptyList()
        val sourcePrefix = "$ROOT/$sourceNoteId/"
        val copied = mutableListOf<String>()
        val seen = mutableSetOf<String>()
        try {
            val targetDir = File(attachmentsDir(context), targetNoteId).apply { mkdirs() }
            paths.forEach { path ->
                if (!isSafePath(path) || !path.startsWith(sourcePrefix)) return@forEach
                val name = path.removePrefix(sourcePrefix)
                if (!isSafeSegment(name) || !seen.add(name)) return@forEach
                try {
                    val source = file(context, path)?.takeIf { it.isFile } ?: return@forEach
                    source.copyTo(File(targetDir, name), overwrite = true)
                    copied.add("$ROOT/$targetNoteId/$name")
                } catch (_: Exception) {
                    // Skip an individual file that cannot be copied.
                }
            }
        } catch (_: Exception) {
            // Return whatever was copied before the failure.
        }
        return copied
    }

    /**
     * Moves a note's attachments into the persistent Bin folder so the note can be restored
     * or permanently removed later. The trash folder lives outside the active attachments
     * root, so backups and active note operations never see it.
     */
    fun trashNote(context: Context, noteId: String) {
        if (!isSafeSegment(noteId)) return
        val source = File(attachmentsDir(context), noteId)
        if (!source.exists()) return
        try {
            val trashRoot = trashAttachmentsDir(context).apply { mkdirs() }
            val target = File(trashRoot, noteId)
            if (target.exists()) target.deleteRecursively()
            if (!source.renameTo(target)) {
                source.copyRecursively(target, overwrite = true)
                source.deleteRecursively()
            }
        } catch (_: Exception) {
            // Best effort; the originals stay in place if the move fails.
        }
    }

    /**
     * Moves a trashed note's attachments back under the active attachments root.
     * Returns true when the files were restored or no trashed files existed; false when
     * moving failed and the files remain in the trash for a retry.
     */
    fun restoreNote(context: Context, noteId: String): Boolean {
        if (!isSafeSegment(noteId)) return false
        val source = File(trashAttachmentsDir(context), noteId)
        if (!source.exists()) return true
        return try {
            val target = File(attachmentsDir(context), noteId)
            if (target.exists()) target.deleteRecursively()
            attachmentsDir(context).mkdirs()
            if (source.renameTo(target)) {
                true
            } else {
                source.copyRecursively(target, overwrite = true)
                source.deleteRecursively()
                !source.exists()
            }
        } catch (_: Exception) {
            false
        }
    }

    /** Permanently removes one trashed note's attachment folder; idempotent. */
    fun deleteTrashNote(context: Context, noteId: String) {
        if (!isSafeSegment(noteId)) return
        try {
            File(trashAttachmentsDir(context), noteId).deleteRecursively()
        } catch (_: Exception) {
            // Best effort cleanup.
        }
    }

    /** Clears all persistent Bin attachments and any legacy cache-trash leftovers. */
    fun clearTrash(context: Context) {
        try {
            trashAttachmentsDir(context).deleteRecursively()
        } catch (_: Exception) {
            // Best effort cleanup.
        }
        clearLegacyCacheTrash(context)
    }

    /** The previous release kept undo photos in cache; drop any leftovers safely. */
    fun clearLegacyCacheTrash(context: Context) {
        try {
            File(context.cacheDir, LEGACY_CACHE_TRASH).deleteRecursively()
        } catch (_: Exception) {
            // Best effort cleanup.
        }
    }

    /**
     * Stages incoming attachments into a sibling directory, leaving the live root untouched.
     * Returns the swap handle to install/commit/roll back together with the other stores.
     */
    internal fun stageReplaceAll(
        context: Context,
        attachments: Map<String, ByteArray>,
    ): StagedSwap? {
        val root = attachmentsDir(context)
        val staging = File(context.filesDir, "$ROOT-import-staging")
        val old = File(context.filesDir, "$ROOT-import-old")
        val swap = StagedSwap(root, staging, old)
        return try {
            if (!swap.recoverLeftovers()) return null
            if (!staging.mkdirs() && !staging.isDirectory) return null
            for ((path, bytes) in attachments) {
                if (!isSafePath(path)) continue
                val target = File(staging, path.removePrefix("$ROOT/"))
                val parent = target.parentFile
                if (parent != null && !parent.mkdirs() && !parent.isDirectory) {
                    runCatching { staging.deleteRecursively() }
                    return null
                }
                target.writeBytes(bytes)
            }
            swap
        } catch (_: Exception) {
            runCatching { staging.deleteRecursively() }
            null
        }
    }

    private fun attachmentsDir(context: Context): File =
        File(context.filesDir, ROOT)

    private fun trashAttachmentsDir(context: Context): File =
        File(context.filesDir, TRASH_ROOT)

    private fun inSampleSize(width: Int, height: Int, maxSize: Int): Int {
        if (width <= 0 || height <= 0) return 1
        var sample = 1
        while (maxOf(width / sample, height / sample) > maxSize) {
            sample *= 2
        }
        return sample
    }

    private fun decodeSampled(
        source: File,
        width: Int,
        height: Int,
        maxSize: Int = MAX_SIDE,
    ): Bitmap? {
        if (width <= 0 || height <= 0) return null
        val options = BitmapFactory.Options().apply {
            inSampleSize = inSampleSize(width, height, maxSize)
        }
        return BitmapFactory.decodeFile(source.absolutePath, options)
    }

    private fun applyOrientation(bitmap: Bitmap, source: File): Bitmap {
        val orientation = try {
            ExifInterface(source.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL,
            )
        } catch (_: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }

            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }

            else -> return bitmap
        }
        return try {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (_: Exception) {
            bitmap
        }
    }

    private fun scaleDown(bitmap: Bitmap): Bitmap {
        val longest = maxOf(bitmap.width, bitmap.height)
        if (longest <= MAX_SIDE) return bitmap
        val scale = MAX_SIDE.toFloat() / longest
        val width = (bitmap.width * scale).toInt().coerceAtLeast(1)
        val height = (bitmap.height * scale).toInt().coerceAtLeast(1)
        return try {
            Bitmap.createScaledBitmap(bitmap, width, height, true)
        } catch (_: Exception) {
            bitmap
        }
    }

    @Suppress("DEPRECATION")
    private fun webpFormat(): Bitmap.CompressFormat =
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            Bitmap.CompressFormat.WEBP
        }
}

/**
 * Stages notes in a sibling directory using the same `<id>.md` layout as NoteStore.
 */
internal fun stageNotesImport(context: Context, notes: List<Note>): StagedSwap? {
    val live = File(context.filesDir, "notes")
    val staging = File(context.filesDir, "notes-import-staging")
    val old = File(context.filesDir, "notes-import-old")
    val swap = StagedSwap(live, staging, old)
    return try {
        if (!swap.recoverLeftovers()) return null
        if (!staging.mkdirs() && !staging.isDirectory) return null
        notes.forEach { note ->
            if (!MarkdownCodec.isSafeId(note.id)) return@forEach
            File(staging, "${note.id}.md").writeText(MarkdownCodec.encode(note))
        }
        swap
    } catch (_: Exception) {
        runCatching { staging.deleteRecursively() }
        null
    }
}

/**
 * Stages folders in a sibling file matching FolderStore's `folders.json` location and format.
 */
internal fun stageFoldersImport(context: Context, folders: List<Folder>): StagedSwap? {
    val live = File(context.filesDir, "folders.json")
    val staging = File(context.filesDir, "folders-import-staging.json")
    val old = File(context.filesDir, "folders-import-old.json")
    val swap = StagedSwap(live, staging, old)
    return try {
        if (!swap.recoverLeftovers()) return null
        staging.parentFile?.mkdirs()
        staging.writeText(FolderStore.encode(folders).toString())
        swap
    } catch (_: Exception) {
        runCatching { staging.delete() }
        null
    }
}

/**
 * Two-phase swap of a live directory or file with a staged sibling. The live entry is
 * renamed aside to [old] before [staging] is moved into place, so [swap] can be undone
 * with [rollback] until [commit] drops the old copy. Leftover staging entries are removed
 * on the next staging attempt; an old copy is restored only when the live entry is missing.
 */
internal class StagedSwap(
    private val live: File,
    private val staging: File,
    private val old: File,
) {
    private var oldMoved = false
    private var newInstalled = false

    fun recoverLeftovers(): Boolean {
        if (staging.exists()) runCatching { deletePath(staging) }
        if (old.exists()) {
            if (live.exists()) {
                runCatching { deletePath(old) }
            } else {
                restorePath(old, live)
            }
        }
        return !old.exists() && !staging.exists()
    }

    fun swap(): Boolean {
        if (!staging.exists() || old.exists()) return false
        if (live.exists()) {
            if (!movePath(live, old)) return false
            oldMoved = true
        }
        if (!movePath(staging, live)) {
            if (oldMoved && restorePath(old, live)) oldMoved = false
            return false
        }
        newInstalled = true
        return true
    }

    fun commit() {
        runCatching { if (old.exists()) deletePath(old) }
        oldMoved = false
    }

    fun rollback() {
        if (newInstalled) {
            runCatching { deletePath(live) }
            newInstalled = false
        }
        if (oldMoved && restorePath(old, live)) {
            oldMoved = false
        }
    }

    fun cleanupStaging() {
        if (staging.exists()) runCatching { deletePath(staging) }
    }

    private fun movePath(source: File, target: File): Boolean {
        if (!source.exists() || target.exists()) return false
        return try {
            target.parentFile?.mkdirs()
            if (source.renameTo(target)) {
                true
            } else {
                copyPath(source, target)
                if (deletePath(source) || !source.exists()) {
                    true
                } else {
                    runCatching { deletePath(target) }
                    false
                }
            }
        } catch (_: Exception) {
            runCatching { if (target.exists()) deletePath(target) }
            false
        }
    }

    private fun restorePath(old: File, live: File): Boolean {
        if (!old.exists()) return true
        return try {
            if (live.exists()) deletePath(live)
            if (!live.exists() && old.renameTo(live)) {
                true
            } else {
                copyPath(old, live)
                deletePath(old)
                true
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun copyPath(source: File, target: File) {
        target.parentFile?.mkdirs()
        if (source.isDirectory) {
            source.copyRecursively(target, overwrite = true)
        } else {
            source.copyTo(target, overwrite = true)
        }
    }

    private fun deletePath(file: File): Boolean =
        if (file.isDirectory) file.deleteRecursively() else file.delete()
}

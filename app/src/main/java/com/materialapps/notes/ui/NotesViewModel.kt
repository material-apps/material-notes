package com.materialapps.notes.ui

import android.app.Application
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.materialapps.notes.data.AppLocale
import com.materialapps.notes.data.AttachmentStore
import com.materialapps.notes.data.Backup
import com.materialapps.notes.data.FolderStore
import com.materialapps.notes.data.NoteStore
import com.materialapps.notes.data.SettingsPrefs
import com.materialapps.notes.data.StagedSwap
import com.materialapps.notes.data.ThemeMode
import com.materialapps.notes.data.stageFoldersImport
import com.materialapps.notes.data.stageNotesImport
import com.materialapps.notes.model.Folder
import com.materialapps.notes.model.Note
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.UUID

sealed interface NoteFilter {
    data object All : NoteFilter
    data class InFolder(val id: String) : NoteFilter
}

/** Storage failures are surfaced as states so the UI layer owns localized text. */
enum class StorageError {
    LOAD,
    SAVE,
}

@Stable
class NotesViewModel(application: Application) : AndroidViewModel(application) {

    var notes by mutableStateOf<List<Note>>(emptyList())
        private set

    var folders by mutableStateOf<List<Folder>>(emptyList())
        private set

    var loaded by mutableStateOf(false)
        private set

    var filter by mutableStateOf<NoteFilter>(NoteFilter.All)
        private set

    var searchQuery by mutableStateOf("")
        private set

    var textSizeSp by mutableStateOf(SettingsPrefs.textSizeSp(application))
        private set

    var sortOrder by mutableStateOf(SettingsPrefs.sortOrder(application))
        private set

    var viewMode by mutableStateOf(SettingsPrefs.viewMode(application))
        private set

    var themeMode by mutableStateOf(SettingsPrefs.themeMode(application))
        private set

    var dynamicColor by mutableStateOf(SettingsPrefs.dynamicColor(application))
        private set

    var seedColor by mutableStateOf(SettingsPrefs.seedColor(application))
        private set

    var appLocale by mutableStateOf(AppLocale.selectedTag(application))
        private set

    var newNoteLabelIds by mutableStateOf<List<String>>(emptyList())
        private set

    var storageError by mutableStateOf<StorageError?>(null)
        private set

    private val mutex = Mutex()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            mutex.withLock {
                val loadedData = withContext(Dispatchers.IO) {
                    runCatching {
                        val storedNotes = NoteStore.load(getApplication())
                        // Deleted notes stay in a cache trash until the next launch so the
                        // delete undo can still restore their photos.
                        AttachmentStore.clearTrash(getApplication())
                        storedNotes to FolderStore.load(getApplication())
                    }
                }
                loadedData.onSuccess { (loadedNotes, loadedFolders) ->
                    notes = loadedNotes
                    folders = loadedFolders
                }.onFailure {
                    storageError = StorageError.LOAD
                }
                loaded = true
            }
        }
    }

    val visibleNotes: List<Note>
        get() {
            val filtered = when (val current = filter) {
                NoteFilter.All -> notes.filter { !it.archived }
                is NoteFilter.InFolder -> notes.filter {
                    it.labelIds.contains(current.id) && !it.archived
                }
            }
            val searched = if (searchQuery.isBlank()) {
                filtered
            } else {
                val query = searchQuery.trim()
                filtered.filter {
                    it.title.contains(query, ignoreCase = true) ||
                        it.body.contains(query, ignoreCase = true)
                }
            }
            return when (sortOrder) {
                SettingsPrefs.SORT_CREATED -> searched.sortedByDescending { it.createdAt }
                SettingsPrefs.SORT_MODIFIED -> searched.sortedByDescending { it.updatedAt }
                // Custom keeps the stored (insertion) order without re-sorting.
                else -> searched
            }
        }

    fun noteById(id: String): Note? = notes.firstOrNull { it.id == id }

    fun folderName(id: String): String? = folders.firstOrNull { it.id == id }?.name

    fun labelNames(ids: List<String>): List<String> = ids.mapNotNull { id ->
        folders.firstOrNull { it.id == id }?.name
    }

    fun noteCount(folderId: String): Int =
        notes.count { !it.archived && it.labelIds.contains(folderId) }

    fun updateFilter(value: NoteFilter) {
        filter = value
    }

    fun updateSearchQuery(value: String) {
        searchQuery = value
    }

    fun prepareNewNote() {
        newNoteLabelIds = (filter as? NoteFilter.InFolder)?.let { listOf(it.id) }.orEmpty()
    }

    /** Next custom-order value; new notes append after the current maximum. */
    fun nextNoteOrder(): Long = (notes.maxOfOrNull { it.order } ?: 0L) + 1L

    fun newNote(labelIds: List<String>): Note {
        val now = System.currentTimeMillis()
        return Note(
            id = UUID.randomUUID().toString(),
            title = "",
            body = "",
            createdAt = now,
            updatedAt = now,
            labelIds = labelIds,
            order = nextNoteOrder(),
        )
    }

    fun saveNote(note: Note) {
        viewModelScope.launch {
            mutex.withLock {
                // Keep the note's position so custom (insertion) order stays stable on edit.
                val existingIndex = notes.indexOfFirst { it.id == note.id }
                val next = if (existingIndex >= 0) {
                    notes.toMutableList().also { it[existingIndex] = note }
                } else {
                    notes + note
                }
                notes = next
                val saved = withContext(Dispatchers.IO) {
                    runCatching { NoteStore.saveNote(getApplication(), note) }.isSuccess
                }
                if (!saved) storageError = StorageError.SAVE
            }
        }
    }

    /**
     * Deletes a single note from the editor. Photos are moved to the cache trash so the
     * delete can be undone, and are only touched after the note removal is persisted.
     */
    fun deleteNote(id: String) {
        viewModelScope.launch {
            mutex.withLock {
                val next = notes.filterNot { it.id == id }
                notes = next
                val saved = withContext(Dispatchers.IO) {
                    val ok = runCatching { NoteStore.save(getApplication(), next) }.isSuccess
                    if (ok) AttachmentStore.trashNote(getApplication(), id)
                    ok
                }
                if (!saved) storageError = StorageError.SAVE
            }
        }
    }

    /** Undoes [deleteNote]: restores its photos first, then re-adds and persists the note. */
    fun restoreDeletedNote(note: Note) {
        viewModelScope.launch {
            mutex.withLock {
                withContext(Dispatchers.IO) {
                    AttachmentStore.restoreNote(getApplication(), note.id)
                }
                val existingIndex = notes.indexOfFirst { it.id == note.id }
                val next = if (existingIndex >= 0) {
                    notes.toMutableList().also { it[existingIndex] = note }
                } else {
                    notes + note
                }
                notes = next
                val saved = withContext(Dispatchers.IO) {
                    runCatching { NoteStore.saveNote(getApplication(), note) }.isSuccess
                }
                if (!saved) storageError = StorageError.SAVE
            }
        }
    }

    fun duplicateNote(source: Note, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val copyId = UUID.randomUUID().toString()
            mutex.withLock {
                val images = withContext(Dispatchers.IO) {
                    AttachmentStore.copyNote(
                        getApplication(),
                        source.id,
                        copyId,
                        source.images,
                    )
                }
                val now = System.currentTimeMillis()
                val copy = source.copy(
                    id = copyId,
                    createdAt = now,
                    updatedAt = now,
                    images = images,
                    // The copy appends after every existing note; the source keeps its order.
                    order = (notes.maxOfOrNull { it.order } ?: 0L) + 1L,
                )
                val next = notes.toMutableList()
                val sourceIndex = next.indexOfFirst { it.id == source.id }
                if (sourceIndex >= 0) {
                    next[sourceIndex] = source
                } else {
                    next.add(source)
                }
                next.add(copy)
                notes = next
                val saved = withContext(Dispatchers.IO) {
                    runCatching { NoteStore.save(getApplication(), next) }.isSuccess
                }
                if (!saved) storageError = StorageError.SAVE
                onCreated(copyId)
            }
        }
    }

    /**
     * Moves [draggedId] immediately before or after [targetId] within the same Pinned/Others
     * group and renumbers the list so the persisted custom order mirrors the visual order.
     */
    fun moveNote(draggedId: String, targetId: String, placeAfter: Boolean = false) {
        if (draggedId == targetId) return
        viewModelScope.launch {
            mutex.withLock {
                val dragged = notes.firstOrNull { it.id == draggedId } ?: return@withLock
                val target = notes.firstOrNull { it.id == targetId } ?: return@withLock
                if (dragged.pinned != target.pinned) return@withLock
                val reordered = notes.toMutableList()
                val from = reordered.indexOfFirst { it.id == draggedId }
                if (from < 0) return@withLock
                reordered.removeAt(from)
                val targetIndex = reordered.indexOfFirst { it.id == targetId }
                if (targetIndex < 0) return@withLock
                reordered.add(targetIndex + if (placeAfter) 1 else 0, dragged)
                if (reordered.map { it.id } == notes.map { it.id }) return@withLock
                val renumbered = reordered.mapIndexed { index, note ->
                    note.copy(order = index + 1L)
                }
                notes = renumbered
                val saved = withContext(Dispatchers.IO) {
                    runCatching { NoteStore.save(getApplication(), renumbered) }.isSuccess
                }
                if (!saved) storageError = StorageError.SAVE
            }
        }
    }

    /**
     * Rewrites the stored order so the notes in [displayedIds] keep their displayed sequence,
     * then switches to custom order. Called when a drag starts from Created/Modified sort so the
     * drop position remains meaningful after the sort changes. Notes outside the displayed list
     * keep their existing slots.
     */
    fun adoptDisplayedOrder(displayedIds: List<String>) {
        if (sortOrder == SettingsPrefs.SORT_CUSTOM) return
        viewModelScope.launch {
            mutex.withLock {
                if (sortOrder == SettingsPrefs.SORT_CUSTOM) return@withLock
                val byId = notes.associateBy { it.id }
                val displayed = displayedIds.toSet()
                val slots = notes.indices.filter { notes[it].id in displayed }
                if (slots.size != displayedIds.size) return@withLock
                if (displayedIds.any { it !in byId }) return@withLock
                val reordered = notes.toMutableList()
                slots.forEachIndexed { index, slot ->
                    reordered[slot] = byId.getValue(displayedIds[index])
                }
                val renumbered = reordered.mapIndexed { index, note ->
                    note.copy(order = index + 1L)
                }
                notes = renumbered
                sortOrder = SettingsPrefs.SORT_CUSTOM
                SettingsPrefs.setSortOrder(getApplication(), SettingsPrefs.SORT_CUSTOM)
                val saved = withContext(Dispatchers.IO) {
                    runCatching { NoteStore.save(getApplication(), renumbered) }.isSuccess
                }
                if (!saved) storageError = StorageError.SAVE
            }
        }
    }

    /**
     * Applies [transform] to every note in [ids] and persists the list once. The transform gets
     * the shared timestamp so archive and label changes stay consistent within the batch.
     */
    private fun updateNotes(ids: Set<String>, transform: (Note, Long) -> Note) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            mutex.withLock {
                val now = System.currentTimeMillis()
                val next = notes.map { note ->
                    if (note.id in ids) transform(note, now).copy(updatedAt = now) else note
                }
                notes = next
                val saved = withContext(Dispatchers.IO) {
                    runCatching { NoteStore.save(getApplication(), next) }.isSuccess
                }
                if (!saved) storageError = StorageError.SAVE
            }
        }
    }

    fun setPinned(ids: Set<String>, pinned: Boolean) =
        updateNotes(ids) { note, _ -> note.copy(pinned = pinned) }

    fun setArchived(ids: Set<String>, archived: Boolean) =
        updateNotes(ids) { note, now ->
            note.copy(archived = archived, archivedAt = if (archived) now else 0L)
        }

    fun setLabel(ids: Set<String>, labelId: String, enabled: Boolean) =
        updateNotes(ids) { note, now ->
            val labelIds = if (enabled) {
                if (labelId in note.labelIds) note.labelIds else note.labelIds + labelId
            } else {
                note.labelIds - labelId
            }
            note.copy(
                labelIds = labelIds,
                labelDates = if (enabled) {
                    note.labelDates + (labelId to (note.labelDates[labelId] ?: now))
                } else {
                    note.labelDates - labelId
                },
            )
        }

    fun deleteNotes(ids: Set<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            mutex.withLock {
                val next = notes.filterNot { it.id in ids }
                notes = next
                val saved = withContext(Dispatchers.IO) {
                    val ok = runCatching { NoteStore.save(getApplication(), next) }.isSuccess
                    if (ok) {
                        ids.forEach { id ->
                            AttachmentStore.deleteNote(getApplication(), id)
                        }
                    }
                    ok
                }
                if (!saved) storageError = StorageError.SAVE
            }
        }
    }

    fun clearStorageError() {
        storageError = null
    }

    fun createFolder(name: String): Folder? {
        val clean = name.trim()
        if (clean.isEmpty()) return null
        if (folders.any { it.name.equals(clean, ignoreCase = true) }) return null
        val folder = Folder(UUID.randomUUID().toString(), clean)
        val next = folders + folder
        folders = next
        viewModelScope.launch {
            mutex.withLock {
                val saved = withContext(Dispatchers.IO) {
                    runCatching { FolderStore.save(getApplication(), next) }.isSuccess
                }
                if (!saved) storageError = StorageError.SAVE
            }
        }
        return folder
    }

    fun renameFolder(folder: Folder, name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val next = folders.map {
            if (it.id == folder.id) it.copy(name = clean) else it
        }
        folders = next
        viewModelScope.launch {
            mutex.withLock {
                val saved = withContext(Dispatchers.IO) {
                    runCatching { FolderStore.save(getApplication(), next) }.isSuccess
                }
                if (!saved) storageError = StorageError.SAVE
            }
        }
    }

    fun reorderFolders(orderedIds: List<String>) {
        if (orderedIds.size != folders.size || orderedIds.toSet() != folders.map { it.id }.toSet()) return
        viewModelScope.launch {
            mutex.withLock {
                if (orderedIds.size != folders.size ||
                    orderedIds.toSet() != folders.map { it.id }.toSet()
                ) {
                    return@withLock
                }
                val byId = folders.associateBy { it.id }
                val next = orderedIds.mapNotNull { byId[it] }
                if (next.map { it.id } == folders.map { it.id }) return@withLock
                folders = next
                val saved = withContext(Dispatchers.IO) {
                    runCatching { FolderStore.save(getApplication(), next) }.isSuccess
                }
                if (!saved) storageError = StorageError.SAVE
            }
        }
    }

    fun deleteFolder(folder: Folder) {
        viewModelScope.launch {
            mutex.withLock {
                val nextNotes = notes.map {
                    it.copy(
                        labelIds = it.labelIds - folder.id,
                        labelDates = it.labelDates - folder.id,
                    )
                }
                val nextFolders = folders.filterNot { it.id == folder.id }
                notes = nextNotes
                folders = nextFolders
                if (filter == NoteFilter.InFolder(folder.id)) filter = NoteFilter.All
                val saved = withContext(Dispatchers.IO) {
                    runCatching {
                        NoteStore.save(getApplication(), nextNotes)
                        FolderStore.save(getApplication(), nextFolders)
                    }.isSuccess
                }
                if (!saved) storageError = StorageError.SAVE
            }
        }
    }

    fun setTextSize(sp: Int) {
        val value = sp.coerceIn(14, 20)
        SettingsPrefs.setTextSizeSp(getApplication(), value)
        textSizeSp = value
    }

    fun updateSortOrder(order: String) {
        val value = when (order) {
            SettingsPrefs.SORT_CREATED -> SettingsPrefs.SORT_CREATED
            SettingsPrefs.SORT_MODIFIED -> SettingsPrefs.SORT_MODIFIED
            else -> SettingsPrefs.SORT_CUSTOM
        }
        SettingsPrefs.setSortOrder(getApplication(), value)
        sortOrder = value
    }

    fun toggleViewMode() {
        val value = if (viewMode == SettingsPrefs.VIEW_STAGGERED) {
            SettingsPrefs.VIEW_SINGLE
        } else {
            SettingsPrefs.VIEW_STAGGERED
        }
        SettingsPrefs.setViewMode(getApplication(), value)
        viewMode = value
    }

    fun updateThemeMode(mode: ThemeMode) {
        SettingsPrefs.saveThemeMode(getApplication(), mode)
        themeMode = mode
    }

    fun updateDynamicColor(enabled: Boolean) {
        SettingsPrefs.setDynamicColor(getApplication(), enabled)
        dynamicColor = enabled
    }

    fun updateAppLocale(tag: String) {
        val value = AppLocale.normalizeStored(tag)
        AppLocale.select(getApplication(), value)
        appLocale = value
    }

    /** Selecting a manual palette always opts out of Material You wallpaper colors. */
    fun selectSeedColor(color: Int) {
        SettingsPrefs.setSeedColor(getApplication(), color)
        seedColor = color
        SettingsPrefs.setDynamicColor(getApplication(), false)
        dynamicColor = false
    }

    fun exportData(): ByteArray = Backup.encode(notes, folders) { path ->
        AttachmentStore.file(getApplication(), path)
            ?.takeIf { it.isFile }
            ?.readBytes()
    }

    fun replaceAll(data: Backup.BackupData, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            mutex.withLock {
                val saved = withContext(Dispatchers.IO) {
                    replaceAllStores(data)
                }
                if (saved) {
                    notes = data.notes
                    folders = data.folders
                    filter = NoteFilter.All
                    searchQuery = ""
                }
                onDone(saved)
            }
        }
    }

    /**
     * Stages attachments, notes, and folders first, then swaps all three live entries in
     * order. Any staging/swap failure rolls every swapped store back in reverse order so
     * either all three old stores stay intact or all three new stores are installed.
     */
    private fun replaceAllStores(data: Backup.BackupData): Boolean {
        val context = getApplication<Application>()
        val swaps = mutableListOf<StagedSwap>()
        var committed = false
        try {
            swaps.add(AttachmentStore.stageReplaceAll(context, data.attachments) ?: return false)
            swaps.add(stageNotesImport(context, data.notes) ?: return false)
            swaps.add(stageFoldersImport(context, data.folders) ?: return false)
            for (swap in swaps) {
                if (!swap.swap()) return false
            }
            swaps.forEach { it.commit() }
            committed = true
            AttachmentStore.clearTrash(context)
            return true
        } catch (_: Exception) {
            return false
        } finally {
            if (!committed) {
                swaps.asReversed().forEach { it.rollback() }
                swaps.forEach { it.cleanupStaging() }
            }
        }
    }
}

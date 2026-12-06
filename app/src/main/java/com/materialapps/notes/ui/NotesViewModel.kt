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
import com.materialapps.notes.data.ThemeMode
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

    fun noteCount(folderId: String): Int = notes.count { it.labelIds.contains(folderId) }

    fun updateFilter(value: NoteFilter) {
        filter = value
    }

    fun updateSearchQuery(value: String) {
        searchQuery = value
    }

    fun prepareNewNote() {
        newNoteLabelIds = (filter as? NoteFilter.InFolder)?.let { listOf(it.id) }.orEmpty()
    }

    fun newNote(labelIds: List<String>): Note {
        val now = System.currentTimeMillis()
        return Note(
            id = UUID.randomUUID().toString(),
            title = "",
            body = "",
            createdAt = now,
            updatedAt = now,
            labelIds = labelIds,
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
                    runCatching { NoteStore.save(getApplication(), next) }.isSuccess
                }
                if (!saved) storageError = StorageError.SAVE
            }
        }
    }

    fun deleteNote(id: String) {
        viewModelScope.launch {
            mutex.withLock {
                val next = notes.filterNot { it.id == id }
                notes = next
                val saved = withContext(Dispatchers.IO) {
                    runCatching { NoteStore.save(getApplication(), next) }.isSuccess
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

    fun clearStorageError() {
        storageError = null
    }

    fun createFolder(name: String): Folder? {
        val clean = name.trim()
        if (clean.isEmpty()) return null
        if (folders.any { it.name.equals(clean, ignoreCase = true) }) return null
        val folder = Folder(UUID.randomUUID().toString(), clean)
        val next = (folders + folder).sortedBy { it.name.lowercase() }
        folders = next
        viewModelScope.launch {
            mutex.withLock {
                withContext(Dispatchers.IO) {
                    FolderStore.save(getApplication(), next)
                }
            }
        }
        return folder
    }

    fun renameFolder(folder: Folder, name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val next = folders.map {
            if (it.id == folder.id) it.copy(name = clean) else it
        }.sortedBy { it.name.lowercase() }
        folders = next
        viewModelScope.launch {
            mutex.withLock {
                withContext(Dispatchers.IO) {
                    FolderStore.save(getApplication(), next)
                }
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

    fun replaceAll(data: Backup.BackupData) {
        viewModelScope.launch {
            mutex.withLock {
                val saved = withContext(Dispatchers.IO) {
                    runCatching {
                        NoteStore.save(getApplication(), data.notes)
                        FolderStore.save(getApplication(), data.folders)
                        check(AttachmentStore.replaceAll(getApplication(), data.attachments))
                        AttachmentStore.clearTrash(getApplication())
                    }.isSuccess
                }
                notes = data.notes
                folders = data.folders
                filter = NoteFilter.All
                searchQuery = ""
                if (!saved) storageError = StorageError.SAVE
            }
        }
    }
}

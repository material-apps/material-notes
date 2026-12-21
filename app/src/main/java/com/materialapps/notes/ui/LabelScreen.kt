@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.materialapps.notes.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.materialapps.notes.R
import com.materialapps.notes.data.SettingsPrefs
import com.materialapps.notes.model.Folder
import com.materialapps.notes.model.Note
import com.materialapps.notes.notesPageColor

@Composable
fun LabelScreen(
    label: Folder,
    viewModel: NotesViewModel,
    onBack: () -> Unit,
    onOpenNote: (Note) -> Unit,
    onShowAction: (message: String, actionLabel: String, action: () -> Unit) -> Unit,
) {
    val context = LocalContext.current
    var sort by rememberSaveable { mutableStateOf(SettingsPrefs.labelSort(context)) }
    var showSortSheet by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedIds by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }

    val labeled = viewModel.notes.filter {
        !it.archived && it.labelIds.contains(label.id)
    }
    val searched = if (query.isBlank()) {
        labeled
    } else {
        val needle = query.trim()
        labeled.filter {
            it.title.contains(needle, ignoreCase = true) ||
                it.body.contains(needle, ignoreCase = true)
        }
    }
    val notes = when (sort) {
        SettingsPrefs.LABEL_SORT_MODIFIED -> searched.sortedByDescending { it.updatedAt }
        SettingsPrefs.LABEL_SORT_CREATED -> searched.sortedByDescending { it.createdAt }
        // Notes labeled before the timestamp existed fall back to their last edit.
        else -> searched.sortedByDescending {
            it.labelDates[label.id]?.takeIf { time -> time > 0 } ?: it.updatedAt
        }
    }

    val selectedNotes = notes.filter { it.id in selectedIds }
    val selectionMode = selectedIds.isNotEmpty()

    fun toggleSelection(id: String) {
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
    }

    BackHandler(enabled = selectionMode) { selectedIds = emptyList() }

    Scaffold(
        containerColor = notesPageColor(),
        topBar = {
            if (selectionMode) {
                SelectionTopBar(
                    count = selectedNotes.size,
                    onClose = { selectedIds = emptyList() },
                ) {
                    val ids = selectedNotes.map { it.id }.toSet()
                    IconButton(
                        onClick = {
                            viewModel.setLabel(ids, label.id, false)
                            selectedIds = emptyList()
                        },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_label),
                            contentDescription = stringResource(R.string.remove_from_folder),
                        )
                    }
                    val actions = listOf(
                        SelectionAction(
                            iconRes = R.drawable.ic_archive,
                            label = stringResource(R.string.archive_note),
                            onClick = {
                                viewModel.setArchived(ids, true)
                                selectedIds = emptyList()
                            },
                        ),
                        SelectionAction(
                            iconRes = R.drawable.ic_delete,
                            label = stringResource(R.string.move_to_bin),
                            destructive = true,
                            onClick = { showDeleteConfirm = true },
                        ),
                    )
                    SelectionMoreMenu(actions)
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .height(64.dp)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                    HeaderSearchField(
                        query = query,
                        onQueryChange = { query = it },
                        placeholder = stringResource(R.string.search_label),
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp),
                    )
                    IconButton(onClick = viewModel::toggleViewMode) {
                        Icon(
                            painter = painterResource(
                                if (viewModel.viewMode == SettingsPrefs.VIEW_STAGGERED) {
                                    R.drawable.ic_view_list
                                } else {
                                    R.drawable.ic_view_grid
                                },
                            ),
                            contentDescription = stringResource(
                                if (viewModel.viewMode == SettingsPrefs.VIEW_STAGGERED) {
                                    R.string.view_show_single_column
                                } else {
                                    R.string.view_show_two_columns
                                },
                            ),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { showSortSheet = true }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_sort),
                            contentDescription = stringResource(R.string.sort_notes),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                if (notes.isNotEmpty()) {
                    Column(Modifier.fillMaxSize()) {
                        if (!selectionMode) {
                            Text(
                                text = pluralStringResource(
                                    R.plurals.note_count,
                                    notes.size,
                                    notes.size,
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(
                                    start = 20.dp,
                                    top = 4.dp,
                                    bottom = 4.dp,
                                ),
                            )
                        }
                        if (viewModel.viewMode == SettingsPrefs.VIEW_STAGGERED) {
                            LazyVerticalStaggeredGrid(
                                columns = StaggeredGridCells.Fixed(2),
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 24.dp),
                                verticalItemSpacing = 12.dp,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                staggeredItems(notes, key = { it.id }) { note ->
                                    LabelNoteCard(
                                        note = note,
                                        label = label,
                                        sort = sort,
                                        viewModel = viewModel,
                                        selected = note.id in selectedIds,
                                        onClick = {
                                            if (selectionMode) {
                                                toggleSelection(note.id)
                                            } else {
                                                onOpenNote(note)
                                            }
                                        },
                                        onLongClick = {
                                            if (note.id !in selectedIds) {
                                                selectedIds = selectedIds + note.id
                                            }
                                        },
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 24.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(notes, key = { it.id }) { note ->
                                    LabelNoteCard(
                                        note = note,
                                        label = label,
                                        sort = sort,
                                        viewModel = viewModel,
                                        selected = note.id in selectedIds,
                                        onClick = {
                                            if (selectionMode) {
                                                toggleSelection(note.id)
                                            } else {
                                                onOpenNote(note)
                                            }
                                        },
                                        onLongClick = {
                                            if (note.id !in selectedIds) {
                                                selectedIds = selectedIds + note.id
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                } else {
                    EmptyState(
                        title = stringResource(R.string.no_folder_notes_title),
                        hint = stringResource(R.string.no_folder_notes_hint),
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }
        }
    }

    if (showSortSheet) {
        ChoiceSheet(
            title = stringResource(R.string.sort_by),
            options = listOf(
                stringResource(R.string.sort_labeled) to SettingsPrefs.LABEL_SORT_LABELED,
                stringResource(R.string.sort_modified) to SettingsPrefs.LABEL_SORT_MODIFIED,
                stringResource(R.string.sort_created) to SettingsPrefs.LABEL_SORT_CREATED,
            ),
            selected = sort,
            onSelect = { value ->
                SettingsPrefs.setLabelSort(context, value)
                sort = value
                showSortSheet = false
            },
            onDismiss = { showSortSheet = false },
        )
    }

    if (showDeleteConfirm) {
        val ids = selectedNotes.map { it.id }.toSet()
        val movedMessage = if (ids.size == 1) {
            stringResource(R.string.moved_to_bin)
        } else {
            stringResource(
                R.string.moved_to_bin_count,
                pluralStringResource(R.plurals.note_count, ids.size, ids.size),
            )
        }
        val undoLabel = stringResource(R.string.undo_action)
        DeleteNotesDialog(
            count = selectedNotes.size,
            onConfirm = {
                if (ids.isNotEmpty()) {
                    viewModel.deleteNotes(ids)
                    onShowAction(movedMessage, undoLabel) {
                        ids.forEach { id -> viewModel.restoreFromTrash(id) }
                    }
                }
                selectedIds = emptyList()
                showDeleteConfirm = false
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}

@Composable
private fun LabelNoteCard(
    note: Note,
    label: Folder,
    sort: String,
    viewModel: NotesViewModel,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val context = LocalContext.current
    val dateLabel = when (sort) {
        SettingsPrefs.LABEL_SORT_MODIFIED ->
            stringResource(R.string.edited_label, inlineRelativeTime(context, note.updatedAt))

        SettingsPrefs.LABEL_SORT_CREATED ->
            stringResource(R.string.created_label, inlineRelativeTime(context, note.createdAt))

        else -> stringResource(
            R.string.labeled_label,
            inlineRelativeTime(
                context,
                note.labelDates[label.id]?.takeIf { it > 0 } ?: note.updatedAt,
            ),
        )
    }
    NoteCard(
        note = note,
        viewModel = viewModel,
        onClick = onClick,
        dateLabel = dateLabel,
        onLongClick = onLongClick,
        selected = selected,
    )
}

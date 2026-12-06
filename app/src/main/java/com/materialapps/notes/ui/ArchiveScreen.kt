@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.materialapps.notes.ui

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
import androidx.compose.ui.unit.dp
import com.materialapps.notes.R
import com.materialapps.notes.data.SettingsPrefs
import com.materialapps.notes.model.Note
import com.materialapps.notes.notesPageColor

@Composable
fun ArchiveScreen(
    viewModel: NotesViewModel,
    onBack: () -> Unit,
    onOpenNote: (Note) -> Unit,
) {
    val context = LocalContext.current
    var sort by rememberSaveable { mutableStateOf(SettingsPrefs.archiveSort(context)) }
    var showSortSheet by rememberSaveable { mutableStateOf(false) }

    val archived = viewModel.notes.filter { it.archived }
    val notes = when (sort) {
        SettingsPrefs.ARCHIVE_SORT_MODIFIED -> archived.sortedByDescending { it.updatedAt }
        SettingsPrefs.ARCHIVE_SORT_CREATED -> archived.sortedByDescending { it.createdAt }
        // Notes archived before the timestamp existed fall back to their last edit.
        else -> archived.sortedByDescending {
            it.archivedAt.takeIf { time -> time > 0 } ?: it.updatedAt
        }
    }

    Scaffold(
        containerColor = notesPageColor(),
        topBar = {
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
                Text(
                    text = stringResource(R.string.archive),
                    style = MaterialTheme.typography.titleLarge,
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { showSortSheet = true }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_sort),
                        contentDescription = stringResource(R.string.sort_notes),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (notes.isNotEmpty()) {
                Column(Modifier.fillMaxSize()) {
                    Text(
                        text = pluralStringResource(R.plurals.note_count, notes.size, notes.size),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 20.dp, top = 4.dp, bottom = 4.dp),
                    )
                    LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 24.dp),
                        verticalItemSpacing = 12.dp,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        staggeredItems(notes, key = { it.id }) { note ->
                            val dateLabel = when (sort) {
                                SettingsPrefs.ARCHIVE_SORT_MODIFIED ->
                                    stringResource(
                                        R.string.edited_label,
                                        relativeTime(context, note.updatedAt),
                                    )

                                SettingsPrefs.ARCHIVE_SORT_CREATED ->
                                    stringResource(
                                        R.string.created_label,
                                        relativeTime(context, note.createdAt),
                                    )

                                else -> stringResource(
                                    R.string.archived_label,
                                    relativeTime(
                                        context,
                                        note.archivedAt.takeIf { it > 0 } ?: note.updatedAt,
                                    ),
                                )
                            }
                            NoteCard(
                                note = note,
                                viewModel = viewModel,
                                onClick = { onOpenNote(note) },
                                dateLabel = dateLabel,
                            )
                        }
                    }
                }
            } else {
                EmptyState(
                    title = stringResource(R.string.no_archived_title),
                    hint = stringResource(R.string.no_archived_hint),
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }
    }

    if (showSortSheet) {
        ChoiceSheet(
            title = stringResource(R.string.sort_by),
            options = listOf(
                stringResource(R.string.sort_archived) to SettingsPrefs.ARCHIVE_SORT_ARCHIVED,
                stringResource(R.string.sort_modified) to SettingsPrefs.ARCHIVE_SORT_MODIFIED,
                stringResource(R.string.sort_created) to SettingsPrefs.ARCHIVE_SORT_CREATED,
            ),
            selected = sort,
            onSelect = { value ->
                SettingsPrefs.setArchiveSort(context, value)
                sort = value
                showSortSheet = false
            },
            onDismiss = { showSortSheet = false },
        )
    }
}

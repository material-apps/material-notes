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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExpandedFullScreenSearchBar
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.materialapps.notes.R
import com.materialapps.notes.data.SettingsPrefs
import com.materialapps.notes.model.Note
import kotlinx.coroutines.launch

@Composable
fun NotesScreen(
    viewModel: NotesViewModel,
    onMenu: () -> Unit,
    onNewNote: () -> Unit,
    onOpenNote: (Note) -> Unit,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val searchState = rememberSearchBarState()
    val searchField = rememberTextFieldState(initialText = viewModel.searchQuery)

    LaunchedEffect(searchField) {
        snapshotFlow { searchField.text.toString() }
            .collect { viewModel.updateSearchQuery(it) }
    }
    LaunchedEffect(searchState.targetValue) {
        if (searchState.targetValue == SearchBarValue.Collapsed) {
            if (viewModel.searchQuery.isNotEmpty()) viewModel.updateSearchQuery("")
            if (searchField.text.isNotEmpty()) {
                searchField.edit { replace(0, length, "") }
            }
        }
    }

    val notes = viewModel.visibleNotes
    val title = when (val current = viewModel.filter) {
        NoteFilter.All -> stringResource(R.string.notes_title)
        is NoteFilter.InFolder ->
            viewModel.folderName(current.id) ?: stringResource(R.string.all_notes)
    }
    val countLabel = if (viewModel.searchQuery.isNotBlank()) {
        pluralStringResource(R.plurals.search_result_count, notes.size, notes.size)
    } else {
        pluralStringResource(R.plurals.note_count, notes.size, notes.size)
    }
    val searchColors = SearchBarDefaults.colors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    )
    val searchInput: @Composable () -> Unit = {
        SearchBarDefaults.InputField(
            textFieldState = searchField,
            searchBarState = searchState,
            onSearch = {
                keyboard?.hide()
                scope.launch { searchState.animateToCollapsed() }
            },
            placeholder = { Text(stringResource(R.string.search_notes)) },
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    contentDescription = null,
                )
            },
            colors = searchColors.inputFieldColors,
            trailingIcon = when {
                searchField.text.isNotEmpty() -> {
                    {
                        IconButton(
                            onClick = {
                                searchField.edit { replace(0, length, "") }
                                viewModel.updateSearchQuery("")
                            },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_close),
                                contentDescription = stringResource(R.string.clear_search),
                            )
                        }
                    }
                }

                searchState.currentValue == SearchBarValue.Expanded -> {
                    {
                        IconButton(
                            onClick = {
                                keyboard?.hide()
                                scope.launch { searchState.animateToCollapsed() }
                            },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_close),
                                contentDescription = stringResource(R.string.close_search),
                            )
                        }
                    }
                }

                else -> null
            },
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onMenu) {
                            Icon(
                                painter = painterResource(R.drawable.ic_menu),
                                contentDescription = stringResource(R.string.open_menu),
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                    ),
                )
                SearchBar(
                    state = searchState,
                    inputField = searchInput,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 8.dp),
                    colors = searchColors,
                )
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                text = { Text(stringResource(R.string.new_note)) },
                icon = {
                    Icon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = null,
                    )
                },
                onClick = onNewNote,
                shape = MaterialTheme.shapes.extraLarge,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            )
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
                        text = countLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 20.dp, top = 4.dp, bottom = 4.dp),
                    )
                    NotesList(
                        notes = notes,
                        viewModel = viewModel,
                        onOpenNote = onOpenNote,
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            top = 4.dp,
                            end = 16.dp,
                            bottom = 104.dp,
                        ),
                    )
                }
            } else if (viewModel.loaded) {
                EmptyState(
                    title = when {
                        viewModel.searchQuery.isNotBlank() ->
                            stringResource(R.string.no_search_results_title)

                        viewModel.filter is NoteFilter.InFolder ->
                            stringResource(R.string.no_folder_notes_title)

                        else -> stringResource(R.string.no_notes_title)
                    },
                    hint = when {
                        viewModel.searchQuery.isNotBlank() ->
                            stringResource(R.string.no_search_results_hint)

                        viewModel.filter is NoteFilter.InFolder ->
                            stringResource(R.string.no_folder_notes_hint)

                        else -> stringResource(R.string.no_notes_hint)
                    },
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }
    }

    ExpandedFullScreenSearchBar(
        state = searchState,
        inputField = searchInput,
        colors = searchColors,
    ) {
        if (notes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                EmptyState(
                    title = stringResource(
                        if (viewModel.searchQuery.isBlank()) {
                            R.string.no_notes_title
                        } else {
                            R.string.no_search_results_title
                        },
                    ),
                    hint = stringResource(
                        if (viewModel.searchQuery.isBlank()) {
                            R.string.no_notes_hint
                        } else {
                            R.string.no_search_results_hint
                        },
                    ),
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    top = 8.dp,
                    end = 16.dp,
                    bottom = 24.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Text(
                        text = countLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                    )
                }
                items(notes, key = { it.id }) { note ->
                    NoteCard(
                        note = note,
                        viewModel = viewModel,
                        onClick = {
                            keyboard?.hide()
                            onOpenNote(note)
                            searchField.edit { replace(0, length, "") }
                            viewModel.updateSearchQuery("")
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun NotesList(
    notes: List<Note>,
    viewModel: NotesViewModel,
    onOpenNote: (Note) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(notes, key = { it.id }) { note ->
            NoteCard(
                note = note,
                viewModel = viewModel,
                onClick = { onOpenNote(note) },
            )
        }
    }
}

@Composable
private fun NoteCard(
    note: Note,
    viewModel: NotesViewModel,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val folderName = viewModel.folderName(note.folderId)
    val dateLabel = if (viewModel.sortOrder == SettingsPrefs.SORT_CREATED) {
        stringResource(R.string.created_label, relativeTime(context, note.createdAt))
    } else {
        stringResource(R.string.edited_label, relativeTime(context, note.updatedAt))
    }

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = note.title.ifBlank { stringResource(R.string.untitled) },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
            Text(
                text = previewFor(note.body).ifBlank {
                    stringResource(R.string.no_additional_text)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 8.dp),
            )
            if (viewModel.filter == NoteFilter.All && folderName != null) {
                Text(
                    text = stringResource(R.string.in_folder, folderName),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }
        }
    }
}

@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.materialapps.notes.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExpandedFullScreenSearchBar
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarState
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.materialapps.notes.R
import com.materialapps.notes.data.SettingsPrefs
import com.materialapps.notes.model.Note
import kotlinx.coroutines.launch

/**
 * Shared-element-like search transition: the pill morphs into the full-screen field and back.
 * Springs settle in roughly 220 ms without overshoot, matching Keep's short expressive motion.
 */
private val SearchExpandSpec: AnimationSpec<Float> =
    spring(dampingRatio = 0.85f, stiffness = 700f)
private val SearchCollapseSpec: AnimationSpec<Float> =
    spring(dampingRatio = 0.85f, stiffness = 700f)

@Composable
fun NotesScreen(
    viewModel: NotesViewModel,
    onMenu: () -> Unit,
    onNewNote: () -> Unit,
    onOpenNote: (Note) -> Unit,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val searchState = rememberSearchBarState(
        animationSpecForExpand = SearchExpandSpec,
        animationSpecForCollapse = SearchCollapseSpec,
    )
    val searchField = rememberTextFieldState(initialText = viewModel.searchQuery)
    var showSortSheet by rememberSaveable { mutableStateOf(false) }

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
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        topBar = {
            NotesTopBar(
                searchState = searchState,
                query = viewModel.searchQuery,
                viewMode = viewModel.viewMode,
                onMenu = onMenu,
                onSearch = { scope.launch { searchState.animateToExpanded() } },
                onToggleView = viewModel::toggleViewMode,
                onSort = { showSortSheet = true },
            )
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
                        viewMode = viewModel.viewMode,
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

    if (showSortSheet) {
        SortSheet(
            selected = viewModel.sortOrder,
            onSelect = {
                viewModel.updateSortOrder(it)
                showSortSheet = false
            },
            onDismiss = { showSortSheet = false },
        )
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
private fun NotesTopBar(
    searchState: SearchBarState,
    query: String,
    viewMode: String,
    onMenu: () -> Unit,
    onSearch: () -> Unit,
    onToggleView: () -> Unit,
    onSort: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PressIconButton(
            onClick = onMenu,
            icon = R.drawable.ic_menu,
            contentDescription = stringResource(R.string.open_menu),
        )
        Spacer(Modifier.width(8.dp))
        SearchPill(
            state = searchState,
            query = query,
            viewMode = viewMode,
            onSearch = onSearch,
            onToggleView = onToggleView,
            onSort = onSort,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * Keep-style docked search pill. It is a collapsed [SearchBar] so the platform can grow the
 * full-screen search field directly out of the pill's bounds, giving a shared-element transition.
 * The view and sort controls stay inside the pill without triggering the search.
 */
@Composable
private fun SearchPill(
    state: SearchBarState,
    query: String,
    viewMode: String,
    onSearch: () -> Unit,
    onToggleView: () -> Unit,
    onSort: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh,
        ),
        label = "searchPillPress",
    )
    val staggered = viewMode == SettingsPrefs.VIEW_STAGGERED
    val searchLabel = stringResource(R.string.search_notes)

    SearchBar(
        state = state,
        inputField = {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = interaction,
                        onClickLabel = searchLabel,
                        role = Role.Button,
                        onClick = onSearch,
                    )
                    .padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_search),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp),
                )
                Text(
                    text = query.ifBlank { searchLabel },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                )
                PressFreeIconButton(
                    onClick = onToggleView,
                    icon = if (staggered) R.drawable.ic_view_list else R.drawable.ic_view_grid,
                    contentDescription = stringResource(
                        if (staggered) {
                            R.string.view_show_single_column
                        } else {
                            R.string.view_show_two_columns
                        },
                    ),
                )
                PressIconButton(
                    onClick = onSort,
                    icon = R.drawable.ic_sort,
                    contentDescription = stringResource(R.string.sort_notes),
                )
            }
        },
        modifier = modifier
            .height(56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        shape = RoundedCornerShape(50),
        colors = SearchBarDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        shadowElevation = 0.dp,
    )
}

/**
 * A 48dp icon target with no ripple and no press animation, matching Keep's view toggle.
 * The interaction source is still supplied so presses are consumed without visual feedback.
 */
@Composable
private fun PressFreeIconButton(
    onClick: () -> Unit,
    @DrawableRes icon: Int,
    contentDescription: String,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(48.dp)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun PressIconButton(
    onClick: () -> Unit,
    @DrawableRes icon: Int,
    contentDescription: String,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh,
        ),
        label = "iconPress",
    )
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        interactionSource = interaction,
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = contentDescription,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun SortSheet(
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 12.dp),
        ) {
            Text(
                text = stringResource(R.string.sort_by),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 28.dp, top = 8.dp, end = 28.dp, bottom = 8.dp),
            )
            SortSheetRow(
                label = stringResource(R.string.sort_custom_default),
                selected = selected == SettingsPrefs.SORT_CUSTOM,
                onClick = { onSelect(SettingsPrefs.SORT_CUSTOM) },
            )
            SortSheetRow(
                label = stringResource(R.string.sort_created),
                selected = selected == SettingsPrefs.SORT_CREATED,
                onClick = { onSelect(SettingsPrefs.SORT_CREATED) },
            )
            SortSheetRow(
                label = stringResource(R.string.sort_modified),
                selected = selected == SettingsPrefs.SORT_MODIFIED,
                onClick = { onSelect(SettingsPrefs.SORT_MODIFIED) },
            )
        }
    }
}

@Composable
private fun SortSheetRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(50))
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    Color.Transparent
                },
            )
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.RadioButton,
            )
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (selected) {
                MaterialTheme.colorScheme.onSecondaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            maxLines = 2,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
private fun NotesList(
    notes: List<Note>,
    viewModel: NotesViewModel,
    viewMode: String,
    onOpenNote: (Note) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
) {
    if (viewMode == SettingsPrefs.VIEW_STAGGERED) {
        LazyVerticalStaggeredGrid(
            columns = StaggeredGridCells.Fixed(2),
            modifier = modifier.fillMaxSize(),
            contentPadding = contentPadding,
            verticalItemSpacing = 12.dp,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            staggeredItems(notes, key = { it.id }) { note ->
                NoteCard(
                    note = note,
                    viewModel = viewModel,
                    onClick = { onOpenNote(note) },
                )
            }
        }
    } else {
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

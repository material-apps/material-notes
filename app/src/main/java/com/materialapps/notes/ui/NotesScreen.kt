@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.materialapps.notes.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.materialapps.notes.R
import com.materialapps.notes.data.SettingsPrefs
import com.materialapps.notes.full
import com.materialapps.notes.model.Note
import com.materialapps.notes.sheetTop
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Content starts fading in once the capsule is this far through the morph. */
private const val SEARCH_CONTENT_FADE_START = 0.6f

@Composable
fun NotesScreen(
    viewModel: NotesViewModel,
    onMenu: () -> Unit,
    onNewNote: () -> Unit,
    onOpenNote: (Note) -> Unit,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    var showSortSheet by rememberSaveable { mutableStateOf(false) }
    var searchOpen by rememberSaveable { mutableStateOf(false) }
    // Kept composed while the capsule collapses so the exit morph has content to fade.
    var searchPresent by remember { mutableStateOf(false) }
    // Docked pill bounds in root coordinates, measured once per layout and used as morph origin.
    var pillBounds by remember { mutableStateOf<Rect?>(null) }

    // Cache the list so opening the search overlay reuses the same instance. Without this
    // the sorted list would be rebuilt while the overlay animates, recomposing the grid.
    val notes by remember(viewModel) {
        derivedStateOf { viewModel.visibleNotes }
    }
    val countLabel = pluralStringResource(R.plurals.note_count, notes.size, notes.size)

    // Single spatial driver for the morph. The value is only read in the draw phase below, so the
    // expansion never recomposes or re-measures the notes grid. A separate effects driver fades
    // the content in once the capsule is mostly open.
    val morph = remember { Animatable(0f) }
    val fade = remember { Animatable(0f) }
    val motionScheme = MaterialTheme.motionScheme
    val spatialSpec = motionScheme.defaultSpatialSpec<Float>()
    val effectsSpec = motionScheme.fastEffectsSpec<Float>()
    LaunchedEffect(searchOpen) {
        if (searchOpen) {
            searchPresent = true
            coroutineScope {
                launch {
                    // Hold the content invisible until the capsule is mostly open, then fade with
                    // the fast effects spring. Cancelled with this effect if search closes early.
                    snapshotFlow { morph.value }
                        .first { it >= SEARCH_CONTENT_FADE_START }
                    fade.animateTo(
                        targetValue = 1f,
                        animationSpec = effectsSpec,
                    )
                }
                morph.animateTo(
                    targetValue = 1f,
                    animationSpec = spatialSpec,
                )
            }
        } else if (searchPresent) {
            coroutineScope {
                launch {
                    fade.animateTo(
                        targetValue = 0f,
                        animationSpec = effectsSpec,
                    )
                }
                // Reversing mid-flight retargets the spatial spring from its current value.
                morph.animateTo(
                    targetValue = 0f,
                    animationSpec = spatialSpec,
                )
            }
            searchPresent = false
        }
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            topBar = {
                NotesTopBar(
                    viewMode = viewModel.viewMode,
                    onMenu = onMenu,
                    onSearch = { searchOpen = true },
                    onToggleView = viewModel::toggleViewMode,
                    onSort = { showSortSheet = true },
                    onPillBounds = { bounds ->
                        if (bounds != pillBounds) pillBounds = bounds
                    },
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
                        title = stringResource(
                            if (viewModel.filter is NoteFilter.InFolder) {
                                R.string.no_folder_notes_title
                            } else {
                                R.string.no_notes_title
                            },
                        ),
                        hint = stringResource(
                            if (viewModel.filter is NoteFilter.InFolder) {
                                R.string.no_folder_notes_hint
                            } else {
                                R.string.no_notes_hint
                            },
                        ),
                        modifier = Modifier.align(Alignment.Center),
                    )
                }
            }
        }

        // Capsule expand: the search surface grows out of the docked pill and fades its content
        // in once mostly open. Only draw/layer state is read per frame, so the notes grid is
        // neither recomposed nor re-measured while the spatial spring runs.
        if (searchOpen || searchPresent) {
            CapsuleSearchMorph(
                progress = { morph.value },
                fade = { fade.value },
                origin = pillBounds,
            ) {
                SearchOverlay(
                    notes = notes,
                    viewModel = viewModel,
                    onDismiss = {
                        keyboard?.hide()
                        searchOpen = false
                    },
                    onOpenNote = onOpenNote,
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
}

/**
 * Expands the search surface out of the docked pill. The clip rect and corner radius are computed
 * in the draw phase from the measured pill bounds: the surface goes from a 50% stadium through a
 * 20dp expressive rect to the full screen, and the content fades in once mostly open.
 *
 * Both drivers are theme motion tokens: the bounds and radius use the default spatial spring, the
 * content alpha uses the fast effects spring. Only draw/layer state is read per frame, so the morph
 * never re-measures or recomposes the notes grid underneath. [origin] is null only before the pill
 * has been laid out; then it opens flat.
 */
@Composable
private fun CapsuleSearchMorph(
    progress: () -> Float,
    fade: () -> Float,
    origin: Rect?,
    content: @Composable () -> Unit,
) {
    val surface = MaterialTheme.colorScheme.surfaceContainerLow
    val pillSurface = MaterialTheme.colorScheme.surfaceContainerLowest
    val shapes = MaterialTheme.shapes
    val density = LocalDensity.current
    // Calm Expressive rect halfway through the expansion: the 20dp large-increased token.
    // Fixed dp corners ignore the reference size, so any Size resolves the px radius.
    val calmRadius = shapes.largeIncreased.topStart.toPx(Size.Zero, density)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawWithContent {
                // The spatial spec is a spring, so it may overshoot; clamping keeps the clip on
                // screen and the radius from inverting past the open state.
                val fraction = progress().coerceIn(0f, 1f)
                val from = origin
                // The docked pill is a Full (stadium) shape, so its radius is half its height
                // (28dp at the 56dp pill) rather than a separate hardcoded dimension.
                val stadiumRadius = (from?.height ?: 0f) / 2f
                val left = if (from == null) 0f else from.left * (1f - fraction)
                val top = if (from == null) 0f else from.top * (1f - fraction)
                val right = if (from == null) {
                    size.width
                } else {
                    from.right + (size.width - from.right) * fraction
                }
                val bottom = if (from == null) {
                    size.height
                } else {
                    from.bottom + (size.height - from.bottom) * fraction
                }
                val radius = when {
                    from == null -> 0f
                    fraction < 0.5f ->
                        stadiumRadius + (calmRadius - stadiumRadius) * (fraction * 2f)
                    else -> calmRadius * (1f - (fraction - 0.5f) * 2f)
                }
                val clip = Path().apply {
                    addRoundRect(
                        RoundRect(
                            rect = Rect(left, top, right, bottom),
                            cornerRadius = CornerRadius(radius),
                        ),
                    )
                }
                clipPath(clip) {
                    // Start at the pill tone so the capsule does not flash a new colour.
                    drawRect(lerp(pillSurface, surface, fraction))
                    this@drawWithContent.drawContent()
                }
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = fade().coerceIn(0f, 1f)
                },
        ) {
            content()
        }
    }
}

/**
 * Full-screen search content. The query lives here so typing only recomposes this overlay; the
 * notes grid underneath keeps its cached list and is not recomposed until search closes.
 */
@Composable
private fun SearchOverlay(
    notes: List<Note>,
    viewModel: NotesViewModel,
    onDismiss: () -> Unit,
    onOpenNote: (Note) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusRequester = remember { FocusRequester() }
    val results = remember(notes, query) {
        if (query.isBlank()) {
            notes
        } else {
            val needle = query.trim()
            notes.filter {
                it.title.contains(needle, ignoreCase = true) ||
                    it.body.contains(needle, ignoreCase = true)
            }
        }
    }
    val countLabel = if (query.isBlank()) {
        pluralStringResource(R.plurals.note_count, results.size, results.size)
    } else {
        pluralStringResource(R.plurals.search_result_count, results.size, results.size)
    }

    BackHandler(onBack = onDismiss)
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboard?.show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(start = 4.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onDismiss) {
                Icon(
                    painter = painterResource(R.drawable.ic_arrow_back),
                    contentDescription = stringResource(R.string.close_search),
                )
            }
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
                    .padding(horizontal = 12.dp),
                decorationBox = { innerTextField ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                text = stringResource(R.string.search_notes),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        innerTextField()
                    }
                },
            )
            if (query.isNotEmpty()) {
                IconButton(onClick = { query = "" }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close),
                        contentDescription = stringResource(R.string.clear_search),
                    )
                }
            }
        }
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant,
            thickness = Dp.Hairline,
        )

        if (results.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                EmptyState(
                    title = stringResource(
                        if (query.isBlank()) {
                            R.string.no_notes_title
                        } else {
                            R.string.no_search_results_title
                        },
                    ),
                    hint = stringResource(
                        if (query.isBlank()) {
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
                items(results, key = { it.id }) { note ->
                    NoteCard(
                        note = note,
                        viewModel = viewModel,
                        onClick = {
                            keyboard?.hide()
                            onDismiss()
                            onOpenNote(note)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun NotesTopBar(
    viewMode: String,
    onMenu: () -> Unit,
    onSearch: () -> Unit,
    onToggleView: () -> Unit,
    onSort: () -> Unit,
    onPillBounds: (Rect) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onMenu) {
            Icon(
                painter = painterResource(R.drawable.ic_menu),
                contentDescription = stringResource(R.string.open_menu),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(8.dp))
        SearchPill(
            viewMode = viewMode,
            onSearch = onSearch,
            onToggleView = onToggleView,
            onSort = onSort,
            onBounds = onPillBounds,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * Keep-style docked search pill. Tapping the surface starts the capsule-expand morph from this
 * pill's measured bounds; the button itself keeps only the bounded ripple.
 */
@Composable
private fun SearchPill(
    viewMode: String,
    onSearch: () -> Unit,
    onToggleView: () -> Unit,
    onSort: () -> Unit,
    onBounds: (Rect) -> Unit,
    modifier: Modifier = Modifier,
) {
    val staggered = viewMode == SettingsPrefs.VIEW_STAGGERED
    val searchLabel = stringResource(R.string.search_notes)

    Row(
        modifier = modifier
            .height(56.dp)
            .onGloballyPositioned { onBounds(it.boundsInRoot()) }
            .clip(MaterialTheme.shapes.full)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = MaterialTheme.shapes.full,
            )
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .clickable(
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
            text = searchLabel,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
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
        IconButton(onClick = onSort) {
            Icon(
                painter = painterResource(R.drawable.ic_sort),
                contentDescription = stringResource(R.string.sort_notes),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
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
private fun SortSheet(
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        // M3 extra-large top corners (28dp); the bottom stays flush with the window.
        // No drag handle, so the title gets its own 12dp top padding instead of sitting
        // tight under the edge.
        shape = MaterialTheme.shapes.sheetTop,
        dragHandle = null,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 12.dp),
        ) {
            Text(
                text = stringResource(R.string.sort_by),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 20.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 12.dp),
            )
            HorizontalDivider(
                thickness = Dp.Hairline,
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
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
}

@Composable
private fun SortSheetRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    // Leading column: 16dp inner padding, 24dp check, 16dp gap. Unselected rows use the
    // same 56dp leading offset so both text columns start at the same X.
    val leadingPadding = if (selected) 16.dp else 56.dp
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(48.dp)
            .clip(MaterialTheme.shapes.full)
            .background(
                if (selected) {
                    // Fixed roles stay the same in light and dark; the selected pill reads as
                    // a consistent highlight against the sheet in both themes.
                    MaterialTheme.colorScheme.primaryFixed
                } else {
                    Color.Transparent
                },
            )
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.RadioButton,
            )
            .padding(start = leadingPadding, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (selected) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryFixed,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(16.dp))
        }
        Text(
            text = label,
            style = if (selected) {
                MaterialTheme.typography.bodyLargeEmphasized
            } else {
                MaterialTheme.typography.bodyLarge
            },
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimaryFixed
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = MaterialTheme.shapes.extraLarge,
            ),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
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

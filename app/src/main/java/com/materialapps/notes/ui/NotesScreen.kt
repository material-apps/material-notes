@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class,
)

package com.materialapps.notes.ui

import android.content.Context
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.materialapps.notes.R
import com.materialapps.notes.data.AttachmentStore
import com.materialapps.notes.data.SettingsPrefs
import com.materialapps.notes.full
import com.materialapps.notes.model.Note
import com.materialapps.notes.notesCardColor
import com.materialapps.notes.notesPageColor
import com.materialapps.notes.notePalette
import com.materialapps.notes.noteSeedColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** Content starts fading in once the capsule is this far through the morph. */
private const val SEARCH_CONTENT_FADE_START = 0.6f

/** Initial item bounds for the floating drag card. */
private data class DragVisual(val offset: IntOffset, val size: IntSize)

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
    var selectedIds by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var showBatchLabels by rememberSaveable { mutableStateOf(false) }
    var showDeleteConfirm by rememberSaveable { mutableStateOf(false) }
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
    val selectedNotes = notes.filter { it.id in selectedIds }
    val selectionMode = selectedIds.isNotEmpty()

    fun toggleSelection(id: String) {
        selectedIds = if (id in selectedIds) selectedIds - id else selectedIds + id
    }

    BackHandler(enabled = selectionMode) { selectedIds = emptyList() }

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
            containerColor = notesPageColor(),
            topBar = {
                if (selectionMode) {
                    SelectionTopBar(
                        count = selectedNotes.size,
                        onClose = { selectedIds = emptyList() },
                    ) {
                        val ids = selectedNotes.map { it.id }.toSet()
                        val allPinned = selectedNotes.isNotEmpty() &&
                            selectedNotes.all { it.pinned }
                        IconButton(
                            onClick = { viewModel.setPinned(ids, !allPinned) },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_push_pin),
                                contentDescription = stringResource(R.string.pin_note),
                                tint = if (allPinned) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                        IconButton(onClick = { showBatchLabels = true }) {
                            Icon(
                                painter = painterResource(R.drawable.ic_label),
                                contentDescription = stringResource(R.string.move_to_folder),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        val actions = mutableListOf<SelectionAction>()
                        if (selectedNotes.size == 1) {
                            actions += SelectionAction(
                                iconRes = R.drawable.ic_content_copy,
                                label = stringResource(R.string.make_copy),
                                onClick = {
                                    viewModel.duplicateNote(selectedNotes.first()) {
                                        selectedIds = emptyList()
                                    }
                                },
                            )
                        }
                        actions += SelectionAction(
                            iconRes = R.drawable.ic_archive,
                            label = stringResource(R.string.archive_note),
                            onClick = {
                                viewModel.setArchived(ids, true)
                                selectedIds = emptyList()
                            },
                        )
                        actions += SelectionAction(
                            iconRes = R.drawable.ic_delete,
                            label = stringResource(R.string.delete_note),
                            destructive = true,
                            onClick = { showDeleteConfirm = true },
                        )
                        SelectionMoreMenu(actions)
                    }
                } else {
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
                }
            },
            floatingActionButton = {
                if (!selectionMode) {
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
                        if (!selectionMode) {
                            Text(
                                text = countLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(
                                    start = 20.dp,
                                    top = 4.dp,
                                    bottom = 4.dp,
                                ),
                            )
                        }
                        NotesList(
                            notes = notes,
                            viewModel = viewModel,
                            viewMode = viewModel.viewMode,
                            selectedIds = selectedIds.toSet(),
                            // Dragging is always available; a drag started from a sorted view
                            // adopts that displayed order as the custom order.
                            canReorder = true,
                            onNoteClick = { note ->
                                if (selectionMode) toggleSelection(note.id) else onOpenNote(note)
                            },
                            onNoteLongClick = { note ->
                                if (note.id !in selectedIds) selectedIds = selectedIds + note.id
                            },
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
                    val emptyTitle = when (viewModel.filter) {
                        is NoteFilter.InFolder -> R.string.no_folder_notes_title
                        else -> R.string.no_notes_title
                    }
                    val emptyHint = when (viewModel.filter) {
                        is NoteFilter.InFolder -> R.string.no_folder_notes_hint
                        else -> R.string.no_notes_hint
                    }
                    EmptyState(
                        title = stringResource(emptyTitle),
                        hint = stringResource(emptyHint),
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
        ChoiceSheet(
            title = stringResource(R.string.sort_by),
            options = listOf(
                stringResource(R.string.sort_custom_default) to SettingsPrefs.SORT_CUSTOM,
                stringResource(R.string.sort_created) to SettingsPrefs.SORT_CREATED,
                stringResource(R.string.sort_modified) to SettingsPrefs.SORT_MODIFIED,
            ),
            selected = viewModel.sortOrder,
            onSelect = {
                viewModel.updateSortOrder(it)
                showSortSheet = false
            },
            onDismiss = { showSortSheet = false },
        )
    }

    if (showBatchLabels) {
        val ids = selectedNotes.map { it.id }.toSet()
        var batchLabels by remember(ids) {
            mutableStateOf(
                selectedNotes.map { it.labelIds.toSet() }
                    .reduceOrNull { acc, labels -> acc intersect labels }
                    ?.toList()
                    .orEmpty(),
            )
        }
        LabelPickerDialog(
            selected = batchLabels,
            labels = viewModel.folders,
            onToggle = { labelId ->
                val enabled = labelId !in batchLabels
                batchLabels = if (enabled) {
                    batchLabels + labelId
                } else {
                    batchLabels - labelId
                }
                viewModel.setLabel(ids, labelId, enabled)
            },
            onCreate = { name ->
                viewModel.createFolder(name)?.let { folder ->
                    batchLabels = batchLabels + folder.id
                    viewModel.setLabel(ids, folder.id, true)
                    true
                } ?: false
            },
            onDismiss = { showBatchLabels = false },
        )
    }

    if (showDeleteConfirm) {
        val ids = selectedNotes.map { it.id }.toSet()
        DeleteNotesDialog(
            count = selectedNotes.size,
            onConfirm = {
                viewModel.deleteNotes(ids)
                selectedIds = emptyList()
                showDeleteConfirm = false
            },
            onDismiss = { showDeleteConfirm = false },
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
    val pillSurface = notesCardColor()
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
            .background(notesCardColor())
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

// Very minimal non-interactive scrollbar overlay driven by the lazy layout info. The thumb
// size and offset approximate the visible fraction of the whole list, it fades in only while
// scrolling, and nothing is drawn when every item already fits in the viewport.
@Composable
private fun BoxScope.VerticalScrollbar(
    totalItemsCount: Int,
    firstVisibleIndex: Int,
    visibleCount: Int,
    isScrolling: Boolean,
) {
    val alphaAnim = remember { Animatable(0f) }
    LaunchedEffect(isScrolling) {
        if (isScrolling) {
            alphaAnim.animateTo(0.50f, tween(150))
        } else {
            delay(300)
            alphaAnim.animateTo(0f, tween(250))
        }
    }
    if (totalItemsCount <= visibleCount) return
    if (alphaAnim.value <= 0.01f) return
    val thumbFraction = (visibleCount.toFloat() / totalItemsCount).coerceIn(0.08f, 1f)
    val offsetFraction = (firstVisibleIndex.toFloat() / totalItemsCount)
        .coerceIn(0f, 1f - thumbFraction)
    BoxWithConstraints(
        modifier = Modifier
            .align(Alignment.CenterEnd)
            .fillMaxHeight()
            .padding(end = 2.dp, bottom = 72.dp)
            .width(3.dp),
    ) {
        val trackMaxHeight = maxHeight
        val thumbHeight = (trackMaxHeight * thumbFraction)
            .coerceAtLeast(48.dp)
            .coerceAtMost(trackMaxHeight)
        val thumbTop = (trackMaxHeight * offsetFraction)
            .coerceIn(0.dp, (trackMaxHeight - thumbHeight).coerceAtLeast(0.dp))
        Box(
            modifier = Modifier
                .padding(top = thumbTop)
                .width(3.dp)
                .height(thumbHeight)
                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = alphaAnim.value)),
        )
    }
}

@Composable
private fun BoxScope.ListScrollbar(state: LazyListState) {
    val info = state.layoutInfo
    VerticalScrollbar(
        totalItemsCount = info.totalItemsCount,
        firstVisibleIndex = info.visibleItemsInfo.minOfOrNull { it.index } ?: 0,
        visibleCount = info.visibleItemsInfo.size,
        isScrolling = state.isScrollInProgress,
    )
}

@Composable
private fun BoxScope.StaggeredScrollbar(state: LazyStaggeredGridState) {
    val info = state.layoutInfo
    VerticalScrollbar(
        totalItemsCount = info.totalItemsCount,
        firstVisibleIndex = info.visibleItemsInfo.minOfOrNull { it.index } ?: 0,
        visibleCount = info.visibleItemsInfo.size,
        isScrolling = state.isScrollInProgress,
    )
}

@Composable
private fun NotesList(
    notes: List<Note>,
    viewModel: NotesViewModel,
    viewMode: String,
    selectedIds: Set<String>,
    canReorder: Boolean,
    onNoteClick: (Note) -> Unit,
    onNoteLongClick: (Note) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
) {
    val noteMap = remember(notes) { notes.associateBy { it.id } }
    val gridState = rememberLazyStaggeredGridState()
    val listState = rememberLazyListState()
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val reorderThreshold = with(density) { 8.dp.toPx() }

    var draggedId by remember { mutableStateOf<String?>(null) }
    var dragVisual by remember { mutableStateOf<DragVisual?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var previewOrder by remember { mutableStateOf<List<String>?>(null) }
    var dropTargetId by remember { mutableStateOf<String?>(null) }
    var dropAfter by remember { mutableStateOf(false) }
    var dragAnchors by remember { mutableStateOf<Map<String, Float>>(emptyMap()) }
    var lastReorderOffset by remember { mutableStateOf(Offset.Zero) }
    // Measured size of the list viewport, used to keep the floating card inside the list.
    var dragViewport by remember { mutableStateOf(IntSize.Zero) }

    // Clamp the visual top to the list viewport so the floating copy never slides under the top
    // bar. Only rendering uses this; the raw dragOffset keeps tracking the finger.
    fun clampedDragOffset(): Offset {
        val visual = dragVisual ?: return Offset.Zero
        val maxTop = (dragViewport.height - visual.size.height).coerceAtLeast(0).toFloat()
        val top = (visual.offset.y + dragOffset.y).coerceIn(0f, maxTop)
        return Offset(dragOffset.x, top - visual.offset.y)
    }

    // The preview list keeps the committed order untouched until the drop is accepted.
    val orderedNotes = previewOrder?.mapNotNull { noteMap[it] } ?: notes
    val pinned = orderedNotes.filter { it.pinned }
    val others = orderedNotes.filterNot { it.pinned }
    val sections = pinned.isNotEmpty()
    val placeholderHeight = with(density) {
        (dragVisual?.size?.height ?: 0).toDp()
    }

    fun beginDrag(id: String) {
        // A sorted view would immediately undo the manual order after a drop, so adopt the
        // currently displayed sequence as the custom order before the drag starts.
        if (viewModel.sortOrder != SettingsPrefs.SORT_CUSTOM) {
            viewModel.adoptDisplayedOrder(notes.map { it.id })
        }
        val visual: DragVisual
        val anchors: Map<String, Float>
        if (viewMode == SettingsPrefs.VIEW_STAGGERED) {
            val info = gridState.layoutInfo.visibleItemsInfo
                .firstOrNull { it.key == id } ?: return
            visual = DragVisual(info.offset, info.size)
            anchors = gridState.layoutInfo.visibleItemsInfo.mapNotNull { item ->
                val key = item.key as? String ?: return@mapNotNull null
                if (!noteMap.containsKey(key)) return@mapNotNull null
                key to (item.offset.y + item.size.height / 2f)
            }.toMap()
        } else {
            val info = listState.layoutInfo.visibleItemsInfo
                .firstOrNull { it.key == id } ?: return
            val start = with(density) {
                contentPadding.calculateStartPadding(layoutDirection).roundToPx()
            }
            val end = with(density) {
                contentPadding.calculateEndPadding(layoutDirection).roundToPx()
            }
            visual = DragVisual(
                offset = IntOffset(start, info.offset),
                size = IntSize(
                    (listState.layoutInfo.viewportSize.width - start - end)
                        .coerceAtLeast(0),
                    info.size,
                ),
            )
            anchors = listState.layoutInfo.visibleItemsInfo.mapNotNull { item ->
                val key = item.key as? String ?: return@mapNotNull null
                if (!noteMap.containsKey(key)) return@mapNotNull null
                key to (item.offset + item.size / 2f)
            }.toMap()
        }
        draggedId = id
        dragVisual = visual
        dragOffset = Offset.Zero
        previewOrder = notes.map { it.id }
        dropTargetId = null
        dropAfter = false
        dragAnchors = anchors
        lastReorderOffset = Offset.Zero
    }

    fun maybeMovePreview(force: Boolean = false) {
        val id = draggedId ?: return
        val visual = dragVisual ?: return
        val preview = previewOrder ?: return
        val dragged = noteMap[id] ?: return
        if (!force && (dragOffset - lastReorderOffset).getDistance() < reorderThreshold) {
            return
        }
        // Hover math follows the raw finger position, not the clamped visual. The floating card
        // stays inside the list viewport, but the logical drag keeps moving so a tall card's center
        // can reach above the first card and land in slot 1; the gap preview is the feedback.
        val floatCenterY = visual.offset.y + visual.size.height / 2f + dragOffset.y
        val base = notes.map { it.id }.filterNot { it == id }
        val group = base.filter { noteMap[it]?.pinned == dragged.pinned }
        if (group.isEmpty()) return
        // Compare against anchored (visible) items. When the finger passes the first or last
        // visible item, insert next to that item rather than jumping to the absolute start or end
        // of the list; autoscroll can then bring the remaining notes into view.
        var insertAt = -1
        var lastAnchored = -1
        for (i in group.indices) {
            val center = dragAnchors[group[i]] ?: continue
            lastAnchored = i
            if (floatCenterY < center) {
                insertAt = i
                break
            }
        }
        val targetIndex = when {
            insertAt >= 0 -> insertAt
            lastAnchored >= 0 -> lastAnchored
            else -> 0
        }
        val target = group[targetIndex]
        val after = insertAt < 0 && lastAnchored >= 0
        val nextPreview = base.toMutableList().apply {
            val index = indexOf(target)
            add(index + if (after) 1 else 0, id)
        }
        if (nextPreview != preview) {
            previewOrder = nextPreview
            dropTargetId = target
            dropAfter = after
        }
        // Thresholds use the drag-start anchors, not the animating layout, so item animations
        // cannot feed back into the hover decision and make it oscillate.
        lastReorderOffset = dragOffset
    }

    fun finishDrop() {
        // Capture the final hover position before the drag visuals are torn down.
        maybeMovePreview(force = true)
        val id = draggedId
        val target = dropTargetId
        val after = dropAfter
        val preview = previewOrder
        val original = notes.map { it.id }
        draggedId = null
        dragVisual = null
        dragOffset = Offset.Zero
        dropTargetId = null
        dropAfter = false
        dragAnchors = emptyMap()
        if (id != null && target != null && preview != null && preview != original) {
            viewModel.moveNote(id, target, placeAfter = after)
            // Keep the preview order until the committed notes match it, avoiding a snap.
        } else {
            previewOrder = null
        }
    }

    fun cancelDrag() {
        draggedId = null
        dragVisual = null
        dragOffset = Offset.Zero
        dropTargetId = null
        dropAfter = false
        dragAnchors = emptyMap()
        lastReorderOffset = Offset.Zero
        previewOrder = null
    }

    // Autoscroll brings notes that were off-screen into view, so their viewport centers have to
    // join the anchor map. Drop anchors that left the viewport so a later hover never targets an
    // item that is no longer composed.
    fun syncDragAnchors() {
        val visible: List<Pair<String, Float>> =
            if (viewMode == SettingsPrefs.VIEW_STAGGERED) {
                gridState.layoutInfo.visibleItemsInfo.mapNotNull { item ->
                    val key = item.key as? String ?: return@mapNotNull null
                    if (!noteMap.containsKey(key)) return@mapNotNull null
                    key to (item.offset.y + item.size.height / 2f)
                }
            } else {
                listState.layoutInfo.visibleItemsInfo.mapNotNull { item ->
                    val key = item.key as? String ?: return@mapNotNull null
                    if (!noteMap.containsKey(key)) return@mapNotNull null
                    key to (item.offset + item.size / 2f)
                }
            }
        val visibleKeys = visible.map { it.first }.toSet()
        val kept = dragAnchors.filterKeys { it in visibleKeys }
        val added = visible.filter { (key, _) -> key !in kept }
        dragAnchors = kept + added
    }

    // While the floating card is held near the top or bottom edge, scroll the list every frame.
    // The preview slot follows the hover and keeps the source item composed; anchors shift with
    // the actual consumed scroll, not with item animations, so the hover stays stable.
    LaunchedEffect(draggedId) {
        if (draggedId == null) return@LaunchedEffect
        val (edge, maxSpeed, minVerticalDrag) = with(density) {
            Triple(96.dp.toPx(), 700.dp.toPx(), 12.dp.toPx())
        }
        var lastFrame = 0L
        while (true) {
            val dt = withFrameNanos { frame ->
                val elapsed = if (lastFrame == 0L) {
                    0f
                } else {
                    ((frame - lastFrame) / 1_000_000_000f).coerceAtMost(0.05f)
                }
                lastFrame = frame
                elapsed
            }
            val visual = dragVisual ?: break
            val viewportHeight = dragViewport.height.toFloat()
            if (viewportHeight <= 0f) continue
            // Require a small deliberate lift before edge scrolling; otherwise merely holding a
            // card that starts near an edge would scroll the list immediately.
            if (dragOffset.y > -minVerticalDrag && dragOffset.y < minVerticalDrag) continue
            // Same raw card center as the hover math above; the drawn card is clamped, this is not.
            val center = visual.offset.y + dragOffset.y + visual.size.height / 2f
            val direction: Float
            val intensity: Float
            // Only scroll in the direction the card is actually being pulled. A card that starts
            // near an edge should not scroll until the finger moves that way.
            if (center < edge && dragOffset.y < 0f) {
                direction = -1f
                intensity = ((edge - center) / edge).coerceIn(0f, 1f)
            } else if (center > viewportHeight - edge && dragOffset.y > 0f) {
                direction = 1f
                intensity = ((center - (viewportHeight - edge)) / edge).coerceIn(0f, 1f)
            } else {
                continue
            }
            // Keep a floor so the scroll starts as soon as the card enters the edge zone.
            val speed = direction * maxSpeed * (0.2f + 0.8f * intensity)
            val delta = speed * dt
            if (delta == 0f) continue
            val consumed = if (viewMode == SettingsPrefs.VIEW_STAGGERED) {
                gridState.scrollBy(delta)
            } else {
                listState.scrollBy(delta)
            }
            if (consumed != 0f) {
                dragAnchors = dragAnchors.mapValues { (_, y) -> y - consumed }
                syncDragAnchors()
                maybeMovePreview(force = true)
            }
        }
    }

    LaunchedEffect(previewOrder, notes) {
        val preview = previewOrder ?: return@LaunchedEffect
        if (draggedId == null && notes.map { it.id } == preview) {
            previewOrder = null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { dragViewport = it },
    ) {
        if (viewMode == SettingsPrefs.VIEW_STAGGERED) {
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                state = gridState,
                contentPadding = contentPadding,
                verticalItemSpacing = 12.dp,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (sections) {
                    item(span = StaggeredGridItemSpan.FullLine) {
                        NotesSectionHeader(stringResource(R.string.pinned_section))
                    }
                    staggeredItems(pinned, key = { it.id }) { note ->
                        DraggableNoteItem(
                            note = note,
                            viewModel = viewModel,
                            selectedIds = selectedIds,
                            canReorder = canReorder,
                            draggedId = draggedId,
                            placeholderHeight = placeholderHeight,
                            itemModifier = Modifier.animateItem(
                                fadeInSpec = null,
                                fadeOutSpec = null,
                                placementSpec = if (gridState.isScrollInProgress && draggedId == null) null else spring(),
                            ),
                            onNoteClick = onNoteClick,
                            onNoteLongClick = onNoteLongClick,
                            onDragStart = { beginDrag(note.id) },
                            onDrag = { amount ->
                                dragOffset += amount
                                maybeMovePreview()
                            },
                            onDragEnd = { finishDrop() },
                            onDragCancel = { cancelDrag() },
                        )
                    }
                }
                if (sections && others.isNotEmpty()) {
                    item(span = StaggeredGridItemSpan.FullLine) {
                        NotesSectionHeader(stringResource(R.string.others_section))
                    }
                }
                staggeredItems(others, key = { it.id }) { note ->
                    DraggableNoteItem(
                        note = note,
                        viewModel = viewModel,
                        selectedIds = selectedIds,
                        canReorder = canReorder,
                        draggedId = draggedId,
                        placeholderHeight = placeholderHeight,
                        itemModifier = Modifier.animateItem(
                            fadeInSpec = null,
                            fadeOutSpec = null,
                            placementSpec = if (gridState.isScrollInProgress && draggedId == null) null else spring(),
                        ),
                        onNoteClick = onNoteClick,
                        onNoteLongClick = onNoteLongClick,
                        onDragStart = { beginDrag(note.id) },
                        onDrag = { amount ->
                            dragOffset += amount
                            maybeMovePreview()
                        },
                        onDragEnd = { finishDrop() },
                        onDragCancel = { cancelDrag() },
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = contentPadding,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (sections) {
                    item { NotesSectionHeader(stringResource(R.string.pinned_section)) }
                    items(pinned, key = { it.id }) { note ->
                        DraggableNoteItem(
                            note = note,
                            viewModel = viewModel,
                            selectedIds = selectedIds,
                            canReorder = canReorder,
                            draggedId = draggedId,
                            placeholderHeight = placeholderHeight,
                            itemModifier = Modifier.animateItem(
                                fadeInSpec = null,
                                fadeOutSpec = null,
                                placementSpec = if (listState.isScrollInProgress && draggedId == null) null else spring(),
                            ),
                            onNoteClick = onNoteClick,
                            onNoteLongClick = onNoteLongClick,
                            onDragStart = { beginDrag(note.id) },
                            onDrag = { amount ->
                                dragOffset += amount
                                maybeMovePreview()
                            },
                            onDragEnd = { finishDrop() },
                            onDragCancel = { cancelDrag() },
                        )
                    }
                }
                if (sections && others.isNotEmpty()) {
                    item { NotesSectionHeader(stringResource(R.string.others_section)) }
                }
                items(others, key = { it.id }) { note ->
                    DraggableNoteItem(
                        note = note,
                        viewModel = viewModel,
                        selectedIds = selectedIds,
                        canReorder = canReorder,
                        draggedId = draggedId,
                        placeholderHeight = placeholderHeight,
                        itemModifier = Modifier.animateItem(
                            fadeInSpec = null,
                            fadeOutSpec = null,
                            placementSpec = if (listState.isScrollInProgress && draggedId == null) null else spring(),
                        ),
                        onNoteClick = onNoteClick,
                        onNoteLongClick = onNoteLongClick,
                        onDragStart = { beginDrag(note.id) },
                        onDrag = { amount ->
                            dragOffset += amount
                            maybeMovePreview()
                        },
                        onDragEnd = { finishDrop() },
                        onDragCancel = { cancelDrag() },
                    )
                }
            }
        }

        if (viewMode == SettingsPrefs.VIEW_STAGGERED) {
            StaggeredScrollbar(gridState)
        } else {
            ListScrollbar(listState)
        }

        val visual = dragVisual
        val floatingId = draggedId
        if (visual != null && floatingId != null) {
            val note = noteMap[floatingId]
            if (note != null) {
                Box(
                    modifier = Modifier
                        .offset {
                            val clamped = clampedDragOffset()
                            IntOffset(
                                (visual.offset.x + clamped.x).roundToInt(),
                                (visual.offset.y + clamped.y).roundToInt(),
                            )
                        }
                        .width(with(density) { visual.size.width.toDp() })
                        .graphicsLayer {
                            scaleX = 1.02f
                            scaleY = 1.02f
                        }
                        .shadow(
                            elevation = 6.dp,
                            shape = RoundedCornerShape(18.dp),
                        )
                        .zIndex(2f),
                ) {
                    NoteCard(
                        note = note,
                        viewModel = viewModel,
                        onClick = {},
                        onLongClick = null,
                        selected = true,
                    )
                }
            }
        }
    }
}

/**
 * One note row: the visible card plus the placeholder gap shown while it is dragged. The card
 * stays composed but invisible during the drag so its pointer input keeps receiving the gesture.
 */
@Composable
private fun DraggableNoteItem(
    note: Note,
    viewModel: NotesViewModel,
    selectedIds: Set<String>,
    canReorder: Boolean,
    draggedId: String?,
    placeholderHeight: Dp,
    itemModifier: Modifier,
    onNoteClick: (Note) -> Unit,
    onNoteLongClick: (Note) -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
) {
    val dragged = note.id == draggedId
    Box(modifier = itemModifier) {
        // The zero-height placeholder grows to the dragged card's height as the moving gap.
        Box(
            Modifier
                .fillMaxWidth()
                .height(if (dragged) placeholderHeight else 0.dp),
        )
        // The source card stays composed but transparent so its pointer input owns the drag.
        Box(modifier = if (dragged) Modifier.alpha(0f) else Modifier) {
            NoteCard(
                note = note,
                viewModel = viewModel,
                onClick = { onNoteClick(note) },
                onLongClick = { onNoteLongClick(note) },
                selected = note.id in selectedIds,
                canReorder = canReorder,
                onDragStart = onDragStart,
                onDrag = onDrag,
                onDragEnd = onDragEnd,
                onDragCancel = onDragCancel,
            )
        }
    }
}

@Composable
private fun NotesSectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 4.dp),
    )
}

@Composable
internal fun NoteCard(
    note: Note,
    viewModel: NotesViewModel,
    onClick: () -> Unit,
    dateLabel: String? = null,
    onLongClick: (() -> Unit)? = null,
    selected: Boolean = false,
    canReorder: Boolean = false,
    onDragStart: () -> Unit = {},
    onDrag: (Offset) -> Unit = {},
    onDragEnd: () -> Unit = {},
    onDragCancel: () -> Unit = onDragEnd,
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    // A drag long-press also produces a normal release; swallow that one click.
    var longPressConsumed by remember { mutableStateOf(false) }
    // The pointer input block is keyed by the note id and survives recompositions, so keep the
    // drag callbacks current instead of capturing the composition they were first built with.
    val currentOnLongClick by rememberUpdatedState(onLongClick)
    val currentOnDragStart by rememberUpdatedState(onDragStart)
    val currentOnDrag by rememberUpdatedState(onDrag)
    val currentOnDragEnd by rememberUpdatedState(onDragEnd)
    val currentOnDragCancel by rememberUpdatedState(onDragCancel)
    val labelNames = viewModel.labelNames(note.labelIds)
    val palette = notePalette(note.tint, page = false)
    val tinted = noteSeedColor(note.tint) != null
    val cardShape = RoundedCornerShape(18.dp)
    val preview = remember(note.body) { previewFor(note.body) }
    // Reorderable cards must not install a long-press handler of their own: it competes with the
    // drag detector and can turn an intended lift into a list scroll. Plain clickable keeps taps
    // and ripples while leaving moves to the drag detector. Non-reorderable cards keep the normal
    // combined click behavior.
    val clickModifier = if (canReorder) {
        Modifier.clickable {
            if (longPressConsumed) {
                // Release that ended a long-press drag: do not toggle/open the note.
                longPressConsumed = false
            } else {
                onClick()
            }
        }
    } else {
        Modifier.combinedClickable(
            onClick = onClick,
            onLongClick = onLongClick,
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .then(clickModifier)
            .then(
                if (canReorder) {
                    // Long-press selects and lifts in one motion; the same gesture then drags.
                    // The detector is always present so it is part of the pointer path from the
                    // initial down instead of being attached after selection.
                    Modifier
                        .pointerInput(note.id) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                longPressConsumed = false
                            }
                        }
                        .pointerInput(note.id) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    longPressConsumed = true
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    currentOnLongClick?.invoke()
                                    currentOnDragStart()
                                },
                                onDrag = { change, amount ->
                                    change.consume()
                                    currentOnDrag(amount)
                                },
                                onDragEnd = { currentOnDragEnd() },
                                onDragCancel = { currentOnDragCancel() },
                            )
                        }
                } else {
                    Modifier
                },
            )
            .then(
                when {
                    selected -> Modifier.border(
                        width = 2.dp,
                        color = MaterialTheme.colorScheme.primary,
                        shape = cardShape,
                    )

                    tinted -> Modifier

                    else -> Modifier.border(
                        width = 1.dp,
                        color = palette.outline,
                        shape = cardShape,
                    )
                },
            ),
        shape = cardShape,
        colors = CardDefaults.cardColors(
            containerColor = palette.container,
            contentColor = palette.content,
        ),
    ) {
        Box {
            Column {
                if (note.images.isNotEmpty()) {
                    NoteCardImages(
                        context = context,
                        images = note.images.take(3),
                    )
                }
                Column(Modifier.padding(20.dp)) {
                    if (labelNames.isNotEmpty()) {
                        Text(
                            text = labelNames.joinToString(" · "),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(bottom = 6.dp),
                        )
                    }
                    Text(
                        text = note.title.ifBlank { stringResource(R.string.untitled) },
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.content,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (dateLabel != null) {
                        Text(
                            text = dateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    Text(
                        text = preview.ifBlank {
                            stringResource(R.string.no_additional_text)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.muted,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun NoteCardImages(
    context: Context,
    images: List<String>,
) {
    val aspects by produceState<Map<String, Float>>(emptyMap(), images) {
        value = withContext(Dispatchers.IO) {
            images.associateWith { AttachmentStore.aspect(context, it) ?: 1f }
        }
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val gap = 2.dp
        val totalAspect = images.sumOf { (aspects[it] ?: 1f).toDouble() }.toFloat()
        val usable = maxWidth - gap * (images.size - 1)
        val height = usable / totalAspect
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            images.forEach { path ->
                val ratio = (aspects[path] ?: 1f) / totalAspect
                val bitmap by produceState<Bitmap?>(initialValue = null, key1 = path) {
                    value = withContext(Dispatchers.IO) {
                        AttachmentStore.load(context, path, 512)
                    }
                }
                Box(
                    modifier = Modifier
                        .width(usable * ratio)
                        .height(height)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                ) {
                    val image = bitmap
                    if (image != null) {
                        Image(
                            bitmap = image.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
    }
}

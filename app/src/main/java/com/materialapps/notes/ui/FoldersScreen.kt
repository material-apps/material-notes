@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.materialapps.notes.ui

import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.materialapps.notes.R
import com.materialapps.notes.model.Folder
import com.materialapps.notes.notesBarColor
import com.materialapps.notes.notesCardColor
import com.materialapps.notes.notesPageColor

@Composable
fun FoldersScreen(
    viewModel: NotesViewModel,
    onBack: () -> Unit,
    onOpenFolder: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    editMode: Boolean = false,
) {
    var showCreate by rememberSaveable { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<Folder?>(null) }
    var deleting by remember { mutableStateOf<Folder?>(null) }
    val listState = rememberLazyListState()
    val haptics = LocalHapticFeedback.current
    var draggedId by remember { mutableStateOf<String?>(null) }
    var dragAmount by remember { mutableStateOf(Offset.Zero) }
    var previewOrder by remember { mutableStateOf<List<Folder>>(emptyList()) }
    var dragAnchors by remember { mutableStateOf<Map<String, Float>>(emptyMap()) }
    // A drag long-press also produces a normal release; swallow that one card click.
    var swallowCardClick by remember { mutableStateOf(false) }
    val shownFolders = if (draggedId != null) previewOrder else viewModel.folders
    val folderCreatedMessage = stringResource(R.string.folder_created)
    val folderRenamedMessage = stringResource(R.string.folder_renamed)
    val folderDeletedMessage = stringResource(R.string.folder_deleted)

    Scaffold(
        containerColor = notesPageColor(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.folders)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showCreate = true }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_add),
                            contentDescription = stringResource(R.string.new_folder),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = notesBarColor(),
                ),
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (viewModel.folders.isEmpty()) {
                EmptyState(
                    title = stringResource(R.string.folders_empty_title),
                    hint = stringResource(R.string.folders_empty_hint),
                    modifier = Modifier.align(Alignment.Center),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    state = listState,
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        top = 8.dp,
                        end = 16.dp,
                        bottom = 24.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(shownFolders, key = { it.id }) { folder ->
                        val count = viewModel.noteCount(folder.id)
                        val isDragged = draggedId == folder.id
                        Card(
                            onClick = {
                                if (swallowCardClick) {
                                    swallowCardClick = false
                                } else {
                                    onOpenFolder(folder.id)
                                }
                            },
                            modifier = Modifier
                                .animateItem(
                                    fadeInSpec = null,
                                    fadeOutSpec = null,
                                    placementSpec = if (listState.isScrollInProgress && draggedId == null) {
                                        null
                                    } else {
                                        spring()
                                    },
                                )
                                .pointerInput(folder.id) {
                                    awaitEachGesture {
                                        awaitFirstDown(requireUnconsumed = false)
                                        swallowCardClick = false
                                    }
                                }
                                .then(
                                    if (isDragged) {
                                        Modifier
                                            .graphicsLayer { translationY = dragAmount.y }
                                            .zIndex(1f)
                                    } else {
                                        Modifier
                                    },
                                )
                                .fillMaxWidth(),
                            shape = MaterialTheme.shapes.extraLarge,
                            colors = CardDefaults.cardColors(
                                containerColor = notesCardColor(),
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(
                                    start = 20.dp,
                                    top = 10.dp,
                                    end = 6.dp,
                                    bottom = 10.dp,
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_label),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(start = 16.dp),
                                ) {
                                    Text(
                                        text = folder.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = pluralStringResource(
                                            R.plurals.folder_note_count,
                                            count,
                                            count,
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (editMode) {
                                    IconButton(onClick = { renaming = folder }) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_edit),
                                            contentDescription = stringResource(R.string.rename_folder),
                                        )
                                    }
                                    IconButton(onClick = { deleting = folder }) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_delete),
                                            contentDescription = stringResource(R.string.delete_folder),
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .pointerInput(folder.id) {
                                                detectDragGesturesAfterLongPress(
                                                    onDragStart = {
                                                        haptics.performHapticFeedback(
                                                            HapticFeedbackType.LongPress,
                                                        )
                                                        swallowCardClick = true
                                                        val anchors =
                                                            listState.layoutInfo.visibleItemsInfo.mapNotNull { item ->
                                                                val key = item.key as? String
                                                                    ?: return@mapNotNull null
                                                                key to (item.offset + item.size / 2f)
                                                            }.toMap()
                                                        if (folder.id in anchors) {
                                                            dragAnchors = anchors
                                                            draggedId = folder.id
                                                            dragAmount = Offset.Zero
                                                            previewOrder = viewModel.folders
                                                        }
                                                    },
                                                    onDrag = { change, amount ->
                                                        change.consume()
                                                        val dragged = draggedId
                                                        if (dragged != null && dragged == folder.id) {
                                                            dragAmount += amount
                                                            val anchorCenter = dragAnchors[dragged]
                                                            if (anchorCenter != null) {
                                                                val draggedCenter =
                                                                    anchorCenter + dragAmount.y
                                                                val currentIndex =
                                                                    previewOrder.indexOfFirst { it.id == dragged }
                                                                val draggedFolder =
                                                                    previewOrder.firstOrNull { it.id == dragged }
                                                                val others = dragAnchors.entries
                                                                    .filter { it.key != dragged }
                                                                    .sortedBy { it.value }
                                                                if (
                                                                    currentIndex >= 0 &&
                                                                    draggedFolder != null &&
                                                                    others.isNotEmpty()
                                                                ) {
                                                                    val firstAfter = others.firstOrNull {
                                                                        draggedCenter < it.value
                                                                    }
                                                                    val targetId = firstAfter?.key
                                                                        ?: others.last().key
                                                                    val withoutDragged = previewOrder
                                                                        .filterNot { it.id == dragged }
                                                                    val targetRaw = withoutDragged
                                                                        .indexOfFirst { it.id == targetId }
                                                                    if (targetRaw >= 0) {
                                                                        val targetIndex = (
                                                                            targetRaw +
                                                                                if (firstAfter == null) 1 else 0
                                                                            ).coerceIn(0, withoutDragged.size)
                                                                        val nextPreview = withoutDragged
                                                                            .toMutableList()
                                                                            .apply {
                                                                                add(targetIndex, draggedFolder)
                                                                            }
                                                                        if (
                                                                            nextPreview.map { it.id } !=
                                                                            previewOrder.map { it.id }
                                                                        ) {
                                                                            previewOrder = nextPreview
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    },
                                                    onDragEnd = {
                                                        swallowCardClick = true
                                                        if (
                                                            draggedId != null &&
                                                            previewOrder.map { it.id } !=
                                                            viewModel.folders.map { it.id }
                                                        ) {
                                                            viewModel.reorderFolders(
                                                                previewOrder.map { it.id },
                                                            )
                                                        }
                                                        draggedId = null
                                                        dragAmount = Offset.Zero
                                                        dragAnchors = emptyMap()
                                                    },
                                                    onDragCancel = {
                                                        swallowCardClick = true
                                                        draggedId = null
                                                        dragAmount = Offset.Zero
                                                        dragAnchors = emptyMap()
                                                        previewOrder = viewModel.folders
                                                    },
                                                )
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_drag_handle),
                                            contentDescription = stringResource(R.string.reorder_label),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        FolderNameDialog(
            title = stringResource(R.string.new_folder),
            confirmLabel = stringResource(R.string.create),
            initialName = "",
            existingNames = viewModel.folders.map { it.name }.toSet(),
            onDismiss = { showCreate = false },
            onConfirm = { name ->
                val folder = viewModel.createFolder(name)
                showCreate = false
                if (folder != null) {
                    onShowMessage(folderCreatedMessage)
                }
            },
        )
    }

    renaming?.let { folder ->
        FolderNameDialog(
            title = stringResource(R.string.rename_folder),
            confirmLabel = stringResource(R.string.rename),
            initialName = folder.name,
            existingNames = viewModel.folders
                .filterNot { it.id == folder.id }
                .map { it.name }
                .toSet(),
            onDismiss = { renaming = null },
            onConfirm = { name ->
                viewModel.renameFolder(folder, name)
                renaming = null
                onShowMessage(folderRenamedMessage)
            },
        )
    }

    deleting?.let { folder ->
        ConfirmDialog(
            title = stringResource(R.string.folder_delete_title),
            message = stringResource(R.string.folder_delete_message),
            confirmLabel = stringResource(R.string.delete),
            onDismiss = { deleting = null },
            onConfirm = {
                viewModel.deleteFolder(folder)
                deleting = null
                onShowMessage(folderDeletedMessage)
            },
        )
    }
}

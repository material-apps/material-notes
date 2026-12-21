@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.materialapps.notes.ui

import androidx.annotation.StringRes
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.materialapps.notes.model.Note
import com.materialapps.notes.notePalette
import com.materialapps.notes.noteSeedColor
import com.materialapps.notes.notesBarColor
import com.materialapps.notes.notesPageColor

@Composable
fun BinScreen(
    viewModel: NotesViewModel,
    onBack: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    var deletingNote by remember { mutableStateOf<Note?>(null) }
    var showEmptyConfirm by rememberSaveable { mutableStateOf(false) }
    val notes = viewModel.trashNotes
    val noteRestoredMessage = stringResource(R.string.note_restored)

    // Expired notes are purged when the Bin opens; the view model handles IO off the main thread.
    LaunchedEffect(Unit) { viewModel.purgeExpiredTrash() }

    Scaffold(
        containerColor = notesPageColor(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.bin_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
                actions = {
                    if (notes.isNotEmpty()) {
                        TextButton(
                            onClick = { showEmptyConfirm = true },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error,
                            ),
                        ) {
                            Text(stringResource(R.string.empty_bin))
                        }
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
            if (notes.isEmpty()) {
                EmptyState(
                    title = stringResource(R.string.bin_empty_title),
                    hint = stringResource(R.string.bin_empty_hint),
                    iconRes = R.drawable.ic_delete,
                    modifier = Modifier.align(Alignment.Center),
                )
            } else {
                Column(Modifier.fillMaxSize()) {
                    val retentionLabel = stringResource(
                        R.string.bin_retention,
                        stringResource(binAutoDeleteLabelRes(viewModel.autoDeleteDays)),
                    )
                    Column(
                        modifier = Modifier.padding(
                            start = 20.dp,
                            end = 20.dp,
                            top = 4.dp,
                            bottom = 4.dp,
                        ),
                    ) {
                        Text(
                            text = pluralStringResource(
                                R.plurals.note_count,
                                notes.size,
                                notes.size,
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = retentionLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp, 4.dp, 16.dp, 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(notes, key = { it.id }) { note ->
                            BinNoteCard(
                                note = note,
                                viewModel = viewModel,
                                modifier = Modifier.animateItem(
                                    fadeInSpec = null,
                                    fadeOutSpec = null,
                                    placementSpec = spring(),
                                ),
                                onRestore = {
                                    viewModel.restoreFromTrash(note.id)
                                    onShowMessage(noteRestoredMessage)
                                },
                                onDeleteForever = { deletingNote = note },
                            )
                        }
                    }
                }
            }
        }
    }

    deletingNote?.let { note ->
        ConfirmDialog(
            title = stringResource(R.string.delete_forever_title),
            message = stringResource(R.string.delete_forever_message),
            confirmLabel = stringResource(R.string.delete_forever),
            onDismiss = { deletingNote = null },
            onConfirm = {
                viewModel.deleteForeverFromTrash(note.id)
                deletingNote = null
            },
            destructive = true,
        )
    }

    if (showEmptyConfirm) {
        ConfirmDialog(
            title = stringResource(R.string.empty_bin_title),
            message = stringResource(R.string.empty_bin_message),
            confirmLabel = stringResource(R.string.empty_bin),
            onDismiss = { showEmptyConfirm = false },
            onConfirm = {
                viewModel.emptyTrash()
                showEmptyConfirm = false
            },
            destructive = true,
        )
    }
}

@Composable
private fun BinNoteCard(
    note: Note,
    viewModel: NotesViewModel,
    modifier: Modifier = Modifier,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit,
) {
    val context = LocalContext.current
    val palette = notePalette(note.tint, page = false)
    val tinted = noteSeedColor(note.tint) != null
    val cardShape = RoundedCornerShape(18.dp)
    val labelNames = viewModel.labelNames(note.labelIds)
    val preview = remember(note.body) { previewFor(note.body) }
    val deletedLabel = if (note.deletedAt > 0L) {
        stringResource(R.string.deleted_label, inlineRelativeTime(context, note.deletedAt))
    } else {
        null
    }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (tinted) {
                    Modifier
                } else {
                    Modifier.border(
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
        Column {
            if (note.images.isNotEmpty()) {
                NoteCardImages(
                    noteId = note.id,
                    images = note.images.take(3),
                    fromTrash = true,
                )
            }
            Column(Modifier.padding(20.dp)) {
                if (labelNames.isNotEmpty()) {
                    Text(
                        text = labelNames.joinToString(" · "),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.muted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
                Text(
                    text = note.title.ifBlank { stringResource(R.string.untitled) },
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.content,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (deletedLabel != null) {
                    Text(
                        text = deletedLabel,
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
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalButton(
                        onClick = onRestore,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_undo),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.restore))
                    }
                    TextButton(
                        onClick = onDeleteForever,
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error,
                        ),
                    ) {
                        Text(stringResource(R.string.delete_forever))
                    }
                }
            }
        }
    }
}

@StringRes
private fun binAutoDeleteLabelRes(days: Int): Int = when (days) {
    7 -> R.string.auto_delete_7
    14 -> R.string.auto_delete_14
    30 -> R.string.auto_delete_30
    60 -> R.string.auto_delete_60
    else -> R.string.auto_delete_off
}

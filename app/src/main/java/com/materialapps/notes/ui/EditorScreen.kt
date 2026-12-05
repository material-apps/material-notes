@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.materialapps.notes.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.materialapps.notes.R
import com.materialapps.notes.model.Note
import com.materialapps.notes.notesBarColor
import com.materialapps.notes.notesPageColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.UUID

@Composable
fun EditorScreen(
    viewModel: NotesViewModel,
    noteId: String?,
    onClose: () -> Unit,
    onShowAction: (message: String, actionLabel: String, action: () -> Unit) -> Unit,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val lifecycleOwner = LocalLifecycleOwner.current

    if (!viewModel.loaded) {
        Box(Modifier.fillMaxSize())
        return
    }

    val existing = noteId?.let(viewModel::noteById)
    if (noteId != null && existing == null) {
        LaunchedEffect(noteId) { onClose() }
        return
    }

    val generatedId = rememberSaveable { UUID.randomUUID().toString() }
    val id = noteId ?: generatedId
    val createdAt = rememberSaveable(id) {
        existing?.createdAt ?: System.currentTimeMillis()
    }
    var title by rememberSaveable(id) { mutableStateOf(existing?.title.orEmpty()) }
    var folderId by rememberSaveable(id) {
        mutableStateOf(existing?.folderId ?: viewModel.newNoteFolderId)
    }
    val body = rememberSaveable(id, saver = RichTextStateSaver) {
        createRichTextState(
            existing?.body.orEmpty(),
            existing?.spans.orEmpty(),
        )
    }
    var saved by rememberSaveable(id) { mutableStateOf(existing != null) }
    var dirty by rememberSaveable(id) { mutableStateOf(false) }
    var isEditing by rememberSaveable(id) { mutableStateOf(existing == null) }
    var deleted by remember { mutableStateOf(false) }
    var showFolderPicker by remember { mutableStateOf(false) }
    var revision by remember { mutableIntStateOf(0) }
    var lastBody by rememberSaveable(id) { mutableStateOf(body.text.toString()) }
    var wordCount by remember { mutableIntStateOf(countWords(body.text)) }
    var textLayout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var focusTitleOnEdit by rememberSaveable(id) { mutableStateOf(false) }

    val titleFocus = remember { FocusRequester() }
    val bodyFocus = remember { FocusRequester() }
    val bodyScroll = rememberScrollState()

    val deletedMessage = stringResource(R.string.note_deleted)
    val undoLabel = stringResource(R.string.undo_action)
    val wordLabel = pluralStringResource(R.plurals.word_count, wordCount, wordCount)
    val folderLabel = viewModel.folderName(folderId)?.let {
        stringResource(R.string.folder_label, it)
    } ?: stringResource(R.string.not_in_folder)
    val status = when {
        !saved -> stringResource(R.string.draft)
        dirty -> stringResource(R.string.unsaved)
        else -> stringResource(R.string.saved)
    }
    val meta = if (isEditing) {
        stringResource(R.string.editor_meta, status, wordLabel)
    } else {
        wordLabel
    }

    fun markChanged() {
        dirty = true
        revision++
    }

    fun save(): Boolean {
        if (deleted) return false
        val text = body.text.toString()
        val cleanTitle = title.trim()
        if (!saved && cleanTitle.isEmpty() && text.isBlank()) return false
        val spans = serializeSpans(body)
        val current = viewModel.noteById(id)
        if (current != null &&
            current.title == cleanTitle &&
            current.body == text &&
            current.spans == spans &&
            current.folderId == folderId
        ) {
            saved = true
            dirty = false
            return true
        }
        viewModel.saveNote(
            Note(
                id = id,
                title = cleanTitle,
                body = text,
                createdAt = createdAt,
                updatedAt = System.currentTimeMillis(),
                spans = spans,
                folderId = folderId,
            ),
        )
        saved = true
        dirty = false
        return true
    }

    fun finishEditing() {
        val ok = save()
        if (ok) {
            isEditing = false
            keyboard?.hide()
            focusManager.clearFocus()
        } else if (!saved) {
            onClose()
        }
    }

    fun close() {
        save()
        keyboard?.hide()
        focusManager.clearFocus()
        onClose()
    }

    fun deleteNoteNow() {
        val snapshot = Note(
            id = id,
            title = title.trim(),
            body = body.text.toString(),
            createdAt = createdAt,
            updatedAt = System.currentTimeMillis(),
            spans = serializeSpans(body),
            folderId = folderId,
        )
        val wasSaved = saved
        deleted = true
        viewModel.deleteNote(id)
        keyboard?.hide()
        focusManager.clearFocus()
        onClose()
        if (wasSaved) {
            onShowAction(deletedMessage, undoLabel) {
                viewModel.saveNote(snapshot)
            }
        }
    }

    fun applyFormat(action: () -> Unit) {
        action()
        markChanged()
        bodyFocus.requestFocus()
    }

    BackHandler { close() }

    val latestSave = rememberUpdatedState { save() }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                latestSave.value()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(isEditing) {
        if (isEditing) {
            val target = when {
                focusTitleOnEdit -> titleFocus
                title.isBlank() -> titleFocus
                else -> bodyFocus
            }
            target.requestFocus()
            keyboard?.show()
        } else {
            keyboard?.hide()
            focusManager.clearFocus()
        }
    }

    LaunchedEffect(body.text) {
        normalizeCheckboxPrefixes(body)
        val value = body.text.toString()
        if (value != lastBody) {
            markChanged()
            lastBody = value
        }
        delay(250)
        wordCount = withContext(Dispatchers.Default) { countWords(value) }
    }

    LaunchedEffect(revision) {
        if (dirty) {
            delay(1500)
            if (dirty) {
                save()
            }
        }
    }

    LaunchedEffect(viewModel.folders) {
        if (folderId.isNotEmpty() && viewModel.folders.none { it.id == folderId }) {
            folderId = ""
            markChanged()
        }
    }

    val bodyStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = viewModel.textSizeSp.sp,
        lineHeight = (viewModel.textSizeSp + 6).sp,
        color = MaterialTheme.colorScheme.onSurface,
    )

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        containerColor = notesPageColor(),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = { close() }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
                title = { Text(stringResource(R.string.editor_title)) },
                actions = {
                    if (isEditing) {
                        TextButton(onClick = { finishEditing() }) {
                            Text(
                                stringResource(R.string.save),
                                style = MaterialTheme.typography.labelLargeEmphasized,
                            )
                        }
                    } else {
                        IconButton(
                            onClick = {
                                focusTitleOnEdit = false
                                isEditing = true
                            },
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_edit),
                                contentDescription = stringResource(R.string.edit_note),
                            )
                        }
                    }
                    IconButton(onClick = { showFolderPicker = true }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_folder),
                            contentDescription = stringResource(R.string.move_to_folder),
                        )
                    }
                    IconButton(onClick = { deleteNoteNow() }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_delete),
                            contentDescription = stringResource(R.string.delete_note),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = notesBarColor(),
                ),
            )
        },
        bottomBar = {
            if (isEditing) {
                EditorToolbar(
                    state = body,
                    onChanged = { markChanged() },
                    onFormat = { applyFormat(it) },
                    onHideKeyboard = { keyboard?.hide() },
                )
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp),
        ) {
            if (isEditing) {
                BasicTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        markChanged()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(titleFocus),
                    textStyle = MaterialTheme.typography.headlineMedium.copy(
                        color = MaterialTheme.colorScheme.onSurface,
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(
                        onNext = { bodyFocus.requestFocus() },
                    ),
                    decorationBox = { inner ->
                        Box {
                            if (title.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.title_hint),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            inner()
                        }
                    },
                )
            } else {
                Text(
                    text = title.ifBlank { stringResource(R.string.untitled) },
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            focusTitleOnEdit = true
                            isEditing = true
                        },
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = folderLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(top = 8.dp, bottom = 8.dp),
            ) {
                NoteBodyField(
                    state = body,
                    editable = isEditing,
                    textStyle = bodyStyle,
                    scrollState = bodyScroll,
                    textLayout = textLayout,
                    onTextLayout = { textLayout = it },
                    onToggleCheck = { start, end ->
                        toggleCheckAt(body, start, end)
                        markChanged()
                    },
                    onTapToEdit = { offset ->
                        placeCursorAt(body, offset)
                        focusTitleOnEdit = false
                        isEditing = true
                    },
                    placeholder = stringResource(
                        if (isEditing) R.string.body_hint else R.string.empty_note,
                    ),
                    modifier = Modifier
                        .fillMaxSize()
                        .focusRequester(bodyFocus),
                )
            }
        }
    }

    if (showFolderPicker) {
        AlertDialog(
            onDismissRequest = { showFolderPicker = false },
            shape = MaterialTheme.shapes.extraLarge,
            title = { Text(stringResource(R.string.move_to_folder)) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    if (viewModel.folders.isEmpty()) {
                        Text(
                            text = stringResource(R.string.move_to_folder_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    viewModel.folders.forEach { folder ->
                        FolderChoiceRow(
                            label = folder.name,
                            selected = folderId == folder.id,
                            onClick = {
                                if (folderId != folder.id) {
                                    folderId = folder.id
                                    markChanged()
                                }
                                showFolderPicker = false
                            },
                        )
                    }
                    if (folderId.isNotEmpty()) {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                        FolderChoiceRow(
                            label = stringResource(R.string.remove_from_folder),
                            selected = false,
                            onClick = {
                                folderId = ""
                                markChanged()
                                showFolderPicker = false
                            },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFolderPicker = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun EditorToolbar(
    state: TextFieldState,
    onChanged: () -> Unit,
    onFormat: (() -> Unit) -> Unit,
    onHideKeyboard: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        // Concentric optical radius: 28dp outer minus the 4dp row inset = the 24dp
        // radius of the 48dp circular format buttons inside.
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {
                    state.undoState.undo()
                    onChanged()
                },
                enabled = state.undoState.canUndo,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_undo),
                    contentDescription = stringResource(R.string.undo),
                )
            }
            IconButton(
                onClick = {
                    state.undoState.redo()
                    onChanged()
                },
                enabled = state.undoState.canRedo,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_redo),
                    contentDescription = stringResource(R.string.redo),
                )
            }
            ToolbarDivider()
            FormatTextButton(
                label = stringResource(R.string.format_bold_symbol),
                description = stringResource(R.string.bold),
                active = isInlineStyleActive(state, BoldStyle),
                onClick = { onFormat { toggleInlineStyle(state, BoldStyle) } },
            )
            FormatTextButton(
                label = stringResource(R.string.format_italic_symbol),
                description = stringResource(R.string.italic),
                active = isInlineStyleActive(state, ItalicStyle),
                onClick = { onFormat { toggleInlineStyle(state, ItalicStyle) } },
            )
            FormatTextButton(
                label = stringResource(R.string.format_strike_symbol),
                description = stringResource(R.string.strikethrough),
                active = isInlineStyleActive(state, StrikeStyle),
                onClick = { onFormat { toggleInlineStyle(state, StrikeStyle) } },
            )
            ToolbarDivider()
            FormatTextButton(
                label = stringResource(R.string.format_h1_symbol),
                description = stringResource(R.string.heading_1),
                active = isHeadingActive(state, 1),
                onClick = { onFormat { toggleHeading(state, 1) } },
            )
            FormatTextButton(
                label = stringResource(R.string.format_h2_symbol),
                description = stringResource(R.string.heading_2),
                active = isHeadingActive(state, 2),
                onClick = { onFormat { toggleHeading(state, 2) } },
            )
            ToolbarDivider()
            FormatTextButton(
                label = stringResource(R.string.format_bullet_symbol),
                description = stringResource(R.string.bullet_list),
                active = isPrefixActive(state, PrefixKind.BULLET),
                onClick = { onFormat { togglePrefix(state, PrefixKind.BULLET) } },
            )
            FormatTextButton(
                label = stringResource(R.string.format_number_symbol),
                description = stringResource(R.string.numbered_list),
                active = isPrefixActive(state, PrefixKind.NUMBER),
                onClick = { onFormat { togglePrefix(state, PrefixKind.NUMBER) } },
            )
            FormatIconButton(
                iconRes = R.drawable.ic_checklist,
                description = stringResource(R.string.checklist),
                active = isPrefixActive(state, PrefixKind.CHECK),
                onClick = { onFormat { togglePrefix(state, PrefixKind.CHECK) } },
            )
            FormatTextButton(
                label = stringResource(R.string.format_quote_symbol),
                description = stringResource(R.string.quote),
                active = isPrefixActive(state, PrefixKind.QUOTE),
                onClick = { onFormat { togglePrefix(state, PrefixKind.QUOTE) } },
            )
            ToolbarDivider()
            IconButton(onClick = onHideKeyboard) {
                Icon(
                    painter = painterResource(R.drawable.ic_keyboard_hide),
                    contentDescription = stringResource(R.string.hide_keyboard),
                )
            }
        }
    }
}

@Composable
private fun ToolbarDivider() {
    VerticalDivider(
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .heightIn(min = 24.dp, max = 24.dp),
        color = MaterialTheme.colorScheme.outlineVariant,
    )
}

@Composable
private fun FormatTextButton(
    label: String,
    description: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(
                if (active) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    Color.Transparent
                },
            )
            .selectable(
                selected = active,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (active) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.clearAndSetSemantics {
                contentDescription = description
            },
        )
    }
}

@Composable
private fun FormatIconButton(
    iconRes: Int,
    description: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(
                if (active) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    Color.Transparent
                },
            )
            .selectable(
                selected = active,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = description,
            tint = if (active) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
    }
}

@Composable
private fun FolderChoiceRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp),
        )
    }
}

@Composable
private fun NoteBodyField(
    state: TextFieldState,
    editable: Boolean,
    textStyle: TextStyle,
    scrollState: ScrollState,
    textLayout: TextLayoutResult?,
    onTextLayout: (TextLayoutResult?) -> Unit,
    onToggleCheck: (Int, Int) -> Unit,
    onTapToEdit: ((Int) -> Unit)?,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val textColor = MaterialTheme.colorScheme.onSurface
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    val primary = MaterialTheme.colorScheme.primary
    val input = remember { listContinuationTransformation() }
    val output = remember { checkboxOutputTransformation() }

    BasicTextField(
        state = state,
        modifier = modifier
            .drawWithContent {
                drawContent()
                textLayout?.let { layout ->
                    drawCheckboxes(
                        layout = layout,
                        text = state.text,
                        scrollOffset = scrollState.value,
                        textColor = textColor,
                        mutedColor = mutedColor,
                        containerColor = containerColor,
                    )
                }
            }
            .pointerInput(textLayout) {
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial,
                    )
                    val layout = textLayout ?: return@awaitEachGesture
                    val offset = layout.getOffsetForPosition(
                        Offset(
                            down.position.x,
                            down.position.y + scrollState.value,
                        ),
                    )
                    val line = checkboxPrefixAt(state, offset)
                    if (line != null) {
                        val lineIndex = layout.getLineForOffset(line.first)
                        val rtl = layout.layoutInput.layoutDirection == LayoutDirection.Rtl
                        val anchor = if (rtl) {
                            layout.getLineRight(lineIndex)
                        } else {
                            layout.getLineLeft(lineIndex)
                        }
                        val contentY = down.position.y + scrollState.value
                        val inBox = (if (rtl) {
                            down.position.x >= anchor - 30.dp.toPx() &&
                                down.position.x <= anchor + 4.dp.toPx()
                        } else {
                            down.position.x >= anchor - 4.dp.toPx() &&
                                down.position.x <= anchor + 30.dp.toPx()
                        }) &&
                            contentY >= layout.getLineTop(lineIndex) - 4.dp.toPx() &&
                            contentY <= layout.getLineBottom(lineIndex) + 4.dp.toPx()
                        if (inBox) {
                            runCatching { onToggleCheck(line.first, line.second) }
                            down.consume()
                            return@awaitEachGesture
                        }
                    }
                    if (!editable && onTapToEdit != null) {
                        val up = waitForUpOrCancellation(pass = PointerEventPass.Initial)
                            ?: return@awaitEachGesture
                        if (up.uptimeMillis - down.uptimeMillis <
                            viewConfiguration.longPressTimeoutMillis
                        ) {
                            onTapToEdit(offset)
                            up.consume()
                        }
                    }
                }
            },
        readOnly = !editable,
        textStyle = textStyle,
        keyboardOptions = KeyboardOptions.Default,
        lineLimits = TextFieldLineLimits.MultiLine(),
        inputTransformation = input,
        outputTransformation = output,
        onTextLayout = { onTextLayout(it()) },
        scrollState = scrollState,
        cursorBrush = SolidColor(if (editable) primary else Color.Transparent),
        decorator = TextFieldDecorator { inner ->
            Box {
                if (state.text.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = textStyle,
                        color = mutedColor,
                    )
                }
                inner()
            }
        },
    )
}

private fun DrawScope.drawCheckboxes(
    layout: TextLayoutResult,
    text: CharSequence,
    scrollOffset: Int,
    textColor: Color,
    mutedColor: Color,
    containerColor: Color,
) {
    clipRect(0f, 0f, size.width, size.height) {
        for (line in 0 until layout.lineCount) {
            val start = layout.getLineStart(line)
            if (start >= text.length) continue
            val checked = text[start] == '☑'
            val hasSpace = start + 1 < text.length && text[start + 1] == ' '
            if ((text[start] != '☐' && !checked) || !hasSpace) continue

            val lineTop = layout.getLineTop(line) - scrollOffset
            val lineHeight = layout.getLineBottom(line) - layout.getLineTop(line)
            val boxSize = minOf(17.dp.toPx(), lineHeight - 3.dp.toPx())
                .coerceAtLeast(13.dp.toPx())
            val top = lineTop + (lineHeight - boxSize) / 2f
            val rtl = layoutDirection == LayoutDirection.Rtl
            val anchor = if (rtl) {
                layout.getLineRight(line)
            } else {
                layout.getLineLeft(line)
            }
            val left = if (rtl) anchor - boxSize - 1.dp.toPx() else anchor + 1.dp.toPx()
            val corner = CornerRadius(3.dp.toPx())

            if (checked) {
                drawRoundRect(
                    color = textColor,
                    topLeft = Offset(left, top),
                    size = Size(boxSize, boxSize),
                    cornerRadius = corner,
                )
                val check = Path().apply {
                    moveTo(left + boxSize * 0.22f, top + boxSize * 0.54f)
                    lineTo(left + boxSize * 0.43f, top + boxSize * 0.73f)
                    lineTo(left + boxSize * 0.80f, top + boxSize * 0.31f)
                }
                drawPath(
                    path = check,
                    color = containerColor,
                    style = Stroke(
                        width = 1.9.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            } else {
                drawRoundRect(
                    color = mutedColor,
                    topLeft = Offset(left, top),
                    size = Size(boxSize, boxSize),
                    cornerRadius = corner,
                    style = Stroke(1.35.dp.toPx()),
                )
            }
        }
    }
}

@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class,
)

package com.materialapps.notes.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Paint
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.materialapps.notes.NoteContentTheme
import com.materialapps.notes.R
import com.materialapps.notes.data.AttachmentStore
import com.materialapps.notes.model.Note
import com.materialapps.notes.notePageColor
import com.materialapps.notes.notePalette
import com.materialapps.notes.noteSeedColor
import com.materialapps.notes.noteSeedString
import com.materialapps.notes.notesCardColor
import com.materialapps.notes.notesPageColor
import com.materialapps.notes.notesSheetColor
import com.materialapps.notes.sheetTop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.DateFormat
import java.util.Date
import java.util.UUID

@Composable
fun EditorScreen(
    viewModel: NotesViewModel,
    noteId: String?,
    onClose: () -> Unit,
    onShowAction: (message: String, actionLabel: String, action: () -> Unit) -> Unit,
    onShowMessage: (String) -> Unit,
    onGoHome: () -> Unit,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    if (!viewModel.loaded) {
        Box(Modifier.fillMaxSize())
        return
    }

    val existing = noteId?.let(viewModel::noteById)
    if (noteId != null && existing == null) {
        LaunchedEffect(noteId) { onClose() }
        return
    }
    val isArchived = existing?.archived == true

    val generatedId = rememberSaveable { UUID.randomUUID().toString() }
    val id = noteId ?: generatedId
    val createdAt = rememberSaveable(id) {
        existing?.createdAt ?: System.currentTimeMillis()
    }
    val order = rememberSaveable(id) { existing?.order ?: viewModel.nextNoteOrder() }
    var title by rememberSaveable(id) { mutableStateOf(existing?.title.orEmpty()) }
    var labelIdsText by rememberSaveable(id) {
        mutableStateOf((existing?.labelIds ?: viewModel.newNoteLabelIds).joinToString(","))
    }
    var labelDatesText by rememberSaveable(id) {
        mutableStateOf(
            existing?.labelDates.orEmpty().entries
                .joinToString(",") { "${it.key}=${it.value}" },
        )
    }
    val labelIds = remember(labelIdsText) {
        labelIdsText.split(',').map { it.trim() }.filter { it.isNotEmpty() }
    }
    fun parseLabelDates(): Map<String, Long> = labelDatesText.split(',').mapNotNull { entry ->
        val parts = entry.split('=', limit = 2)
        val id = parts.getOrNull(0)?.trim().orEmpty()
        val ts = parts.getOrNull(1)?.trim()?.toLongOrNull()
        if (id.isNotEmpty() && ts != null) id to ts else null
    }.toMap()
    fun setLabels(ids: List<String>) {
        val oldIds = labelIds
        val dates = parseLabelDates().filterKeys { it in ids }.toMutableMap()
        val now = System.currentTimeMillis()
        ids.filterNot { it in oldIds }.forEach { dates[it] = now }
        labelIdsText = ids.distinct().joinToString(",")
        labelDatesText = dates.entries.joinToString(",") { "${it.key}=${it.value}" }
    }
    var tint by rememberSaveable(id) { mutableStateOf(existing?.tint.orEmpty()) }
    var pinned by rememberSaveable(id) { mutableStateOf(existing?.pinned == true) }
    val body = rememberSaveable(id, saver = RichTextStateSaver) {
        createRichTextState(
            existing?.body.orEmpty(),
            existing?.spans.orEmpty(),
        )
    }
    var saved by rememberSaveable(id) { mutableStateOf(existing != null) }
    var dirty by rememberSaveable(id) { mutableStateOf(false) }
    var deleted by remember { mutableStateOf(false) }
    var showLabelPicker by remember { mutableStateOf(false) }
    var showInfo by remember { mutableStateOf(false) }
    var showImageSheet by remember { mutableStateOf(false) }
    var showColorSheet by remember { mutableStateOf(false) }
    var fullImage by remember { mutableStateOf<Int?>(null) }
    var cameraFile by remember { mutableStateOf<File?>(null) }
    val images = remember(id) {
        mutableStateListOf<String>().apply { addAll(existing?.images.orEmpty()) }
    }
    var showFormatting by rememberSaveable { mutableStateOf(false) }
    var isWriting by rememberSaveable(id) { mutableStateOf(existing == null) }
    var revision by remember { mutableIntStateOf(0) }
    var inlineOverrides by remember(id) { mutableStateOf(InlineOverrides()) }
    var pendingHeading by remember(id) { mutableIntStateOf(-1) }
    var lastBody by rememberSaveable(id) { mutableStateOf(body.text.toString()) }
    var wordCount by remember { mutableIntStateOf(countWords(body.text)) }
    var characterCount by remember { mutableIntStateOf(body.text.length) }
    var textLayout by remember { mutableStateOf<TextLayoutResult?>(null) }
    var showFind by rememberSaveable(id) { mutableStateOf(false) }
    var findQuery by rememberSaveable(id) { mutableStateOf("") }
    var findIndex by rememberSaveable(id) { mutableIntStateOf(0) }
    val findFocus = remember { FocusRequester() }
    var bodyTopInRoot by remember { mutableFloatStateOf(0f) }
    var panelOpen by remember { mutableStateOf(false) }
    // Kept composed while the panel collapses so the exit morph has content to fade.
    var panelPresent by remember { mutableStateOf(false) }
    // Card bounds in root coordinates, measured once per layout and used as the morph origin.
    var topCardBounds by remember { mutableStateOf<Rect?>(null) }
    // Final panel bounds in root coordinates, measured once laid out at its resting position.
    var panelBounds by remember { mutableStateOf<Rect?>(null) }
    val panelMorph = remember { Animatable(0f) }
    val panelAlpha = remember { Animatable(0f) }
    val scrimFade = remember { Animatable(0f) }
    val contentFade = remember { Animatable(0f) }
    val motionScheme = MaterialTheme.motionScheme
    val spatialSpec = motionScheme.defaultSpatialSpec<Float>()
    val effectsSpec = motionScheme.fastEffectsSpec<Float>()

    LaunchedEffect(panelOpen) {
        if (panelOpen) {
            panelPresent = true
            panelAlpha.snapTo(1f)
            coroutineScope {
                launch {
                    scrimFade.animateTo(1f, effectsSpec)
                }
                launch {
                    // Hold the content invisible until the panel is mostly open, then fade with
                    // the fast effects spring. Cancelled with this effect if the panel closes early.
                    snapshotFlow { panelMorph.value }.first { it >= 0.6f }
                    contentFade.animateTo(1f, effectsSpec)
                }
                // Reversing mid-flight retargets the spatial spring from its current value.
                panelMorph.animateTo(1f, spatialSpec)
            }
        } else if (panelPresent) {
            coroutineScope {
                launch {
                    contentFade.animateTo(0f, effectsSpec)
                }
                launch {
                    panelAlpha.animateTo(0f, effectsSpec)
                }
                launch {
                    scrimFade.animateTo(0f, effectsSpec)
                }
                panelMorph.animateTo(0f, spatialSpec)
            }
            panelPresent = false
        }
    }

    val bodyFocus = remember { FocusRequester() }
    val bodyScroll = rememberScrollState()
    val contentScroll = rememberScrollState()

    val deletedMessage = stringResource(R.string.note_deleted)
    val featureUnavailable = stringResource(R.string.feature_unavailable)
    val imageFailed = stringResource(R.string.image_failed)
    val undoLabel = stringResource(R.string.undo_action)
    val wordLabel = pluralStringResource(R.plurals.word_count, wordCount, wordCount)
    val characterLabel = pluralStringResource(
        R.plurals.character_count,
        characterCount,
        characterCount,
    )
    val labelNames = viewModel.labelNames(labelIds)
    val folderLabel = if (labelNames.isNotEmpty()) {
        stringResource(R.string.folder_label, labelNames.joinToString(", "))
    } else {
        stringResource(R.string.not_in_folder)
    }
    val status = when {
        !saved -> stringResource(R.string.draft)
        dirty -> stringResource(R.string.unsaved)
        else -> stringResource(R.string.saved)
    }

    fun markChanged() {
        dirty = true
        revision++
    }

    fun currentSnapshot(archived: Boolean = isArchived): Note = Note(
        id = id,
        title = title.trim(),
        body = body.text.toString(),
        createdAt = createdAt,
        updatedAt = System.currentTimeMillis(),
        spans = serializeSpans(body),
        labelIds = labelIds,
        labelDates = parseLabelDates().filterKeys { it in labelIds },
        tint = tint,
        images = images.toList(),
        archived = archived,
        archivedAt = if (!archived) {
            0L
        } else {
            existing?.archivedAt?.takeIf { isArchived && it > 0 }
                ?: System.currentTimeMillis()
        },
        pinned = pinned,
        order = order,
    )

    fun save(): Boolean {
        if (deleted) return false
        val snapshot = currentSnapshot()
        if (!saved &&
            snapshot.title.isEmpty() &&
            snapshot.body.isBlank() &&
            images.isEmpty()
        ) {
            return false
        }
        val current = viewModel.noteById(id)
        if (current != null &&
            current.title == snapshot.title &&
            current.body == snapshot.body &&
            current.spans == snapshot.spans &&
            current.labelIds == labelIds &&
            current.labelDates == snapshot.labelDates &&
            current.tint == tint &&
            current.images == images.toList() &&
            current.archived == snapshot.archived &&
            current.archivedAt == snapshot.archivedAt &&
            current.pinned == snapshot.pinned
        ) {
            saved = true
            dirty = false
            return true
        }
        viewModel.saveNote(snapshot)
        saved = true
        dirty = false
        return true
    }

    fun setArchived(archived: Boolean) {
        val snapshot = currentSnapshot(archived = archived)
        // Prevent the editor from auto-saving its old archive state while the route closes.
        deleted = true
        viewModel.saveNote(snapshot)
        keyboard?.hide()
        focusManager.clearFocus()
        onClose()
    }

    fun duplicateNote() {
        val snapshot = currentSnapshot()
        save()
        viewModel.duplicateNote(snapshot) { _ ->
            keyboard?.hide()
            focusManager.clearFocus()
            onGoHome()
        }
    }

    fun removeImage(path: String) {
        images.remove(path)
        scope.launch {
            withContext(Dispatchers.IO) {
                AttachmentStore.delete(context, path)
            }
        }
        markChanged()
        save()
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
            labelIds = labelIds,
            tint = tint,
            images = images.toList(),
            archived = isArchived,
            pinned = pinned,
            order = order,
        )
        val wasSaved = saved
        deleted = true
        viewModel.deleteNote(id)
        // Move photos to a cache trash during the undo window. The trash is cleared
        // on the next launch, or restored if the user taps Undo.
        AttachmentStore.trashNote(context, id)
        keyboard?.hide()
        focusManager.clearFocus()
        onClose()
        if (wasSaved) {
            onShowAction(deletedMessage, undoLabel) {
                AttachmentStore.restoreNote(context, id)
                viewModel.saveNote(snapshot)
            }
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(20),
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) {
                    uris.mapNotNull { uri ->
                        AttachmentStore.saveFromUri(context, id, uri)
                    }
                }
                if (saved.isNotEmpty()) {
                    // Selection order is preserved, with the new group placed on top.
                    images.addAll(0, saved)
                    markChanged()
                    save()
                    contentScroll.animateScrollTo(0)
                }
                if (saved.size != uris.size) {
                    onShowMessage(imageFailed)
                }
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture(),
    ) { success ->
        val source = cameraFile
        cameraFile = null
        if (success && source != null) {
            scope.launch {
                val path = withContext(Dispatchers.IO) {
                    try {
                        AttachmentStore.saveFromFile(context, id, source)
                    } finally {
                        source.delete()
                    }
                }
                if (path != null) {
                    images.add(0, path)
                    markChanged()
                    save()
                    contentScroll.animateScrollTo(0)
                } else {
                    onShowMessage(imageFailed)
                }
            }
        } else {
            source?.delete()
        }
    }

    fun launchCamera() {
        try {
            val dir = File(context.cacheDir, "camera").apply { mkdirs() }
            val file = File(dir, "${UUID.randomUUID()}.jpg").apply { createNewFile() }
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            cameraFile = file
            cameraLauncher.launch(uri)
        } catch (_: Exception) {
            cameraFile?.delete()
            cameraFile = null
            onShowMessage(imageFailed)
        }
    }

    fun applyFormat(action: () -> Unit) {
        action()
        markChanged()
        bodyFocus.requestFocus()
    }

    BackHandler {
        if (panelOpen || panelPresent) {
            panelOpen = false
        } else {
            close()
        }
    }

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

    LaunchedEffect(showFind) {
        if (showFind) {
            findFocus.requestFocus()
        } else {
            focusManager.clearFocus()
            keyboard?.hide()
        }
    }

    LaunchedEffect(id) {
        if (existing == null && !saved) {
            bodyFocus.requestFocus()
            keyboard?.show()
        }
    }

    val lastText = remember { mutableStateOf(body.text.toString()) }
    val lastNewlines = remember { mutableIntStateOf(lastText.value.count { it == '\n' }) }
    LaunchedEffect(body) {
        snapshotFlow { body.selection to body.text.toString() }.collect { (selection, text) ->
            if (text == lastText.value) {
                // Cursor/selection move, not typing.
                inlineOverrides = InlineOverrides()
                if (selection.collapsed) pendingHeading = -1
            } else {
                val newlines = text.count { it == '\n' }
                if (newlines > lastNewlines.value) pendingHeading = -1
                lastNewlines.value = newlines
            }
            lastText.value = text
        }
    }

    LaunchedEffect(body.text, body.selection, pendingHeading) {
        if (pendingHeading >= 0) {
            val line = currentLineBounds(body)
            if (line.start < line.end) {
                setHeadingOnCurrentLine(body, pendingHeading)
                pendingHeading = -1
            }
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
        characterCount = value.length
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
        val valid = labelIds.filter { id -> viewModel.folders.any { it.id == id } }
        if (valid != labelIds) {
            setLabels(valid)
            markChanged()
        }
    }

    val notePage = notePageColor(tint)
    val palette = notePalette(tint, page = true)
    val bodyStyle = MaterialTheme.typography.bodyLarge.copy(
        fontSize = viewModel.textSizeSp.sp,
        lineHeight = (viewModel.textSizeSp + 6).sp,
        color = palette.content,
    )
    val inlineOverridesState = rememberUpdatedState(inlineOverrides)

    val findText = body.text.toString()
    val findMatches = remember(findText, findQuery) {
        val query = findQuery
        if (query.isEmpty()) {
            emptyList()
        } else {
            buildList {
                var i = findText.indexOf(query, 0, ignoreCase = true)
                while (i >= 0) {
                    add(TextRange(i, i + query.length))
                    i = findText.indexOf(query, i + 1, ignoreCase = true)
                }
            }
        }
    }
    val activeMatch = findMatches.getOrNull(findIndex)
    LaunchedEffect(findMatches) {
        if (findIndex > findMatches.lastIndex) findIndex = 0
    }

    val density = LocalDensity.current
    val revealOffset = with(density) { 160.dp.toPx() }
    LaunchedEffect(showFind, activeMatch, textLayout) {
        val match = activeMatch
        val layout = textLayout
        if (showFind && match != null && layout != null) {
            val boxTop = runCatching { layout.getBoundingBox(match.min).top }
                .getOrDefault(0f)
            val target = contentScroll.value + bodyTopInRoot + boxTop - revealOffset
            contentScroll.animateScrollTo(
                target.toInt().coerceIn(0, contentScroll.maxValue),
            )
        }
    }

    NoteContentTheme(tint) {
    Box(Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            containerColor = notePage,
            topBar = {
            Column {
            EditorTopRow(
                isWriting = isWriting,
                canUndo = body.undoState.canUndo,
                canRedo = body.undoState.canRedo,
                contentColor = palette.content,
                pinned = pinned,
                onBack = { close() },
                onUndo = {
                    body.undoState.undo()
                    markChanged()
                },
                onRedo = {
                    body.undoState.redo()
                    markChanged()
                },
                onDone = {
                    save()
                    keyboard?.hide()
                    focusManager.clearFocus()
                    isWriting = false
                    panelOpen = false
                },
                onPin = {
                    pinned = !pinned
                    markChanged()
                    save()
                },
                onLabel = { showLabelPicker = true },
                onMore = {
                    keyboard?.hide()
                    panelOpen = true
                },
                onOrigin = { bounds ->
                    if (bounds != topCardBounds) topCardBounds = bounds
                },
            )
            if (showFind) {
                FindInNoteBar(
                    query = findQuery,
                    onQueryChange = {
                        findQuery = it
                        findIndex = 0
                    },
                    index = findIndex,
                    count = findMatches.size,
                    focus = findFocus,
                    onNext = {
                        if (findMatches.isNotEmpty()) {
                            findIndex = (findIndex + 1) % findMatches.size
                        }
                    },
                    onPrevious = {
                        if (findMatches.isNotEmpty()) {
                            findIndex = (findIndex - 1 + findMatches.size) %
                                findMatches.size
                        }
                    },
                    onClose = {
                        showFind = false
                        findQuery = ""
                        findIndex = 0
                    },
                )
            }
            }
        },
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                LaunchedEffect(isWriting) {
                    if (!isWriting) showFormatting = false
                }
                AnimatedVisibility(visible = showFormatting && isWriting) {
                    EditorToolbar(
                        state = body,
                        inlineOverrides = inlineOverrides,
                        pendingHeading = pendingHeading,
                        onFormat = { applyFormat(it) },
                        onInlineToggle = { kind ->
                            val style = styleFor(kind)
                            if (body.selection.collapsed) {
                                val active = inlineOverrides.value(kind)
                                    ?: isInlineStyleActive(body, style)
                                inlineOverrides = inlineOverrides.with(kind, !active)
                                bodyFocus.requestFocus()
                            } else {
                                toggleInlineStyle(body, style)
                                markChanged()
                                inlineOverrides = InlineOverrides()
                                bodyFocus.requestFocus()
                            }
                        },
                        onHeading = { level ->
                            val line = currentLineBounds(body)
                            if (body.selection.collapsed && line.start == line.end) {
                                pendingHeading = if (pendingHeading == level) 0 else level
                                clearHeadingAtCursor(body)
                                bodyFocus.requestFocus()
                            } else {
                                applyFormat { toggleHeading(body, level) }
                                pendingHeading = -1
                            }
                        },
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    EditorCircleButton(
                        iconRes = R.drawable.ic_photo_camera,
                        description = stringResource(R.string.add_image),
                        onClick = {
                            if (!isWriting) {
                                isWriting = true
                                placeCursorAt(body, body.text.length)
                                bodyFocus.requestFocus()
                            }
                            showImageSheet = true
                        },
                    )
                    EditorCircleButton(
                        iconRes = R.drawable.ic_palette,
                        description = stringResource(R.string.note_theme),
                        onClick = { showColorSheet = true },
                    )
                    val formatting = stringResource(R.string.formatting)
                    Surface(
                        onClick = {
                            if (!isWriting) {
                                isWriting = true
                                placeCursorAt(body, body.text.length)
                                bodyFocus.requestFocus()
                                showFormatting = true
                            } else {
                                showFormatting = !showFormatting
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .semantics { contentDescription = formatting },
                        shape = CircleShape,
                        color = if (showFormatting) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        contentColor = if (showFormatting) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_text_format),
                                contentDescription = formatting,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                }
            }
        },
    ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .background(notePage),
            ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(contentScroll)
                    .padding(start = 20.dp, end = 20.dp, top = 24.dp),
            ) {
                if (images.isNotEmpty()) {
                    NotePhotoCollage(
                        context = context,
                        images = images,
                        onOpen = { path ->
                            val index = images.indexOf(path)
                            if (index >= 0) fullImage = index
                        },
                    )
                    Spacer(Modifier.height(20.dp))
                }

                if (labelNames.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        labelNames.forEach { name ->
                            Surface(
                                onClick = { showLabelPicker = true },
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ) {
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(
                                        horizontal = 10.dp,
                                        vertical = 4.dp,
                                    ),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                BasicTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        markChanged()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { if (it.isFocused) isWriting = true },
                    textStyle = MaterialTheme.typography.headlineMedium.copy(
                        color = palette.content,
                    ),
                    cursorBrush = SolidColor(palette.content),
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
                                    color = palette.muted,
                                )
                            }
                            inner()
                        }
                    },
                )

                Spacer(Modifier.height(20.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth(),
                ) {
                    NoteBodyField(
                        state = body,
                        overrides = inlineOverridesState,
                        textStyle = bodyStyle,
                        scrollState = bodyScroll,
                        textLayout = textLayout,
                        highlight = if (showFind) activeMatch else null,
                        highlightColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.30f),
                        onTextLayout = { textLayout = it },
                        onToggleCheck = { start, end ->
                            toggleCheckAt(body, start, end)
                            markChanged()
                        },
                        onEditRequest = {
                            if (!isWriting) isWriting = true
                            bodyFocus.requestFocus()
                        },
                        placeholder = stringResource(R.string.editor_title),
                        textColor = palette.content,
                        mutedColor = palette.muted,
                        containerColor = palette.container,
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(bodyFocus)
                            .onGloballyPositioned { bodyTopInRoot = it.boundsInRoot().top }
                            .onFocusChanged { if (it.isFocused) isWriting = true },
                    )
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (panelPresent) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = scrimFade.value }
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f))
                .clickable(
                    enabled = panelOpen,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { panelOpen = false },
        )
    }

    if (panelPresent) {
        NoteActionsPanel(
            progress = { panelMorph.value },
            contentFade = { contentFade.value },
            panelAlpha = { panelAlpha.value },
            interactive = panelOpen,
            isArchived = isArchived,
            origin = topCardBounds,
            bounds = panelBounds,
            onBounds = { if (it != panelBounds) panelBounds = it },
            onPin = {
                pinned = !pinned
                markChanged()
                save()
                panelOpen = false
            },
            pinned = pinned,
            onLabel = {
                panelOpen = false
                showLabelPicker = true
            },
            onFind = {
                panelOpen = false
                showFind = true
            },
            onCopy = {
                panelOpen = false
                duplicateNote()
            },
            onArchive = {
                panelOpen = false
                setArchived(!isArchived)
            },
            onDelete = {
                panelOpen = false
                deleteNoteNow()
            },
            onInfo = {
                panelOpen = false
                showInfo = true
            },
        )
    }
}

    if (showInfo) {
        val editedAt = viewModel.noteById(id)?.updatedAt ?: createdAt
        val dateFormat = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
        val createdDate = dateFormat.format(Date(createdAt))
        val editedDate = dateFormat.format(Date(editedAt))
        ModalBottomSheet(
            onDismissRequest = { showInfo = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = MaterialTheme.shapes.sheetTop,
            dragHandle = null,
            containerColor = notesSheetColor(),
        ) {
            Text(
                text = stringResource(R.string.note_info),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(
                    start = 24.dp,
                    end = 24.dp,
                    top = 24.dp,
                    bottom = 8.dp,
                ),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = folderLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(R.string.created_label, createdDate),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.edited_label, editedDate),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.editor_meta, status, wordLabel),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = characterLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (showLabelPicker) {
        LabelPickerDialog(
            selected = labelIds,
            labels = viewModel.folders,
            onToggle = { id ->
                val next = if (id in labelIds) labelIds - id else labelIds + id
                setLabels(next)
                markChanged()
            },
            onCreate = { name ->
                viewModel.createFolder(name)?.let { folder ->
                    setLabels(labelIds + folder.id)
                    markChanged()
                    true
                } ?: false
            },
            onDismiss = { showLabelPicker = false },
        )
    }

    if (showImageSheet) {
        ModalBottomSheet(
            onDismissRequest = { showImageSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = MaterialTheme.shapes.sheetTop,
            dragHandle = null,
            containerColor = notesSheetColor(),
        ) {
            Text(
                text = stringResource(R.string.add_image),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(
                    start = 24.dp,
                    end = 24.dp,
                    top = 24.dp,
                    bottom = 8.dp,
                ),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 8.dp),
            ) {
                AddActionRow(
                    iconRes = R.drawable.ic_photo_camera,
                    label = stringResource(R.string.take_photo),
                    onClick = {
                        showImageSheet = false
                        launchCamera()
                    },
                )
                AddActionRow(
                    iconRes = R.drawable.ic_photo_library,
                    label = stringResource(R.string.choose_from_gallery),
                    onClick = {
                        showImageSheet = false
                        galleryLauncher.launch(
                            PickVisualMediaRequest(
                                ActivityResultContracts.PickVisualMedia.ImageOnly,
                            ),
                        )
                    },
                )
            }
        }
    }

    fullImage?.let { index ->
        if (index in images.indices) {
            FullImageViewer(
                context = context,
                images = images,
                initialIndex = index,
                onDelete = { page ->
                    val path = images.getOrNull(page)
                    if (path != null) {
                        removeImage(path)
                        val remaining = images.size - 1
                        fullImage = if (remaining <= 0) {
                            null
                        } else {
                            page.coerceAtMost(remaining - 1)
                        }
                    }
                },
                onDismiss = { fullImage = null },
            )
        }
    }

    if (showColorSheet) {
        ThemeColorSheet(
            title = stringResource(R.string.note_theme),
            subtitle = null,
            selected = noteSeedColor(tint),
            defaultSelected = noteSeedColor(tint) == null,
            defaultLabel = stringResource(R.string.color_none),
            onSelect = { color ->
                tint = noteSeedString(color)
                markChanged()
                showColorSheet = false
            },
            onDefault = {
                tint = ""
                markChanged()
                showColorSheet = false
            },
            onDismiss = { showColorSheet = false },
        )
    }
    }
}

@Composable
private fun AddActionRow(
    iconRes: Int,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            modifier = Modifier.size(24.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.size(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun NotePhotoCollage(
    context: Context,
    images: List<String>,
    onOpen: (String) -> Unit,
) {
    if (images.isEmpty()) return
    val paths = images.toList()
    val aspects by produceState<Map<String, Float>>(emptyMap(), paths) {
        value = withContext(Dispatchers.IO) {
            paths.associateWith { AttachmentStore.aspect(context, it) ?: 1f }
        }
    }
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val gap = 4.dp
        val fullWidth = maxWidth
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            var start = 0
            balancedRowSizes(paths.size).forEach { count ->
                val row = paths.subList(start, start + count)
                start += count
                val totalAspect = row.sumOf { (aspects[it] ?: 1f).toDouble() }.toFloat()
                val usable = fullWidth - gap * (count - 1)
                val height = usable / totalAspect
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { path ->
                        val ratio = (aspects[path] ?: 1f) / totalAspect
                        CollageTile(
                            context = context,
                            path = path,
                            onOpen = onOpen,
                            modifier = Modifier
                                .width(usable * ratio)
                                .height(height),
                        )
                    }
                }
            }
        }
    }
}

/** Splits [count] images into rows of at most 3, as evenly as possible (4 -> 2+2, 7 -> 3+2+2). */
private fun balancedRowSizes(count: Int): List<Int> {
    if (count <= 0) return emptyList()
    val rows = (count + 2) / 3
    val base = count / rows
    val extra = count % rows
    return List(rows) { index -> base + if (index < extra) 1 else 0 }
}

@Composable
private fun CollageTile(
    context: Context,
    path: String,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(12.dp)
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = path) {
        value = withContext(Dispatchers.IO) {
            AttachmentStore.load(context, path, 768)
        }
    }
    Box(
        modifier = modifier
            .clip(shape)
            .clickable { onOpen(path) },
    ) {
        val image = bitmap
        if (image != null) {
            Image(
                bitmap = image.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            )
        }
    }
}

@Composable
private fun FullImageViewer(
    context: Context,
    images: List<String>,
    initialIndex: Int,
    onDelete: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val pagerState = rememberPagerState(
        initialPage = initialIndex,
        pageCount = { images.size },
    )
    var scale by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var confirmDelete by remember { mutableStateOf(false) }
    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        val next = (scale * zoomChange).coerceIn(1f, 5f)
        scale = next
        pan = if (next <= 1f) Offset.Zero else pan + panChange
    }
    LaunchedEffect(images.size) {
        if (images.isNotEmpty() && pagerState.currentPage > images.lastIndex) {
            pagerState.scrollToPage(images.lastIndex)
        }
    }
    LaunchedEffect(pagerState.currentPage) {
        scale = 1f
        pan = Offset.Zero
    }
    val backLabel = stringResource(R.string.back)
    val deleteLabel = stringResource(R.string.delete)
    val total = images.size
    val current = if (total == 0) 0 else pagerState.currentPage.coerceIn(0, total - 1)
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.96f)),
        ) {
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = scale <= 1.001f,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 72.dp),
            ) { page ->
                val path = images.getOrNull(page) ?: return@HorizontalPager
                val bitmap by produceState<Bitmap?>(initialValue = null, key1 = path) {
                    value = withContext(Dispatchers.IO) {
                        AttachmentStore.load(context, path, 2048)
                    }
                }
                bitmap?.let {
                    Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = pan.x
                                translationY = pan.y
                            }
                            .transformable(
                                state = transformState,
                                canPan = { scale > 1f },
                            )
                            .pointerInput(path) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (scale > 1f) {
                                            scale = 1f
                                            pan = Offset.Zero
                                        } else {
                                            scale = 2.5f
                                        }
                                    },
                                )
                            },
                    )
                }
            }
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = backLabel,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    if (total > 0) {
                        Text(
                            text = "${current + 1} / $total",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = { confirmDelete = true }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_delete),
                            contentDescription = deleteLabel,
                        )
                    }
                }
            }
        }
    }
    if (confirmDelete && current in images.indices) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.remove_image)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDelete(current)
                    },
                ) {
                    Text(
                        text = stringResource(R.string.delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun FindInNoteBar(
    query: String,
    onQueryChange: (String) -> Unit,
    index: Int,
    count: Int,
    focus: FocusRequester,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onClose: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_search),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(8.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focus),
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onNext() }),
                decorationBox = { inner ->
                    Box {
                        if (query.isEmpty()) {
                            Text(
                                text = stringResource(R.string.find_in_page),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                    alpha = 0.6f,
                                ),
                            )
                        }
                        inner()
                    }
                },
            )
            if (query.isNotBlank()) {
                Text(
                    text = if (count == 0) {
                        "0/0"
                    } else {
                        "${index.coerceIn(0, count - 1) + 1}/$count"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = onPrevious,
                enabled = count > 0,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_keyboard_arrow_up),
                    contentDescription = null,
                )
            }
            IconButton(
                onClick = onNext,
                enabled = count > 0,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_keyboard_arrow_down),
                    contentDescription = null,
                )
            }
            IconButton(onClick = onClose) {
                Icon(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = stringResource(R.string.cancel),
                )
            }
        }
    }
}

@Composable
private fun EditorTopRow(
    isWriting: Boolean,
    canUndo: Boolean,
    canRedo: Boolean,
    contentColor: Color,
    pinned: Boolean,
    onBack: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onDone: () -> Unit,
    onPin: () -> Unit,
    onLabel: () -> Unit,
    onMore: () -> Unit,
    onOrigin: (Rect) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                painter = painterResource(R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.back),
                tint = contentColor,
            )
        }
        Spacer(Modifier.weight(1f))
        if (isWriting) {
            EditorPill {
                EditorPillIconButton(
                    iconRes = R.drawable.ic_undo,
                    description = stringResource(R.string.undo),
                    enabled = canUndo,
                    onClick = onUndo,
                )
                EditorPillIconButton(
                    iconRes = R.drawable.ic_redo,
                    description = stringResource(R.string.redo),
                    enabled = canRedo,
                    onClick = onRedo,
                )
            }
            Spacer(Modifier.size(8.dp))
            EditorPill(
                modifier = Modifier.onGloballyPositioned {
                    onOrigin(it.boundsInRoot())
                },
            ) {
                EditorPillIconButton(
                    iconRes = R.drawable.ic_more_vert,
                    description = stringResource(R.string.more_options),
                    onClick = onMore,
                )
            }
            Spacer(Modifier.size(8.dp))
            Surface(
                onClick = onDone,
                modifier = Modifier.size(48.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_check),
                        contentDescription = stringResource(R.string.save),
                    )
                }
            }
        } else {
            EditorPill(
                modifier = Modifier.onGloballyPositioned {
                    onOrigin(it.boundsInRoot())
                },
            ) {
                EditorPillIconButton(
                    iconRes = R.drawable.ic_push_pin,
                    description = stringResource(R.string.pin_note),
                    tint = if (pinned) MaterialTheme.colorScheme.primary else null,
                    onClick = onPin,
                )
                EditorPillIconButton(
                    iconRes = R.drawable.ic_label,
                    description = stringResource(R.string.move_to_folder),
                    onClick = onLabel,
                )
                EditorPillIconButton(
                    iconRes = R.drawable.ic_more_vert,
                    description = stringResource(R.string.more_options),
                    onClick = onMore,
                )
            }
        }
    }
}

@Composable
private fun EditorPill(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            content()
        }
    }
}

@Composable
private fun EditorPillIconButton(
    iconRes: Int,
    description: String,
    enabled: Boolean = true,
    tint: Color? = null,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .alpha(if (enabled) 1f else 0.38f),
        enabled = enabled,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = description,
            modifier = Modifier.size(24.dp),
            tint = tint ?: LocalContentColor.current,
        )
    }
}

@Composable
private fun NoteActionsPanel(
    progress: () -> Float,
    contentFade: () -> Float,
    panelAlpha: () -> Float,
    interactive: Boolean,
    isArchived: Boolean,
    origin: Rect?,
    bounds: Rect?,
    onBounds: (Rect) -> Unit,
    onPin: () -> Unit,
    pinned: Boolean,
    onLabel: () -> Unit,
    onFind: () -> Unit,
    onCopy: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onInfo: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawWithContent {
                val from = origin
                val to = bounds
                if (from == null || to == null) return@drawWithContent
                val fraction = progress().coerceIn(0f, 1f)
                val left = from.left + (to.left - from.left) * fraction
                val top = from.top + (to.top - from.top) * fraction
                val right = from.right + (to.right - from.right) * fraction
                val bottom = from.bottom + (to.bottom - from.bottom) * fraction
                val shadow = 8.dp.toPx()
                val rect = Rect(
                    left = left - shadow,
                    top = top - shadow,
                    right = right + shadow,
                    bottom = bottom + shadow,
                )
                val startRadius = from.height / 2f
                val endRadius = 28.dp.toPx()
                val radius = startRadius + (endRadius - startRadius) * fraction
                clipPath(
                    Path().apply {
                        addRoundRect(RoundRect(rect, CornerRadius(radius)))
                    },
                ) {
                    this@drawWithContent.drawContent()
                }
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        alpha = panelAlpha().coerceIn(0f, 1f)
                    }
                    .onGloballyPositioned { onBounds(it.boundsInRoot()) }
                    // The panel is opaque to taps while open: only the scrim outside it dismisses.
                    // Once closing starts it stops hit-testing so the header pill is reachable.
                    .then(
                        if (interactive) {
                            Modifier.pointerInput(Unit) { detectTapGestures { } }
                        } else {
                            Modifier
                        },
                    ),
                shape = MaterialTheme.shapes.extraLarge,
                color = notesPageColor(),
                shadowElevation = 8.dp,
            ) {
                Column(
                    modifier = Modifier
                        .graphicsLayer { alpha = contentFade().coerceIn(0f, 1f) }
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        NoteActionTile(
                            iconRes = R.drawable.ic_push_pin,
                            label = stringResource(R.string.pin),
                            onClick = onPin,
                            enabled = interactive,
                            tint = if (pinned) MaterialTheme.colorScheme.primary else null,
                            modifier = Modifier.weight(1f),
                        )
                        NoteActionTile(
                            iconRes = R.drawable.ic_label,
                            label = stringResource(R.string.move_to_folder),
                            onClick = onLabel,
                            enabled = interactive,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        NoteActionRow(
                            iconRes = R.drawable.ic_search,
                            label = stringResource(R.string.find_in_page),
                            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                            onClick = onFind,
                            enabled = interactive,
                        )
                        NoteActionRow(
                            iconRes = R.drawable.ic_content_copy,
                            label = stringResource(R.string.make_copy),
                            shape = RoundedCornerShape(0.dp),
                            onClick = onCopy,
                            enabled = interactive,
                        )
                        NoteActionRow(
                            iconRes = R.drawable.ic_archive,
                            label = stringResource(
                                if (isArchived) {
                                    R.string.unarchive_note
                                } else {
                                    R.string.archive_note
                                },
                            ),
                            shape = RoundedCornerShape(0.dp),
                            onClick = onArchive,
                            enabled = interactive,
                        )
                        NoteActionRow(
                            iconRes = R.drawable.ic_delete,
                            label = stringResource(R.string.delete_note),
                            shape = RoundedCornerShape(0.dp),
                            onClick = onDelete,
                            enabled = interactive,
                            destructive = true,
                        )
                        NoteActionRow(
                            iconRes = R.drawable.ic_info,
                            label = stringResource(R.string.note_info),
                            shape = RoundedCornerShape(
                                bottomStart = 16.dp,
                                bottomEnd = 16.dp,
                            ),
                            onClick = onInfo,
                            enabled = interactive,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteActionTile(
    iconRes: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color? = null,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(96.dp),
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        color = notesCardColor(),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(28.dp),
                tint = tint ?: MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun NoteActionRow(
    iconRes: Int,
    label: String,
    shape: Shape,
    onClick: () -> Unit,
    enabled: Boolean = true,
    destructive: Boolean = false,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        color = notesCardColor(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = if (destructive) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            Spacer(Modifier.size(16.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = if (destructive) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
        }
    }
}

@Composable
private fun EditorCircleButton(
    iconRes: Int,
    description: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(48.dp),
        enabled = enabled,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = description,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

private fun inlineActive(
    state: TextFieldState,
    overrides: InlineOverrides,
    kind: InlineKind,
): Boolean = if (state.selection.collapsed) {
    overrides.value(kind) ?: isInlineStyleActive(state, styleFor(kind))
} else {
    isInlineStyleActive(state, styleFor(kind))
}

private fun headingActive(
    state: TextFieldState,
    pendingHeading: Int,
    level: Int,
): Boolean {
    if (state.selection.collapsed) {
        val line = currentLineBounds(state)
        if (line.start == line.end) {
            return if (level == 0) pendingHeading <= 0 else pendingHeading == level
        }
    }
    return isHeadingActive(state, level)
}

@Composable
private fun EditorToolbar(
    state: TextFieldState,
    inlineOverrides: InlineOverrides,
    pendingHeading: Int,
    onFormat: (() -> Unit) -> Unit,
    onInlineToggle: (InlineKind) -> Unit,
    onHeading: (Int) -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FormatGroup(Modifier.weight(3f)) {
                    FormatIconSegment(
                        iconRes = R.drawable.ic_format_h1,
                        description = stringResource(R.string.heading_1),
                        active = headingActive(state, pendingHeading, 1),
                        onClick = { onHeading(1) },
                    )
                    FormatIconSegment(
                        iconRes = R.drawable.ic_format_h2,
                        description = stringResource(R.string.heading_2),
                        active = headingActive(state, pendingHeading, 2),
                        onClick = { onHeading(2) },
                    )
                    FormatIconSegment(
                        iconRes = R.drawable.ic_text_fields,
                        description = stringResource(R.string.body_text),
                        active = headingActive(state, pendingHeading, 0),
                        onClick = { onHeading(0) },
                    )
                }
                FormatGroup(Modifier.weight(1f)) {
                    FormatIconSegment(
                        iconRes = R.drawable.ic_check_box,
                        description = stringResource(R.string.checklist),
                        active = isPrefixActive(state, PrefixKind.CHECK),
                        onClick = { onFormat { togglePrefix(state, PrefixKind.CHECK) } },
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FormatGroup(Modifier.weight(2f)) {
                    FormatIconSegment(
                        iconRes = R.drawable.ic_format_list_numbered,
                        description = stringResource(R.string.numbered_list),
                        active = isPrefixActive(state, PrefixKind.NUMBER),
                        onClick = { onFormat { togglePrefix(state, PrefixKind.NUMBER) } },
                    )
                    FormatIconSegment(
                        iconRes = R.drawable.ic_format_list_bulleted,
                        description = stringResource(R.string.bullet_list),
                        active = isPrefixActive(state, PrefixKind.BULLET),
                        onClick = { onFormat { togglePrefix(state, PrefixKind.BULLET) } },
                    )
                }
                FormatGroup(Modifier.weight(4f)) {
                    FormatIconSegment(
                        iconRes = R.drawable.ic_format_bold,
                        description = stringResource(R.string.bold),
                        active = inlineActive(state, inlineOverrides, InlineKind.BOLD),
                        onClick = { onInlineToggle(InlineKind.BOLD) },
                    )
                    FormatIconSegment(
                        iconRes = R.drawable.ic_format_italic,
                        description = stringResource(R.string.italic),
                        active = inlineActive(state, inlineOverrides, InlineKind.ITALIC),
                        onClick = { onInlineToggle(InlineKind.ITALIC) },
                    )
                    FormatIconSegment(
                        iconRes = R.drawable.ic_format_underline,
                        description = stringResource(R.string.underline),
                        active = inlineActive(state, inlineOverrides, InlineKind.UNDERLINE),
                        onClick = { onInlineToggle(InlineKind.UNDERLINE) },
                    )
                    FormatIconSegment(
                        iconRes = R.drawable.ic_format_strikethrough,
                        description = stringResource(R.string.strikethrough),
                        active = inlineActive(state, inlineOverrides, InlineKind.STRIKE),
                        onClick = { onInlineToggle(InlineKind.STRIKE) },
                    )
                }
            }
        }
    }
}

@Composable
private fun FormatGroup(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp)),
            content = content,
        )
    }
}

@Suppress("UNUSED_PARAMETER")
@Composable
private fun RowScope.FormatSegment(
    active: Boolean,
    description: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .background(
                if (active) {
                    MaterialTheme.colorScheme.primary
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
        content()
    }
}

@Composable
private fun RowScope.FormatIconSegment(
    iconRes: Int,
    description: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    FormatSegment(active = active, description = description, onClick = onClick) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = description,
            modifier = Modifier.size(24.dp),
            tint = if (active) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
    }
}

@Composable
private fun NoteBodyField(
    state: TextFieldState,
    overrides: State<InlineOverrides>,
    textStyle: TextStyle,
    scrollState: ScrollState,
    textLayout: TextLayoutResult?,
    highlight: TextRange?,
    highlightColor: Color,
    onTextLayout: (TextLayoutResult?) -> Unit,
    onToggleCheck: (Int, Int) -> Unit,
    onEditRequest: () -> Unit = {},
    placeholder: String,
    textColor: Color,
    mutedColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
) {
    val currentTextLayout by rememberUpdatedState(textLayout)
    val tapTargetState = remember { mutableStateOf(-1) }
    val tapArmedTextLenState = remember { mutableStateOf(-1) }
    val tapReleasedState = remember { mutableStateOf(false) }
    val tapIntentXState = remember { mutableStateOf(0f) }
    val tapIntentYState = remember { mutableStateOf(0f) }
    val tapIntentGuardEdgeState = remember { mutableStateOf(0f) }
    val tapIntentGuardTopState = remember { mutableStateOf(0f) }
    val tapIntentGuardBottomState = remember { mutableStateOf(0f) }
    val tapIntentTargetState = remember { mutableStateOf(-1) }
    val tapIntentRtlState = remember { mutableStateOf(false) }
    val tapDoubleTapTimeoutState = remember { mutableStateOf(300L) }
    val input = remember { noteInputTransformation(overrides) }
    val output = remember(highlight, highlightColor) {
        checkboxOutputTransformation(highlight, highlightColor)
    }
    LaunchedEffect(state.text, state.selection, tapReleasedState.value) {
        fun intentGuardMatches(): Boolean =
            tapIntentTargetState.value != -1 &&
                tapIntentTargetState.value == tapTargetState.value &&
                (if (tapIntentRtlState.value) {
                    tapIntentXState.value < tapIntentGuardEdgeState.value
                } else {
                    tapIntentXState.value > tapIntentGuardEdgeState.value
                }) &&
                tapIntentYState.value in
                    tapIntentGuardTopState.value..tapIntentGuardBottomState.value
        if (tapTargetState.value != -1) {
            if (state.text.length != tapArmedTextLenState.value) {
                tapTargetState.value = -1
                tapReleasedState.value = false
            } else if (state.selection.collapsed &&
                state.selection.start == tapTargetState.value + 1 &&
                intentGuardMatches()
            ) {
                placeCursorAt(state, tapTargetState.value)
                tapTargetState.value = -1
                tapReleasedState.value = false
            } else if (tapReleasedState.value && state.selection.collapsed &&
                state.selection.start == tapTargetState.value
            ) {
                // Delayed disarm (v6): the arm must outlive BasicTextField's
                // deferred downstream placement to target + 1, which lands
                // only after its double-tap disambiguation window
                // (viewConfiguration.doubleTapTimeoutMillis, captured at arm
                // time) expires. Delay that timeout plus a buffer; a
                // selection change during the delay relaunches this effect
                // and the snap branch above handles it on relaunch.
                delay((tapDoubleTapTimeoutState.value + 250L).coerceIn(400L, 1000L))
                if (state.text.length != tapArmedTextLenState.value) {
                    tapTargetState.value = -1
                    tapReleasedState.value = false
                } else if (state.selection.collapsed &&
                    state.selection.start == tapTargetState.value + 1 &&
                    intentGuardMatches()
                ) {
                    placeCursorAt(state, tapTargetState.value)
                    tapTargetState.value = -1
                    tapReleasedState.value = false
                } else if (state.selection.collapsed &&
                    state.selection.start == tapTargetState.value
                ) {
                    tapTargetState.value = -1
                    tapReleasedState.value = false
                }
            }
        }
        clampPrefixSelection(state)
    }

    BasicTextField(
        state = state,
        modifier = modifier
            .drawWithContent {
                drawContent()
                textLayout?.let { layout ->
                    drawBlockMarkers(
                        layout = layout,
                        text = state.text,
                        scrollOffset = scrollState.value,
                        textColor = textColor,
                        mutedColor = mutedColor,
                        containerColor = containerColor,
                    )
                }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial,
                    )
                    val layout = currentTextLayout ?: return@awaitEachGesture
                    val contentY = down.position.y + scrollState.value
                    val tapLine = layout.getLineForVerticalPosition(contentY)
                    val rtl = layout.layoutInput.layoutDirection == LayoutDirection.Rtl
                    var lineStart = layout.getLineStart(tapLine)
                    var lineEndIncl = layout.getLineEnd(tapLine)
                    var lineEndVisible = layout.getLineEnd(tapLine, visibleEnd = true)
                    var paraFinal = tapLine == layout.lineCount - 1 ||
                        (lineEndIncl > lineStart && lineEndIncl > 0 &&
                            lineEndIncl <= state.text.length &&
                            (state.text[lineEndIncl - 1] == '\n' ||
                                state.text[lineEndIncl - 1] == '\uFEFF')) ||
                        (lineEndIncl < state.text.length && state.text[lineEndIncl] == '\n')
                    var recTarget = lineEndVisible.coerceIn(0, state.text.length)
                    if (recTarget > lineStart && recTarget > 0 &&
                        state.text[recTarget - 1] == '\n'
                    ) {
                        recTarget--
                    }
                    // Gap retarget (v7, extended v9): a tap whose y drifts into the blank
                    // lane (or the top sliver of the next line) after a
                    // paragraph-final list/check item resolves tapLine to
                    // that lane/next line before x is consulted, so the
                    // beyond-end branch below never sees the item line.
                    // Retarget such taps to the previous item line; the
                    // recorder and beyond-end branch then use effectiveLine
                    // values, while defaultOffset and the checkbox branch
                    // keep using the actual tap position/tapLine semantics.
                    // v9 two-step: the tap after the last item can land on
                    // the paragraph line below a blank lane, so prev is
                    // blank (not styled) and the item is prevPrev. Only when
                    // the one-step lookback misses and prev is a blank visual
                    // line, look back to anchor (prevPrev).
                    // Accepted tradeoff: a legit para-line1 far-right tap in
                    // its TOP HALF after blank-after-list will snap to the
                    // item end; lower-half para taps are unaffected (the
                    // yInTwoStepGap guard below).
                    val prev = tapLine - 1
                    var gapBottom = if (lineEndVisible - lineStart <= 1) {
                        layout.getLineBottom(tapLine)
                    } else {
                        layout.getLineTop(tapLine) + 4.dp.toPx()
                    }
                    var gapMatched = false
                    var prevParaFinal = false
                    var anchorParaFinal = false
                    var effectiveLine = tapLine
                    if (prev >= 0) {
                        val prevLineStart = layout.getLineStart(prev)
                        val prevLineEndIncl = layout.getLineEnd(prev)
                        val prevLineEndVisible =
                            layout.getLineEnd(prev, visibleEnd = true)
                        prevParaFinal = prev == layout.lineCount - 1 ||
                            (prevLineEndIncl > prevLineStart && prevLineEndIncl > 0 &&
                                prevLineEndIncl <= state.text.length &&
                                (state.text[prevLineEndIncl - 1] == '\n' ||
                                    state.text[prevLineEndIncl - 1] == '\uFEFF')) ||
                            (prevLineEndIncl < state.text.length &&
                                state.text[prevLineEndIncl] == '\n')
                        val prevTextStart = prevLineStart.coerceIn(0, state.text.length)
                        val prevTextEnd =
                            prevLineEndVisible.coerceIn(prevTextStart, state.text.length)
                        val prevPrefix = splitLinePrefix(
                            state.text.subSequence(prevTextStart, prevTextEnd).toString(),
                        ).first
                        val prevStyledListCheck = prevPrefix.isNotEmpty() && (
                            prevPrefix.first() == '•' ||
                                prevPrefix.first() == '☐' ||
                                prevPrefix.first() == '☑' ||
                                numberOf(prevPrefix) != null
                            )
                        val xBeyondPrev = if (rtl) {
                            down.position.x <= layout.getLineLeft(prev)
                        } else {
                            down.position.x >= layout.getLineRight(prev)
                        }
                        val yInGap = contentY > layout.getLineBottom(prev) &&
                            contentY <= gapBottom
                        gapMatched = prevParaFinal && prevStyledListCheck &&
                            xBeyondPrev && yInGap
                        if (gapMatched) {
                            effectiveLine = prev
                        } else {
                            // Two-step gap lookback (v9): prev must be a
                            // blank visual line whose start equals its
                            // visible end (indices coerced vs text length
                            // as in the guards above); anchor is prevPrev.
                            val prevIsBlank =
                                layout.getLineStart(prev).coerceIn(0, state.text.length) ==
                                    layout.getLineEnd(prev, visibleEnd = true)
                                        .coerceIn(0, state.text.length)
                            val anchor = prev - 1
                            if (prevIsBlank && anchor >= 0) {
                                val anchorLineStart = layout.getLineStart(anchor)
                                val anchorLineEndIncl = layout.getLineEnd(anchor)
                                val anchorLineEndVisible =
                                    layout.getLineEnd(anchor, visibleEnd = true)
                                anchorParaFinal = anchor == layout.lineCount - 1 ||
                                    (anchorLineEndIncl > anchorLineStart &&
                                        anchorLineEndIncl > 0 &&
                                        anchorLineEndIncl <= state.text.length &&
                                        (state.text[anchorLineEndIncl - 1] == '\n' ||
                                            state.text[anchorLineEndIncl - 1] == '\uFEFF')) ||
                                    (anchorLineEndIncl < state.text.length &&
                                        state.text[anchorLineEndIncl] == '\n')
                                val anchorTextStart =
                                    anchorLineStart.coerceIn(0, state.text.length)
                                val anchorTextEnd = anchorLineEndVisible
                                    .coerceIn(anchorTextStart, state.text.length)
                                val anchorPrefix = splitLinePrefix(
                                    state.text.subSequence(anchorTextStart, anchorTextEnd)
                                        .toString(),
                                ).first
                                val anchorStyledListCheck = anchorPrefix.isNotEmpty() && (
                                    anchorPrefix.first() == '•' ||
                                        anchorPrefix.first() == '☐' ||
                                        anchorPrefix.first() == '☑' ||
                                        numberOf(anchorPrefix) != null
                                    )
                                val xBeyondAnchor = if (rtl) {
                                    down.position.x <= layout.getLineLeft(anchor)
                                } else {
                                    down.position.x >= layout.getLineRight(anchor)
                                }
                                val xBeyondTapLine = if (rtl) {
                                    down.position.x < layout.getLineLeft(tapLine)
                                } else {
                                    down.position.x > layout.getLineRight(tapLine)
                                }
                                val twoStepGapBottom = layout.getLineTop(tapLine) + maxOf(
                                    4.dp.toPx(),
                                    0.5f * (layout.getLineBottom(tapLine) -
                                        layout.getLineTop(tapLine)),
                                )
                                val yInTwoStepGap =
                                    contentY > layout.getLineBottom(prev) &&
                                        contentY <= twoStepGapBottom
                                if (anchorParaFinal && anchorStyledListCheck &&
                                    xBeyondAnchor && xBeyondTapLine && yInTwoStepGap
                                ) {
                                    effectiveLine = anchor
                                    gapMatched = true
                                    gapBottom = twoStepGapBottom
                                }
                            }
                        }
                    }
                    if (gapMatched) {
                        lineStart = layout.getLineStart(effectiveLine)
                        lineEndIncl = layout.getLineEnd(effectiveLine)
                        lineEndVisible =
                            layout.getLineEnd(effectiveLine, visibleEnd = true)
                        paraFinal = if (effectiveLine == prev) {
                            prevParaFinal
                        } else {
                            anchorParaFinal
                        }
                        recTarget = lineEndVisible.coerceIn(0, state.text.length)
                        if (recTarget > lineStart && recTarget > 0 &&
                            state.text[recTarget - 1] == '\n'
                        ) {
                            recTarget--
                        }
                    }
                    // Intent recorder (v5): record this down's position/guard
                    // on EVERY new down and clear any stale arm. Consumes
                    // nothing; the checkbox check below runs unchanged.
                    tapIntentXState.value = down.position.x
                    tapIntentYState.value = contentY
                    tapIntentGuardTopState.value =
                        layout.getLineTop(effectiveLine) - 4.dp.toPx()
                    tapIntentGuardBottomState.value = if (gapMatched) {
                        gapBottom
                    } else {
                        layout.getLineBottom(effectiveLine) + 4.dp.toPx()
                    }
                    tapIntentGuardEdgeState.value = if (rtl) {
                        layout.getLineLeft(effectiveLine) + 2.dp.toPx()
                    } else {
                        layout.getLineRight(effectiveLine) - 2.dp.toPx()
                    }
                    tapIntentRtlState.value = rtl
                    tapIntentTargetState.value = if (paraFinal) recTarget else -1
                    tapTargetState.value = -1
                    tapArmedTextLenState.value = -1
                    tapReleasedState.value = false
                    val defaultOffset = layout.getOffsetForPosition(
                        Offset(down.position.x, contentY),
                    )
                    val offset = layout.getOffsetForPosition(
                        Offset(
                            down.position.x,
                            contentY,
                        ),
                    )
                    val line = checkboxPrefixAt(state, offset)
                    if (line != null) {
                        val lineIndex = layout.getLineForOffset(line.first)
                        val anchor = if (rtl) layout.size.width.toFloat() else 0f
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
                    // Observation only (Initial pass): enter edit mode on any
                    // non-checkbox tap without consuming, so glyph taps keep
                    // BasicTextField handling and beyond-end taps below land
                    // with focus already requested.
                    onEditRequest()
                    // Taps at/past the end of a paragraph-final visual line must
                    // land at that line's end. At a U+FEFF style boundary the
                    // default hit test resolves downstream to the next line (see
                    // checkboxOutputTransformation), so place the cursor explicitly
                    // when the default offset jumps past the tapped line's end.
                    // Transformed offsets are 1:1 with the original text, except
                    // that getLineEnd may include the trailing separator, which is
                    // the original '\n' at lineEndIncl - 1 here (the transformed
                    // layout holds U+FEFF instead); indexing state.text is guarded
                    // by the length check below. BasicTextField re-hits the tap
                    // on UP and would overwrite a DOWN-only placement, so after
                    // the DOWN placement, re-place on release in the Final pass,
                    // which runs after the child's Main-pass tap handling.
                    val beyondEnd = if (rtl) {
                        paraFinal && (defaultOffset >= lineEndVisible ||
                            down.position.x < layout.getLineLeft(effectiveLine))
                    } else {
                        paraFinal && (defaultOffset >= lineEndVisible ||
                            down.position.x >= layout.getLineRight(effectiveLine))
                    }
                    if (beyondEnd) {
                        val target = recTarget
                        tapTargetState.value = target
                        tapArmedTextLenState.value = state.text.length
                        tapReleasedState.value = false
                        tapDoubleTapTimeoutState.value = viewConfiguration.doubleTapTimeoutMillis
                        placeCursorAt(state, target)
                        down.consume()
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Final)
                            val released = event.changes.any { !it.pressed && it.previousPressed }
                            if (released) {
                                tapReleasedState.value = true
                                placeCursorAt(state, target)
                            }
                            event.changes.forEach { it.consume() }
                            if (released) return@awaitEachGesture
                        }
                    }
                }
            },
        textStyle = textStyle,
        keyboardOptions = KeyboardOptions.Default,
        lineLimits = TextFieldLineLimits.MultiLine(),
        inputTransformation = input,
        outputTransformation = output,
        onTextLayout = { onTextLayout(it()) },
        scrollState = scrollState,
        cursorBrush = SolidColor(textColor),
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

private fun DrawScope.drawBlockMarkers(
    layout: TextLayoutResult,
    text: CharSequence,
    scrollOffset: Int,
    textColor: Color,
    mutedColor: Color,
    containerColor: Color,
) {
    val rtl = layoutDirection == LayoutDirection.Rtl
    val paint = Paint().apply {
        isAntiAlias = true
        color = textColor.toArgb()
        textSize = 14.sp.toPx()
        textAlign = if (rtl) Paint.Align.RIGHT else Paint.Align.LEFT
    }
    clipRect(0f, 0f, size.width, size.height) {
        var paragraphStart = 0
        while (paragraphStart < text.length) {
            val newline = text.indexOf('\n', paragraphStart)
            val paragraphEnd = if (newline < 0) text.length else newline
            val (prefix, _) = splitLinePrefix(
                text.subSequence(paragraphStart, paragraphEnd).toString(),
            )
            if (prefix.isNotEmpty()) {
                // Draw on the paragraph's first visual line; wrapped continuation lines
                // must not receive a marker of their own.
                val line = layout.getLineForOffset(paragraphStart)
                val lineTop = layout.getLineTop(line) - scrollOffset
                val lineHeight = layout.getLineBottom(line) - layout.getLineTop(line)
                val baseline = layout.getLineBaseline(line) - scrollOffset
                val anchor = if (rtl) size.width else 0f
                val first = prefix.first()
                when {
                    first == '☐' || first == '☑' -> {
                        val checked = first == '☑'
                        val boxSize = minOf(17.dp.toPx(), lineHeight - 3.dp.toPx())
                            .coerceAtLeast(13.dp.toPx())
                        val top = lineTop + (lineHeight - boxSize) / 2f
                        val left = if (rtl) {
                            anchor - boxSize - 1.dp.toPx()
                        } else {
                            anchor + 1.dp.toPx()
                        }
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

                    first == '•' -> {
                        val centerX = if (rtl) {
                            anchor - 7.dp.toPx()
                        } else {
                            anchor + 7.dp.toPx()
                        }
                        drawCircle(
                            color = textColor,
                            radius = 2.2.dp.toPx(),
                            center = Offset(centerX, lineTop + lineHeight / 2f),
                        )
                    }

                    first == '❝' -> drawIntoCanvas { canvas ->
                        canvas.nativeCanvas.drawText(
                            "❝",
                            if (rtl) anchor - 1.dp.toPx() else anchor + 1.dp.toPx(),
                            baseline,
                            paint,
                        )
                    }

                    else -> {
                        val number = numberOf(prefix)
                        if (number != null) {
                            drawIntoCanvas { canvas ->
                                canvas.nativeCanvas.drawText(
                                    "$number.",
                                    if (rtl) anchor - 1.dp.toPx() else anchor + 1.dp.toPx(),
                                    baseline,
                                    paint,
                                )
                            }
                        }
                    }
                }
            }
            if (newline < 0) break
            paragraphStart = newline + 1
        }
    }
}

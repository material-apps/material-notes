package com.materialapps.notes

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.materialapps.notes.data.AppLocale
import com.materialapps.notes.data.LauncherShortcuts
import com.materialapps.notes.data.ShortcutAction
import com.materialapps.notes.data.ThemeMode
import com.materialapps.notes.model.Folder
import com.materialapps.notes.ui.AboutScreen
import com.materialapps.notes.ui.ArchiveScreen
import com.materialapps.notes.ui.BinScreen
import com.materialapps.notes.ui.EditorScreen
import com.materialapps.notes.ui.FolderNameDialog
import com.materialapps.notes.ui.FoldersScreen
import com.materialapps.notes.ui.LabelScreen
import com.materialapps.notes.ui.NoteFilter
import com.materialapps.notes.ui.NotesScreen
import com.materialapps.notes.ui.NotesViewModel
import com.materialapps.notes.ui.SettingsScreen
import com.materialapps.notes.ui.StorageError
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val notesViewModel: NotesViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        // Android 12L and older: apply the stored in-app language before the activity
        // inflates. Android 13+ applies the platform LocaleManager choice instead.
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        LauncherShortcuts.sync(this)
        // Only a fresh launch consumes the intent action; recreation from saved state
        // (rotation, locale change, process death restore) must not create another note.
        if (savedInstanceState == null) consumeShortcutIntent(intent)

        setContent {
            val mode = notesViewModel.themeMode
            val dark = when (mode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.BLACK -> true
            }
            val black = mode == ThemeMode.BLACK
            SideEffect {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT,
                    ) { dark },
                    navigationBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT,
                    ) { dark },
                )
            }
            NotesTheme(
                darkTheme = dark,
                blackTheme = black,
                dynamicColor = notesViewModel.dynamicColor,
                seedColor = Color(notesViewModel.seedColor),
            ) {
                PreloadNotesFont()
                NotesApp(notesViewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeShortcutIntent(intent)
    }

    private fun consumeShortcutIntent(intent: Intent?) {
        if (intent == null) return
        val action = LauncherShortcuts.actionFrom(intent) ?: return
        // Clear the delivered action so later recreations cannot replay the shortcut.
        intent.action = null
        notesViewModel.requestShortcut(action)
    }
}

private fun routeName(key: String): String =
    key.substringAfterLast('|').substringBefore(':')

private fun routeDepth(key: String): Int = key.count { it == '|' }

private fun isPageRoute(name: String): Boolean =
    name == "settings" || name == "archive" || name == "bin" || name == "label" ||
        name == "about" || name == "collections"

private fun forwardContentTransform(): ContentTransform =
    (fadeIn(tween(420, easing = FastOutSlowInEasing)) +
        scaleIn(
            tween(420, easing = FastOutSlowInEasing),
            initialScale = 0.94f,
        )) togetherWith
        (fadeOut(tween(420, easing = FastOutSlowInEasing)) +
            scaleOut(
                tween(420, easing = FastOutSlowInEasing),
                targetScale = 0.98f,
            ))

private fun backContentTransform(): ContentTransform =
    (fadeIn(tween(360, easing = FastOutSlowInEasing)) +
        scaleIn(
            tween(360, easing = FastOutSlowInEasing),
            initialScale = 0.98f,
        )) togetherWith
        (fadeOut(tween(360, easing = FastOutSlowInEasing)) +
            scaleOut(
                tween(360, easing = FastOutSlowInEasing),
                targetScale = 0.94f,
            ))

@Composable
private fun NotesApp(viewModel: NotesViewModel) {
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    // Storage failures are the only error-class snackbars today; compare against the localized
    // text so the host can paint them with the error roles while everything else stays inverse.
    val storageErrorMessages = setOf(
        stringResource(R.string.storage_load_error),
        stringResource(R.string.storage_save_error),
    )
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    var routeKey by rememberSaveable { mutableStateOf("notes") }
    // Monotonic token for shortcut-opened new-note editors, so a shortcut always yields a
    // fresh editor route key even when the previous route was already a new-note editor.
    var shortcutNonce by rememberSaveable { mutableStateOf(0) }
    val route = routeKey.substringAfterLast('|')
    val canPop = routeKey.contains('|')

    fun showMessage(message: String) {
        scope.launch { snackbar.showSnackbar(message) }
    }

    fun showAction(message: String, actionLabel: String, action: () -> Unit) {
        scope.launch {
            val result = snackbar.showSnackbar(
                message = message,
                actionLabel = actionLabel,
                duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) action()
        }
    }

    fun push(next: String) {
        routeKey = if (routeKey.isEmpty()) next else "$routeKey|$next"
    }

    fun pop() {
        if (canPop) routeKey = routeKey.substringBeforeLast('|')
    }

    fun closeDrawer() {
        scope.launch { drawerState.close() }
    }

    fun toggleDrawer() {
        scope.launch {
            // Use the target state, not the settled state: tapping the menu button while the
            // drawer is still opening must reverse the animation instead of re-opening it.
            if (drawerState.targetValue == DrawerValue.Open) {
                drawerState.close()
            } else {
                drawerState.open()
            }
        }
    }

    fun openNotes() {
        viewModel.updateSearchQuery("")
        routeKey = "notes"
    }

    /** Returns to the all-notes home, clearing any filter and search. */
    fun goHome() {
        viewModel.updateFilter(NoteFilter.All)
        viewModel.updateSearchQuery("")
        routeKey = "notes"
    }

    LaunchedEffect(viewModel.storageError) {
        val error = viewModel.storageError ?: return@LaunchedEffect
        viewModel.clearStorageError()
        val message = when (error) {
            StorageError.LOAD -> R.string.storage_load_error
            StorageError.SAVE -> R.string.storage_save_error
        }
        snackbar.showSnackbar(resources.getString(message))
    }

    // Launcher shortcut intents wait for the first load so a cold start can open the
    // editor safely; a warm launch processes the request immediately.
    LaunchedEffect(viewModel.loaded, viewModel.pendingShortcut) {
        val shortcut = viewModel.pendingShortcut ?: return@LaunchedEffect
        if (!viewModel.loaded) return@LaunchedEffect
        val previousKey = routeKey
        viewModel.clearPendingShortcut()
        closeDrawer()
        goHome()
        viewModel.prepareNewNote(checklist = shortcut == ShortcutAction.NEW_CHECKLIST)
        shortcutNonce += 1
        var nextRoute = "editor:new~$shortcutNonce"
        while ("notes|$nextRoute" == previousKey) {
            shortcutNonce += 1
            nextRoute = "editor:new~$shortcutNonce"
        }
        push(nextRoute)
    }

    BackHandler(enabled = drawerState.isOpen || drawerState.targetValue == DrawerValue.Open || canPop) {
        if (drawerState.isOpen || drawerState.targetValue == DrawerValue.Open) {
            closeDrawer()
        } else {
            pop()
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        // Swipe both ways: a horizontal drag opens a closed drawer and dismisses an open one.
        // The editor keeps the gesture off so text selection and image gestures keep priority.
        gesturesEnabled = !route.startsWith("editor:"),
        // M3 modal scrim: 32% over the scrim role. The stock default is lighter.
        scrimColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.32f),
        drawerContent = {
            NotesDrawer(
                viewModel = viewModel,
                drawerState = drawerState,
                archiveSelected = route == "archive",
                binSelected = route == "bin",
                activeLabelId = route.removePrefix("label:").takeIf {
                    route.startsWith("label:")
                },
                onSelectAll = {
                    viewModel.updateFilter(NoteFilter.All)
                    openNotes()
                },
                onSelectArchive = {
                    if (route != "archive") push("archive")
                },
                onSelectBin = {
                    if (route != "bin") push("bin")
                },
                onSelectFolder = { id ->
                    if (route != "label:$id") push("label:$id")
                },
                onManageCollections = {
                    closeDrawer()
                    push("collections:edit")
                },
                onSettings = {
                    closeDrawer()
                    push("settings")
                },
                onAbout = {
                    closeDrawer()
                    push("about")
                },
            )
        },
    ) {
        // The page color paints the root behind the fade+scale transitions. Without it the
        // window background can flash through when the app theme is forced dark on a light OS.
        Box(Modifier.fillMaxSize().background(notesPageColor())) {
            AnimatedContent(
                targetState = routeKey,
                transitionSpec = {
                    val initial = routeName(initialState)
                    val target = routeName(targetState)
                    when {
                        // Opening a note scales and fades it in over the fading home screen.
                        target == "editor" && initial != "editor" -> forwardContentTransform()

                        // Closing reverses the scales so the note recedes into the home screen.
                        initial == "editor" && target != "editor" -> backContentTransform()

                        // Duplicating a note swaps editors without a spatial jump.
                        initial == "editor" && target == "editor" ->
                            fadeIn(tween(220, easing = FastOutSlowInEasing)) togetherWith
                                fadeOut(tween(220, easing = FastOutSlowInEasing))

                        // Pages share the note fade+scale so navigation feels consistent.
                        isPageRoute(target) && !isPageRoute(initial) ->
                            forwardContentTransform()

                        isPageRoute(initial) && !isPageRoute(target) ->
                            backContentTransform()

                        isPageRoute(target) && isPageRoute(initial) &&
                            routeDepth(targetState) >= routeDepth(initialState) ->
                            forwardContentTransform()

                        isPageRoute(initial) && isPageRoute(target) ->
                            backContentTransform()

                        else -> fadeIn(tween(180, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(tween(180, easing = FastOutSlowInEasing))
                    }
                },
                label = "screen",
                modifier = Modifier.fillMaxSize(),
            ) { screenKey ->
                val screenRoute = screenKey.substringAfterLast('|')
                when {
                    screenRoute == "notes" -> NotesScreen(
                        viewModel = viewModel,
                        onMenu = { toggleDrawer() },
                        onNewNote = {
                            viewModel.prepareNewNote()
                            push("editor:new")
                        },
                        onOpenNote = { note -> push("editor:${note.id}") },
                        onShowAction = { message, label, action ->
                            showAction(message, label, action)
                        },
                    )

                    screenRoute == "archive" -> ArchiveScreen(
                        viewModel = viewModel,
                        onBack = { pop() },
                        onOpenNote = { note -> push("editor:${note.id}") },
                        onShowAction = { message, label, action ->
                            showAction(message, label, action)
                        },
                    )

                    screenRoute == "bin" -> BinScreen(
                        viewModel = viewModel,
                        onBack = { pop() },
                        onShowMessage = { showMessage(it) },
                    )

                    screenRoute == "collections" || screenRoute == "collections:edit" ->
                        FoldersScreen(
                            viewModel = viewModel,
                            editMode = screenRoute == "collections:edit",
                            onBack = { pop() },
                            onOpenFolder = { id ->
                                push("label:$id")
                            },
                            onShowMessage = { showMessage(it) },
                        )

                    screenRoute == "settings" -> SettingsScreen(
                        viewModel = viewModel,
                        onBack = { pop() },
                        onFolders = { push("collections:edit") },
                        onShowMessage = { showMessage(it) },
                    )

                    screenRoute == "about" -> AboutScreen(onBack = { pop() })

                    screenRoute.startsWith("label:") -> {
                        val labelId = screenRoute.removePrefix("label:")
                        val label = viewModel.folders.firstOrNull { it.id == labelId }
                        if (label != null) {
                            LabelScreen(
                                label = label,
                                viewModel = viewModel,
                                onBack = { pop() },
                                onOpenNote = { note -> push("editor:${note.id}") },
                                onShowAction = { message, label, action ->
                                    showAction(message, label, action)
                                },
                            )
                        } else if (viewModel.loaded && canPop) {
                            // The label disappeared (for example, an import replaced
                            // the folders): return to the previous destination.
                            LaunchedEffect(screenKey) { pop() }
                        } else {
                            Box(Modifier.fillMaxSize())
                        }
                    }

                    screenRoute.startsWith("editor:") -> EditorScreen(
                        viewModel = viewModel,
                        // "new" is the regular FAB route; "new~<nonce>" is the unique
                        // shortcut-opened route. Real note ids contain no '~' (SAFE_ID).
                        noteId = screenRoute.removePrefix("editor:")
                            .takeUnless { it == "new" || it.startsWith("new~") },
                        onClose = { pop() },
                        onShowAction = { message, label, action ->
                            showAction(message, label, action)
                        },
                        onShowMessage = { showMessage(it) },
                        onGoHome = { goHome() },
                    )

                    else -> NotesScreen(
                        viewModel = viewModel,
                        onMenu = { toggleDrawer() },
                        onNewNote = {
                            viewModel.prepareNewNote()
                            push("editor:new")
                        },
                        onOpenNote = { note -> push("editor:${note.id}") },
                        onShowAction = { message, label, action ->
                            showAction(message, label, action)
                        },
                    )
                }
            }

            // ModalNavigationDrawer's own scrim only accepts taps once isOpen is true. While the
            // sheet is still animating in, this overlay lets an accidental open be dismissed
            // immediately. The sheet is drawn above the content, so taps inside it still work.
            if (drawerState.targetValue == DrawerValue.Open && !drawerState.isOpen) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { closeDrawer() },
                )
            }

            SnackbarHost(
                hostState = snackbar,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = when {
                            route == "notes" -> 88.dp
                            route.startsWith("editor:") -> 96.dp
                            else -> 16.dp
                        },
                    ),
            ) { data ->
                val storageError = data.visuals.message in storageErrorMessages
                Snackbar(
                    snackbarData = data,
                    // Storage failures get the error roles; every other message keeps the
                    // standard inverse surface / inverse content pairing.
                    containerColor = if (storageError) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.inverseSurface
                    },
                    contentColor = if (storageError) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.inverseOnSurface
                    },
                )
            }
        }
    }
}

@Composable
private fun NotesDrawer(
    viewModel: NotesViewModel,
    drawerState: androidx.compose.material3.DrawerState,
    archiveSelected: Boolean,
    binSelected: Boolean,
    activeLabelId: String?,
    onSelectAll: () -> Unit,
    onSelectArchive: () -> Unit,
    onSelectBin: () -> Unit,
    onSelectFolder: (String) -> Unit,
    onManageCollections: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var showNewCollection by rememberSaveable { mutableStateOf(false) }
    var labelsExpanded by rememberSaveable { mutableStateOf(false) }
    val folders = viewModel.folders

    LaunchedEffect(activeLabelId, folders) {
        val idx = folders.indexOfFirst { it.id == activeLabelId }
        if (idx >= 3) labelsExpanded = true
    }

    fun close() {
        scope.launch { drawerState.close() }
    }

    ModalDrawerSheet(
        modifier = Modifier
            // M3 token width: 340dp. Narrower windows clamp this to the available width.
            .width(340.dp)
            .fillMaxHeight(),
        // M3 container shape: flush against the screen edge, 16dp on the trailing
        // (end) corners. start/end keeps the rounding on the correct side in RTL.
        drawerShape = RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp),
        // M3 modal drawer container token: surfaceContainerLow. The tonal step keeps the
        // sheet distinct from the content without a manual tint.
        drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(vertical = 12.dp),
        ) {
            // M3 drawer headline token: titleSmall / onSurfaceVariant, in the Unbounded
            // chrome family. The headline aligns with the item label column (12dp container
            // inset + 16dp item inset).
            Text(
                text = stringResource(R.string.drawer_title),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = NotesDisplayFontFamily,
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 28.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
            )

            // Breathing room between the header and the first navigation row.
            Spacer(Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp),
            ) {
                // Stock 56dp rows: the active indicator is a 56dp-tall pill, exactly
                // the M3 navigation-drawer token (56 x 336dp inside the 12dp inset).
                NavigationDrawerItem(
                    label = {
                        Text(
                            stringResource(R.string.all_notes),
                            // The selected pill label uses the emphasized label token; the
                            // drawer does not apply it automatically.
                            style = if (!archiveSelected &&
                                !binSelected &&
                                activeLabelId == null &&
                                viewModel.filter == NoteFilter.All
                            ) {
                                MaterialTheme.typography.labelLargeEmphasized
                            } else {
                                MaterialTheme.typography.labelLarge
                            },
                        )
                    },
                    selected = !archiveSelected &&
                        !binSelected &&
                        activeLabelId == null &&
                        viewModel.filter == NoteFilter.All,
                    onClick = {
                        onSelectAll()
                        close()
                    },
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_notes),
                            contentDescription = null,
                        )
                    },
                )

                NavigationDrawerItem(
                    label = {
                        Text(
                            stringResource(R.string.archive),
                            style = if (archiveSelected) {
                                MaterialTheme.typography.labelLargeEmphasized
                            } else {
                                MaterialTheme.typography.labelLarge
                            },
                        )
                    },
                    selected = archiveSelected,
                    onClick = {
                        onSelectArchive()
                        close()
                    },
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_archive),
                            contentDescription = null,
                        )
                    },
                )

                NavigationDrawerItem(
                    label = {
                        Text(
                            stringResource(R.string.bin_title),
                            style = if (binSelected) {
                                MaterialTheme.typography.labelLargeEmphasized
                            } else {
                                MaterialTheme.typography.labelLarge
                            },
                        )
                    },
                    selected = binSelected,
                    onClick = {
                        onSelectBin()
                        close()
                    },
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_delete),
                            contentDescription = null,
                        )
                    },
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .padding(start = 16.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.folders),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = onManageCollections,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_edit),
                            contentDescription = stringResource(R.string.edit),
                        )
                    }
                }

                val shownFolders = if (labelsExpanded) folders else folders.take(3)
                shownFolders.forEach { folder ->
                    val selected = !archiveSelected && !binSelected && folder.id == activeLabelId
                    NavigationDrawerItem(
                        label = {
                            Text(
                                folder.name,
                                style = if (selected) {
                                    MaterialTheme.typography.labelLargeEmphasized
                                } else {
                                    MaterialTheme.typography.labelLarge
                                },
                            )
                        },
                        selected = selected,
                        onClick = {
                            onSelectFolder(folder.id)
                            close()
                        },
                        icon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_label),
                                contentDescription = null,
                            )
                        },
                    )
                }

                if (folders.size > 3) {
                    NavigationDrawerItem(
                        label = {
                            Text(
                                stringResource(
                                    if (labelsExpanded) R.string.show_less else R.string.show_more,
                                ),
                            )
                        },
                        selected = false,
                        onClick = { labelsExpanded = !labelsExpanded },
                        icon = {
                            Icon(
                                painter = painterResource(
                                    if (labelsExpanded) {
                                        R.drawable.ic_keyboard_arrow_up
                                    } else {
                                        R.drawable.ic_keyboard_arrow_down
                                    },
                                ),
                                contentDescription = null,
                            )
                        },
                    )
                }

                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.create_collection)) },
                    selected = false,
                    onClick = { showNewCollection = true },
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_add),
                            contentDescription = null,
                        )
                    },
                )

                Spacer(Modifier.height(8.dp))
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
                Spacer(Modifier.height(8.dp))

                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.settings)) },
                    selected = false,
                    onClick = onSettings,
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_settings),
                            contentDescription = null,
                        )
                    },
                )
                NavigationDrawerItem(
                    label = { Text(stringResource(R.string.about)) },
                    selected = false,
                    onClick = onAbout,
                    icon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_info),
                            contentDescription = null,
                        )
                    },
                )
            }
        }
    }

    if (showNewCollection) {
        FolderNameDialog(
            title = stringResource(R.string.new_folder),
            confirmLabel = stringResource(R.string.create),
            initialName = "",
            existingNames = viewModel.folders.map { it.name }.toSet(),
            onDismiss = { showNewCollection = false },
            onConfirm = { name ->
                val folder: Folder? = viewModel.createFolder(name)
                showNewCollection = false
                if (folder != null) {
                    onSelectFolder(folder.id)
                    close()
                }
            },
        )
    }
}

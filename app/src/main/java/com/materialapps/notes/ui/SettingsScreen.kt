@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.materialapps.notes.ui

import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.materialapps.notes.R
import com.materialapps.notes.data.AppLocale
import com.materialapps.notes.data.Backup
import com.materialapps.notes.data.SettingsPrefs
import com.materialapps.notes.data.ThemeMode
import com.materialapps.notes.notesBarColor
import com.materialapps.notes.notesCardColor
import com.materialapps.notes.notesPageColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    viewModel: NotesViewModel,
    onBack: () -> Unit,
    onFolders: () -> Unit,
    onAbout: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var dialog by rememberSaveable { mutableStateOf<String?>(null) }
    var showColorSheet by rememberSaveable { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<Backup.BackupData?>(null) }

    val exportDone = stringResource(R.string.export_done)
    val exportFailed = stringResource(R.string.export_failed)
    val importFailed = stringResource(R.string.import_failed)
    val importDone = stringResource(R.string.import_done)
    val backupFileName = stringResource(R.string.backup_file_name)
    val activity = LocalActivity.current

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                // Build the ZIP and read image attachments off the main thread; a photo
                // library can make exportData() several megabytes of file I/O.
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        val data = viewModel.exportData()
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(data)
                        } ?: error("No output stream")
                    }.isSuccess
                }
                onShowMessage(if (ok) exportDone else exportFailed)
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val data = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            Backup.decode(stream.readBytes())
                        }
                    }.getOrNull()
                }
                if (data == null) {
                    onShowMessage(importFailed)
                } else {
                    pendingImport = data
                }
            }
        }
    }

    Scaffold(
        containerColor = notesPageColor(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.back),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = notesBarColor(),
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            SettingsSection(title = stringResource(R.string.editor_section)) {
                // Segmented cards: only the group's outer corners are rounded, and a 4dp gap
                // separates the rows instead of dividers.
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SettingsCard(position = SettingsCardPosition.Top) {
                        TextSizeRow(
                            value = viewModel.textSizeSp,
                            onValueChange = { viewModel.setTextSize(it) },
                        )
                    }
                    SettingsCard(position = SettingsCardPosition.Middle) {
                        SettingsRow(
                            title = stringResource(R.string.sort_notes),
                            value = when (viewModel.sortOrder) {
                                SettingsPrefs.SORT_CREATED -> stringResource(R.string.sort_created)
                                SettingsPrefs.SORT_MODIFIED -> stringResource(R.string.sort_modified)
                                else -> stringResource(R.string.sort_custom_default)
                            },
                            onClick = { dialog = "sort" },
                        )
                    }
                    SettingsCard(position = SettingsCardPosition.Bottom) {
                        SettingsRow(
                            title = stringResource(R.string.folders),
                            value = stringResource(R.string.manage_folders),
                            onClick = onFolders,
                        )
                    }
                }
            }

            SettingsSection(title = stringResource(R.string.appearance_section)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SettingsCard(position = SettingsCardPosition.Top) {
                        SettingsRow(
                            title = stringResource(R.string.theme),
                            value = when (viewModel.themeMode) {
                                ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
                                ThemeMode.LIGHT -> stringResource(R.string.theme_light)
                                ThemeMode.DARK -> stringResource(R.string.theme_dark)
                            },
                            onClick = { dialog = "theme" },
                        )
                    }
                    SettingsCard(position = SettingsCardPosition.Middle) {
                        SettingsSwitchRow(
                            title = stringResource(R.string.dynamic_color_title),
                            supporting = stringResource(R.string.dynamic_color_subtitle),
                            checked = viewModel.dynamicColor,
                            onCheckedChange = { viewModel.updateDynamicColor(it) },
                        )
                    }
                    SettingsCard(position = SettingsCardPosition.Bottom) {
                        val selectedColor = Color(viewModel.seedColor)
                        val selectedOption =
                            SeedColorOptions.firstOrNull { it.color == selectedColor }
                        val selectedName = if (selectedOption == null) {
                            null
                        } else {
                            stringResource(selectedOption.nameRes)
                        }
                        val themeColorEnabled = !viewModel.dynamicColor
                        SettingsRow(
                            title = stringResource(R.string.theme_color_title),
                            supporting = stringResource(
                                if (themeColorEnabled) {
                                    R.string.theme_color_subtitle
                                } else {
                                    R.string.theme_color_disabled
                                },
                            ),
                            value = selectedName,
                            enabled = themeColorEnabled,
                            onClick = { showColorSheet = true },
                            trailing = {
                                SeedSwatch(color = selectedColor, size = 24.dp)
                            },
                        )
                    }
                }
            }

            SettingsSection(title = stringResource(R.string.language_section)) {
                SettingsCard {
                    SettingsRow(
                        title = stringResource(R.string.app_language),
                        supporting = stringResource(R.string.language_hint),
                        value = stringResource(languageNameRes(viewModel.appLocale)),
                        onClick = { dialog = "language" },
                    )
                }
            }

            SettingsSection(title = stringResource(R.string.data_section)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    SettingsCard(position = SettingsCardPosition.Top) {
                        SettingsRow(
                            title = stringResource(R.string.export_backup),
                            supporting = stringResource(R.string.export_backup_hint),
                            onClick = { exportLauncher.launch(backupFileName) },
                        )
                    }
                    SettingsCard(position = SettingsCardPosition.Middle) {
                        SettingsRow(
                            title = stringResource(R.string.import_backup),
                            supporting = stringResource(R.string.import_backup_hint),
                            onClick = {
                                importLauncher.launch(
                                    arrayOf(
                                        "application/zip",
                                        "application/json",
                                        "text/plain",
                                        "application/octet-stream",
                                    ),
                                )
                            },
                        )
                    }
                    SettingsCard(position = SettingsCardPosition.Bottom) {
                        SettingsRow(
                            title = stringResource(R.string.about),
                            onClick = onAbout,
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.about_data_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }

    when (dialog) {
        "sort" -> ChoiceSheet(
            title = stringResource(R.string.sort_by),
            options = listOf(
                stringResource(R.string.sort_custom_default) to SettingsPrefs.SORT_CUSTOM,
                stringResource(R.string.sort_created) to SettingsPrefs.SORT_CREATED,
                stringResource(R.string.sort_modified) to SettingsPrefs.SORT_MODIFIED,
            ),
            selected = viewModel.sortOrder,
            onDismiss = { dialog = null },
            onSelect = {
                viewModel.updateSortOrder(it)
                dialog = null
            },
        )

        "theme" -> ChoiceSheet(
            title = stringResource(R.string.theme),
            options = listOf(
                stringResource(R.string.theme_system) to ThemeMode.SYSTEM,
                stringResource(R.string.theme_light) to ThemeMode.LIGHT,
                stringResource(R.string.theme_dark) to ThemeMode.DARK,
            ),
            selected = viewModel.themeMode,
            onDismiss = { dialog = null },
            onSelect = {
                viewModel.updateThemeMode(it)
                dialog = null
            },
        )

        "language" -> ChoiceSheet(
            title = stringResource(R.string.language_title),
            options = LanguageOptions.map { stringResource(it.nameRes) to it.tag },
            selected = viewModel.appLocale,
            onDismiss = { dialog = null },
            onSelect = { tag ->
                viewModel.updateAppLocale(tag)
                dialog = null
                // Android 13+ recreates the activity itself when LocaleManager changes.
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                    activity?.recreate()
                }
            },
        )
    }

    if (showColorSheet) {
        ThemeColorSheet(
            selected = Color(viewModel.seedColor),
            onSelect = { color ->
                viewModel.selectSeedColor(color.toArgb())
                showColorSheet = false
            },
            onDismiss = { showColorSheet = false },
        )
    }

    pendingImport?.let { data ->
        ConfirmDialog(
            title = stringResource(R.string.import_confirm_title),
            message = stringResource(R.string.import_confirm_message),
            confirmLabel = stringResource(R.string.replace),
            onDismiss = { pendingImport = null },
            onConfirm = {
                viewModel.replaceAll(data)
                pendingImport = null
                onShowMessage(importDone)
            },
        )
    }
}

/** Where a card sits in a section stack, which decides which outer corners are rounded. */
private enum class SettingsCardPosition { Single, Top, Middle, Bottom }

@Composable
private fun SettingsCard(
    position: SettingsCardPosition = SettingsCardPosition.Single,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = when (position) {
        SettingsCardPosition.Single -> RoundedCornerShape(16.dp)
        SettingsCardPosition.Top -> RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
        SettingsCardPosition.Middle -> RoundedCornerShape(0.dp)
        SettingsCardPosition.Bottom -> RoundedCornerShape(
            bottomStart = 16.dp,
            bottomEnd = 16.dp,
        )
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = notesCardColor(),
    ) {
        Column(content = content)
    }
}

private data class LanguageOption(val tag: String, @StringRes val nameRes: Int)

/** The 15 locales from DESIGN.md. Names stay in their own language. */
private val LanguageOptions = listOf(
    LanguageOption(AppLocale.SYSTEM_TAG, R.string.language_option_system),
    LanguageOption("en", R.string.language_option_en),
    LanguageOption("id", R.string.language_option_id),
    LanguageOption("de", R.string.language_option_de),
    LanguageOption("es", R.string.language_option_es),
    LanguageOption("it", R.string.language_option_it),
    LanguageOption("pt", R.string.language_option_pt),
    LanguageOption("fr", R.string.language_option_fr),
    LanguageOption("ja", R.string.language_option_ja),
    LanguageOption("zh-CN", R.string.language_option_zh_cn),
    LanguageOption("hi", R.string.language_option_hi),
    LanguageOption("ar", R.string.language_option_ar),
    LanguageOption("tr", R.string.language_option_tr),
    LanguageOption("nl", R.string.language_option_nl),
    LanguageOption("zh-TW", R.string.language_option_zh_tw),
    LanguageOption("ko", R.string.language_option_ko),
)

private fun languageNameRes(tag: String): Int =
    LanguageOptions.firstOrNull { it.tag == tag }?.nameRes
        ?: R.string.language_option_en

private data class SeedColorOption(val color: Color, @StringRes val nameRes: Int)

/**
 * Manual palette seeds: 12 Material 3 tone-40 seeds. The brand default (#FFC107) comes
 * first; the last seed is the monochrome seed, which renders a true black/white/gray scheme.
 */
private val SeedColorOptions = listOf(
    SeedColorOption(Color(SettingsPrefs.DEFAULT_SEED_COLOR), R.string.color_yellow),
    SeedColorOption(Color(0xFF6750A4), R.string.color_purple),
    SeedColorOption(Color(0xFF0061A4), R.string.color_blue),
    SeedColorOption(Color(0xFF006874), R.string.color_cyan),
    SeedColorOption(Color(0xFF006A6A), R.string.color_teal),
    SeedColorOption(Color(0xFF386A20), R.string.color_green),
    SeedColorOption(Color(0xFF4C662B), R.string.color_lime),
    SeedColorOption(Color(0xFF7D5700), R.string.color_amber),
    SeedColorOption(Color(0xFF8B5000), R.string.color_orange),
    SeedColorOption(Color(0xFFB3261E), R.string.color_red),
    SeedColorOption(Color(0xFF984061), R.string.color_pink),
    SeedColorOption(Color(SettingsPrefs.MONOCHROME_SEED_COLOR), R.string.color_monochrome),
)

@Composable
private fun SeedSwatch(color: Color, size: Dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(color, CircleShape)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = CircleShape,
            ),
    )
}

@Composable
private fun ThemeColorSheet(
    selected: Color,
    onSelect: (Color) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp),
        ) {
            Text(
                text = stringResource(R.string.theme_color_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp),
            )
            Text(
                text = stringResource(R.string.theme_color_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(
                    start = 24.dp,
                    end = 24.dp,
                    top = 4.dp,
                    bottom = 12.dp,
                ),
            )
            SeedColorOptions.chunked(4).forEach { rowOptions ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowOptions.forEach { option ->
                        val isSelected = option.color == selected
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 72.dp)
                                .selectable(
                                    selected = isSelected,
                                    role = Role.RadioButton,
                                    onClick = { onSelect(option.color) },
                                )
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(
                                                width = 2.dp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                shape = CircleShape,
                                            )
                                        } else {
                                            Modifier
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                SeedSwatch(color = option.color, size = 36.dp)
                            }
                            Text(
                                text = stringResource(option.nameRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                    }
                    repeat(4 - rowOptions.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun TextSizeRow(
    value: Int,
    onValueChange: (Int) -> Unit,
) {
    val label = stringResource(R.string.text_size)
    val valueText = stringResource(R.string.sp_value, value)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(R.string.text_size_preview_title),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = (value + 2).sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.text_size_preview_body),
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = value.sp,
                        lineHeight = (value + 6).sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.roundToInt()) },
            valueRange = 14f..20f,
            steps = 5,
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription = label
                    stateDescription = valueText
                },
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.sp_value, 14),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.sp_value, 20),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    supporting: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (supporting != null) {
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.padding(start = 12.dp),
        )
    }
}

@Composable
private fun SettingsRow(
    title: String,
    supporting: String? = null,
    value: String? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val clickModifier =
        if (onClick != null && enabled) Modifier.clickable(onClick = onClick) else Modifier
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(clickModifier)
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .alpha(if (enabled) 1f else 0.38f)
            .then(if (enabled) Modifier else Modifier.semantics { disabled() }),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (supporting != null) {
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        if (value != null) {
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(start = 12.dp)
                    .widthIn(max = 160.dp),
            )
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

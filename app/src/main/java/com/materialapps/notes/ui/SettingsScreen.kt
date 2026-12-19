@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.materialapps.notes.ui

import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.materialapps.notes.R
import com.materialapps.notes.data.AppLocale
import com.materialapps.notes.data.Backup
import com.materialapps.notes.data.LauncherAlias
import com.materialapps.notes.data.LauncherName
import com.materialapps.notes.data.SettingsPrefs
import com.materialapps.notes.data.ThemeMode
import com.materialapps.notes.data.TrashPolicy
import com.materialapps.notes.notesBarColor
import com.materialapps.notes.notesCardColor
import com.materialapps.notes.notesPageColor
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

// Compressed backup size gate (256MB); Backup.decodeZip enforces expanded limits separately.
private const val MAX_COMPRESSED_BACKUP_BYTES = 256L * 1024 * 1024

@Composable
fun SettingsScreen(
    viewModel: NotesViewModel,
    onBack: () -> Unit,
    onFolders: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val dynamicColorAvailable = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val scope = rememberCoroutineScope()
    var dialog by rememberSaveable { mutableStateOf<String?>(null) }
    var showColorSheet by rememberSaveable { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<Backup.BackupData?>(null) }

    val exportDone = stringResource(R.string.export_done)
    val exportFailed = stringResource(R.string.export_failed)
    val importFailed = stringResource(R.string.import_failed)
    val backupTooLarge = stringResource(R.string.backup_too_large)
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

    val autoBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        // A cancelled picker leaves auto backup off.
        if (uri != null) {
            viewModel.enableAutoBackup(uri) { ok ->
                onShowMessage(if (ok) exportDone else exportFailed)
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val (data, tooLarge) = withContext(Dispatchers.IO) {
                    var tooLargeResult = false
                    val decoded = runCatching {
                        val declaredLength = runCatching {
                            context.contentResolver.openFileDescriptor(uri, "r")
                                ?.use { descriptor -> descriptor.statSize }
                        }.getOrNull() ?: -1L
                        if (declaredLength > MAX_COMPRESSED_BACKUP_BYTES) {
                            tooLargeResult = true
                            error("Backup too large")
                        }
                        context.contentResolver.openInputStream(uri)?.use { stream ->
                            val buffer = ByteArray(8 * 1024)
                            val out = ByteArrayOutputStream()
                            var totalBytes = 0L
                            while (true) {
                                val read = stream.read(buffer)
                                if (read == -1) break
                                totalBytes += read
                                if (totalBytes > MAX_COMPRESSED_BACKUP_BYTES) {
                                    tooLargeResult = true
                                    error("Backup too large")
                                }
                                out.write(buffer, 0, read)
                            }
                            Backup.decode(out.toByteArray())
                        }
                    }.getOrNull()
                    decoded to tooLargeResult
                }
                if (data == null) {
                    onShowMessage(if (tooLarge) backupTooLarge else importFailed)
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
                    SettingsCard(
                        position = if (dynamicColorAvailable) {
                            SettingsCardPosition.Top
                        } else {
                            SettingsCardPosition.Single
                        },
                    ) {
                        SettingsRow(
                            title = stringResource(R.string.theme),
                            value = when (viewModel.themeMode) {
                                ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
                                ThemeMode.LIGHT -> stringResource(R.string.theme_light)
                                ThemeMode.DARK -> stringResource(R.string.theme_dark)
                                ThemeMode.BLACK -> stringResource(R.string.theme_black)
                            },
                            onClick = { dialog = "theme" },
                        )
                    }
                    if (dynamicColorAvailable) {
                        SettingsCard(position = SettingsCardPosition.Middle) {
                            SettingsSwitchRow(
                                title = stringResource(R.string.dynamic_color_title),
                                supporting = stringResource(R.string.dynamic_color_subtitle),
                                checked = viewModel.dynamicColor,
                                onCheckedChange = { viewModel.updateDynamicColor(it) },
                            )
                        }
                    }
                    SettingsCard(
                        position = if (dynamicColorAvailable) {
                            SettingsCardPosition.Bottom
                        } else {
                            SettingsCardPosition.Single
                        },
                    ) {
                        val selectedColor = Color(viewModel.seedColor)
                        val selectedOption =
                            SeedColorOptions.firstOrNull { it.color == selectedColor }
                        val selectedName = if (selectedOption == null) {
                            null
                        } else {
                            stringResource(selectedOption.nameRes)
                        }
                        val themeColorEnabled = !dynamicColorAvailable || !viewModel.dynamicColor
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
                    SettingsCard(position = SettingsCardPosition.Single) {
                        SettingsRow(
                            title = stringResource(R.string.app_name_setting),
                            value = when (viewModel.launcherName) {
                                LauncherName.NOTES -> stringResource(R.string.app_name)
                                LauncherName.MATERIAL_NOTES ->
                                    stringResource(R.string.app_name_brand)
                            },
                            onClick = { dialog = "launcher_name" },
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
                Text(
                    text = stringResource(R.string.language_machine_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp),
                )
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
                    SettingsCard(position = SettingsCardPosition.Middle) {
                        SettingsSwitchRow(
                            title = stringResource(R.string.auto_backup_title),
                            supporting = stringResource(R.string.auto_backup_hint),
                            checked = viewModel.autoBackupEnabled,
                            onCheckedChange = { enabled ->
                                if (enabled) {
                                    autoBackupLauncher.launch(backupFileName)
                                } else {
                                    viewModel.updateAutoBackupEnabled(false)
                                }
                            },
                        )
                    }
                    SettingsCard(position = SettingsCardPosition.Bottom) {
                        SettingsRow(
                            title = stringResource(R.string.auto_delete_title),
                            supporting = stringResource(R.string.auto_delete_hint),
                            value = stringResource(autoDeleteLabelRes(viewModel.autoDeleteDays)),
                            onClick = { dialog = "auto_delete" },
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.backup_not_encrypted),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp),
                )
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

        "auto_delete" -> ChoiceSheet(
            title = stringResource(R.string.auto_delete_title),
            supporting = stringResource(R.string.auto_delete_hint),
            options = TrashPolicy.DAY_OPTIONS.map { days ->
                stringResource(autoDeleteLabelRes(days)) to days
            } + (stringResource(R.string.auto_delete_off) to TrashPolicy.OFF),
            selected = viewModel.autoDeleteDays,
            onDismiss = { dialog = null },
            onSelect = { days ->
                viewModel.updateAutoDeleteDays(days)
                dialog = null
            },
        )

        "theme" -> ChoiceSheet(
            title = stringResource(R.string.theme),
            options = listOf(
                stringResource(R.string.theme_system) to ThemeMode.SYSTEM,
                stringResource(R.string.theme_light) to ThemeMode.LIGHT,
                stringResource(R.string.theme_dark) to ThemeMode.DARK,
                stringResource(R.string.theme_black) to ThemeMode.BLACK,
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

        "launcher_name" -> ChoiceSheet(
            title = stringResource(R.string.app_name_setting),
            options = listOf(
                stringResource(R.string.app_name) to LauncherName.NOTES,
                stringResource(R.string.app_name_brand) to LauncherName.MATERIAL_NOTES,
            ),
            selected = viewModel.launcherName,
            onDismiss = { dialog = null },
            onSelect = { name ->
                LauncherAlias.apply(context, name)
                viewModel.updateLauncherName(name)
                dialog = null
            },
        )
    }

    if (showColorSheet) {
        ThemeColorSheet(
            title = stringResource(R.string.theme_color_title),
            subtitle = stringResource(R.string.theme_color_subtitle),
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
            message = stringResource(
                R.string.import_confirm_message,
                data.notes.size,
                data.folders.size,
                data.attachments.size,
            ),
            confirmLabel = stringResource(R.string.replace),
            onDismiss = { pendingImport = null },
            onConfirm = {
                pendingImport = null
                viewModel.replaceAll(data) { ok ->
                    onShowMessage(if (ok) importDone else importFailed)
                }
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

/**
 * The 20 locales from DESIGN.md. Names stay in their own language. System first, English
 * second, then the rest alphabetical by English language name.
 */
private val LanguageOptions = listOf(
    LanguageOption(AppLocale.SYSTEM_TAG, R.string.language_option_system),
    LanguageOption("en", R.string.language_option_en),
    LanguageOption("ar", R.string.language_option_ar),
    LanguageOption("bn", R.string.language_option_bn),
    LanguageOption("zh-CN", R.string.language_option_zh_cn),
    LanguageOption("zh-TW", R.string.language_option_zh_tw),
    LanguageOption("nl", R.string.language_option_nl),
    LanguageOption("fr", R.string.language_option_fr),
    LanguageOption("de", R.string.language_option_de),
    LanguageOption("hi", R.string.language_option_hi),
    LanguageOption("id", R.string.language_option_id),
    LanguageOption("it", R.string.language_option_it),
    LanguageOption("ja", R.string.language_option_ja),
    LanguageOption("ko", R.string.language_option_ko),
    LanguageOption("pl", R.string.language_option_pl),
    LanguageOption("pt", R.string.language_option_pt),
    LanguageOption("ru", R.string.language_option_ru),
    LanguageOption("es", R.string.language_option_es),
    LanguageOption("tr", R.string.language_option_tr),
    LanguageOption("ur", R.string.language_option_ur),
    LanguageOption("vi", R.string.language_option_vi),
)

private fun languageNameRes(tag: String): Int =
    LanguageOptions.firstOrNull { it.tag == tag }?.nameRes
        ?: R.string.language_option_en

@StringRes
private fun autoDeleteLabelRes(days: Int): Int = when (days) {
    7 -> R.string.auto_delete_7
    14 -> R.string.auto_delete_14
    30 -> R.string.auto_delete_30
    60 -> R.string.auto_delete_60
    else -> R.string.auto_delete_off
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
                    maxLines = 2,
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
            .toggleable(
                value = checked,
                onValueChange = onCheckedChange,
                role = Role.Switch,
            )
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
            onCheckedChange = null,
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

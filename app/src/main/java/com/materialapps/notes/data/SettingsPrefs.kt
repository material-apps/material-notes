package com.materialapps.notes.data

import android.content.Context
import android.content.res.Configuration
import androidx.core.content.edit

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    BLACK,
}

enum class LauncherName {
    NOTES,
    MATERIAL_NOTES,
}

object SettingsPrefs {

    private const val FILE = "settings"
    private const val KEY_TEXT_SIZE = "text_size"
    private const val KEY_SORT = "sort_order"
    private const val KEY_ARCHIVE_SORT = "archive_sort_order"
    private const val KEY_LABEL_SORT = "label_sort"
    private const val KEY_THEME = "theme_mode"
    private const val KEY_LAUNCHER_NAME = "launcher_name"
    private const val KEY_VIEW = "view_mode"
    private const val KEY_DYNAMIC_COLOR = "dynamic_color"
    private const val KEY_SEED_COLOR = "seed_color"
    private const val KEY_APP_LOCALE = "app_locale"
    private const val KEY_TRASH_AUTO_DELETE_DAYS = "trash_auto_delete_days"
    private const val KEY_AUTO_BACKUP_ENABLED = "auto_backup_enabled"
    private const val KEY_AUTO_BACKUP_URI = "auto_backup_uri"
    private const val KEY_AUTO_BACKUP_LAST_AT = "auto_backup_last_at"

    /** Default brand seed (#FFC107, brand yellow), used by the manual palette picker. */
    val DEFAULT_SEED_COLOR = 0xFFFFC107.toInt()

    /**
     * Monochrome seed (#6F6B72). [com.materialapps.notes.NotesTheme] renders it through
     * SchemeMonochrome, so the neutral swatch produces real black/white/gray roles.
     */
    val MONOCHROME_SEED_COLOR = 0xFF6F6B72.toInt()

    const val SORT_CUSTOM = "custom"
    const val SORT_MODIFIED = "modified"
    const val SORT_CREATED = "created"

    const val ARCHIVE_SORT_ARCHIVED = "archived"
    const val ARCHIVE_SORT_MODIFIED = "modified"
    const val ARCHIVE_SORT_CREATED = "created"

    const val LABEL_SORT_LABELED = "labeled"
    const val LABEL_SORT_MODIFIED = "modified"
    const val LABEL_SORT_CREATED = "created"

    const val VIEW_SINGLE = "single"
    const val VIEW_STAGGERED = "staggered"

    fun textSizeSp(context: Context): Int =
        prefs(context).getInt(KEY_TEXT_SIZE, 16).coerceIn(14, 20)

    fun setTextSizeSp(context: Context, sp: Int) {
        prefs(context).edit { putInt(KEY_TEXT_SIZE, sp.coerceIn(14, 20)) }
    }

    fun sortOrder(context: Context): String =
        normalizeSort(prefs(context).getString(KEY_SORT, SORT_CUSTOM))

    fun setSortOrder(context: Context, order: String) {
        prefs(context).edit { putString(KEY_SORT, normalizeSort(order)) }
    }

    fun archiveSort(context: Context): String =
        normalizeArchiveSort(prefs(context).getString(KEY_ARCHIVE_SORT, null))

    fun setArchiveSort(context: Context, value: String) {
        prefs(context).edit {
            putString(KEY_ARCHIVE_SORT, normalizeArchiveSort(value))
        }
    }

    fun labelSort(context: Context): String =
        normalizeLabelSort(prefs(context).getString(KEY_LABEL_SORT, null))

    fun setLabelSort(context: Context, value: String) {
        prefs(context).edit { putString(KEY_LABEL_SORT, normalizeLabelSort(value)) }
    }

    fun viewMode(context: Context): String =
        normalizeView(prefs(context).getString(KEY_VIEW, VIEW_SINGLE))

    fun setViewMode(context: Context, mode: String) {
        prefs(context).edit { putString(KEY_VIEW, normalizeView(mode)) }
    }

    fun themeMode(context: Context): ThemeMode =
        when (prefs(context).getString(KEY_THEME, null)) {
            "light" -> ThemeMode.LIGHT
            "dark" -> ThemeMode.DARK
            "black" -> ThemeMode.BLACK
            else -> ThemeMode.SYSTEM
        }

    fun saveThemeMode(context: Context, mode: ThemeMode) {
        prefs(context).edit {
            putString(
                KEY_THEME,
                when (mode) {
                    ThemeMode.SYSTEM -> "system"
                    ThemeMode.LIGHT -> "light"
                    ThemeMode.DARK -> "dark"
                    ThemeMode.BLACK -> "black"
                },
            )
        }
    }

    fun launcherName(context: Context): LauncherName =
        when (prefs(context).getString(KEY_LAUNCHER_NAME, null)) {
            "material_notes" -> LauncherName.MATERIAL_NOTES
            else -> LauncherName.NOTES
        }

    fun saveLauncherName(context: Context, name: LauncherName) {
        prefs(context).edit {
            putString(
                KEY_LAUNCHER_NAME,
                when (name) {
                    LauncherName.NOTES -> "notes"
                    LauncherName.MATERIAL_NOTES -> "material_notes"
                },
            )
        }
    }

    fun dynamicColor(context: Context): Boolean =
        prefs(context).getBoolean(KEY_DYNAMIC_COLOR, true)

    fun setDynamicColor(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(KEY_DYNAMIC_COLOR, enabled) }
    }

    fun seedColor(context: Context): Int =
        prefs(context).getInt(KEY_SEED_COLOR, DEFAULT_SEED_COLOR)

    fun setSeedColor(context: Context, color: Int) {
        prefs(context).edit { putInt(KEY_SEED_COLOR, color) }
    }

    fun appLocale(context: Context): String = AppLocale.normalizeStored(
        prefs(context).getString(KEY_APP_LOCALE, AppLocale.SYSTEM_TAG),
    )

    fun setAppLocale(context: Context, tag: String) {
        prefs(context).edit { putString(KEY_APP_LOCALE, AppLocale.normalizeStored(tag)) }
    }

    /** Days before a trashed note is purged; 0 means automatic deletion is off. */
    fun autoDeleteDays(context: Context): Int =
        TrashPolicy.normalizeDays(
            prefs(context).getInt(KEY_TRASH_AUTO_DELETE_DAYS, TrashPolicy.DEFAULT_DAYS),
        )

    fun setAutoDeleteDays(context: Context, days: Int) {
        prefs(context).edit {
            putInt(KEY_TRASH_AUTO_DELETE_DAYS, TrashPolicy.normalizeDays(days))
        }
    }

    /** Optional once-a-day backup is off until the user picks a destination file. */
    fun autoBackupEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_AUTO_BACKUP_ENABLED, false)

    fun setAutoBackupEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit { putBoolean(KEY_AUTO_BACKUP_ENABLED, enabled) }
    }

    /** Persisted SAF document URI for auto backup; empty when never chosen. */
    fun autoBackupUri(context: Context): String =
        prefs(context).getString(KEY_AUTO_BACKUP_URI, "") ?: ""

    fun setAutoBackupUri(context: Context, uri: String) {
        prefs(context).edit { putString(KEY_AUTO_BACKUP_URI, uri) }
    }

    /** Epoch millis of the last successful auto backup; 0 means none yet. */
    fun autoBackupLastAt(context: Context): Long =
        prefs(context).getLong(KEY_AUTO_BACKUP_LAST_AT, 0L)

    fun setAutoBackupLastAt(context: Context, timestamp: Long) {
        prefs(context).edit { putLong(KEY_AUTO_BACKUP_LAST_AT, timestamp) }
    }

    fun resolveDark(context: Context): Boolean = when (themeMode(context)) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.BLACK -> true
        ThemeMode.SYSTEM ->
            (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
    }

    private fun normalizeSort(order: String?): String = when (order) {
        SORT_CREATED -> SORT_CREATED
        SORT_MODIFIED -> SORT_MODIFIED
        else -> SORT_CUSTOM
    }

    private fun normalizeArchiveSort(order: String?): String = when (order) {
        ARCHIVE_SORT_MODIFIED -> ARCHIVE_SORT_MODIFIED
        ARCHIVE_SORT_CREATED -> ARCHIVE_SORT_CREATED
        else -> ARCHIVE_SORT_ARCHIVED
    }

    private fun normalizeLabelSort(order: String?): String = when (order) {
        LABEL_SORT_MODIFIED -> LABEL_SORT_MODIFIED
        LABEL_SORT_CREATED -> LABEL_SORT_CREATED
        else -> LABEL_SORT_LABELED
    }

    private fun normalizeView(mode: String?): String =
        if (mode == VIEW_STAGGERED) VIEW_STAGGERED else VIEW_SINGLE

    private fun prefs(context: Context) =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
}

package com.materialapps.notes.data

import android.content.Context
import android.content.res.Configuration
import androidx.core.content.edit

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

object SettingsPrefs {

    private const val FILE = "settings"
    private const val KEY_TEXT_SIZE = "text_size"
    private const val KEY_SORT = "sort_order"
    private const val KEY_THEME = "theme_mode"

    const val SORT_MODIFIED = "modified"
    const val SORT_CREATED = "created"

    fun textSizeSp(context: Context): Int =
        prefs(context).getInt(KEY_TEXT_SIZE, 16).coerceIn(14, 20)

    fun setTextSizeSp(context: Context, sp: Int) {
        prefs(context).edit { putInt(KEY_TEXT_SIZE, sp.coerceIn(14, 20)) }
    }

    fun sortOrder(context: Context): String =
        normalizeSort(prefs(context).getString(KEY_SORT, SORT_MODIFIED))

    fun setSortOrder(context: Context, order: String) {
        prefs(context).edit { putString(KEY_SORT, normalizeSort(order)) }
    }

    fun themeMode(context: Context): ThemeMode =
        when (prefs(context).getString(KEY_THEME, null)) {
            "light" -> ThemeMode.LIGHT
            "dark" -> ThemeMode.DARK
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
                },
            )
        }
    }

    fun resolveDark(context: Context): Boolean = when (themeMode(context)) {
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
        ThemeMode.SYSTEM ->
            (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
    }

    private fun normalizeSort(order: String?): String =
        if (order == SORT_CREATED) SORT_CREATED else SORT_MODIFIED

    private fun prefs(context: Context) =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
}

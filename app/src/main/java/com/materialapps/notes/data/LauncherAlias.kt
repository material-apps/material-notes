package com.materialapps.notes.data

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * Switches the two launcher activity-aliases declared in AndroidManifest.xml. The selected
 * alias is enabled before the other is disabled so there is never a moment with no launcher
 * entry. Effective manifest defaults are used for components in the DEFAULT enabled state, and
 * already-matching states are left untouched so startup sync does not churn launcher entries.
 */
object LauncherAlias {

    private const val NOTES_ALIAS = ".LauncherNotes"
    private const val MATERIAL_NOTES_ALIAS = ".LauncherMaterialNotes"

    // Matches android:enabled on the <activity-alias> entries in AndroidManifest.xml, used
    // when a component is still in COMPONENT_ENABLED_STATE_DEFAULT.
    private const val NOTES_DEFAULT_ENABLED = true
    private const val MATERIAL_NOTES_DEFAULT_ENABLED = false

    fun sync(context: Context) {
        runCatching { apply(context, SettingsPrefs.launcherName(context)) }
    }

    fun apply(context: Context, name: LauncherName): Boolean = runCatching {
        val appContext = context.applicationContext
        val packageName = appContext.packageName
        val pm = appContext.packageManager
        val notes = ComponentName(packageName, packageName + NOTES_ALIAS)
        val materialNotes = ComponentName(packageName, packageName + MATERIAL_NOTES_ALIAS)
        val notesEnabled = isEnabled(pm, notes, NOTES_DEFAULT_ENABLED)
        val materialEnabled = isEnabled(pm, materialNotes, MATERIAL_NOTES_DEFAULT_ENABLED)
        if (name == LauncherName.MATERIAL_NOTES) {
            if (materialEnabled && !notesEnabled) return@runCatching true
            if (!materialEnabled) enable(pm, materialNotes)
            if (notesEnabled) disable(pm, notes)
        } else {
            if (notesEnabled && !materialEnabled) return@runCatching true
            if (!notesEnabled) enable(pm, notes)
            if (materialEnabled) disable(pm, materialNotes)
        }
        true
    }.getOrDefault(false)

    private fun isEnabled(
        pm: PackageManager,
        component: ComponentName,
        defaultEnabled: Boolean,
    ): Boolean = when (pm.getComponentEnabledSetting(component)) {
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
        PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> defaultEnabled
        else -> false
    }

    private fun enable(pm: PackageManager, component: ComponentName) {
        pm.setComponentEnabledSetting(
            component,
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP,
        )
    }

    private fun disable(pm: PackageManager, component: ComponentName) {
        pm.setComponentEnabledSetting(
            component,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP,
        )
    }
}

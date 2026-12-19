package com.materialapps.notes.data

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.drawable.Icon
import com.materialapps.notes.MainActivity
import com.materialapps.notes.R

/** Actions delivered by the launcher long-press shortcuts. */
enum class ShortcutAction {
    NEW_NOTE,
    NEW_CHECKLIST,
}

/**
 * Publishes the two package-level dynamic shortcuts (New note / New checklist) and maps
 * their explicit actions back to [ShortcutAction]. The shortcuts target [MainActivity]
 * directly with fresh distinct actions; labels come from the app's localized strings and
 * are refreshed on every app start so a language change updates them. Shortcut failures
 * are non-fatal (for example when a launcher limits dynamic shortcuts).
 */
object LauncherShortcuts {

    const val ACTION_NEW_NOTE = "com.materialapps.notes.action.NEW_NOTE"
    const val ACTION_NEW_CHECKLIST = "com.materialapps.notes.action.NEW_CHECKLIST"

    const val ID_NEW_NOTE = "new_note"
    const val ID_NEW_CHECKLIST = "new_checklist"

    fun actionFrom(intent: Intent?): ShortcutAction? = when (intent?.action) {
        ACTION_NEW_NOTE -> ShortcutAction.NEW_NOTE
        ACTION_NEW_CHECKLIST -> ShortcutAction.NEW_CHECKLIST
        else -> null
    }

    fun sync(context: Context) {
        runCatching {
            val manager = context.getSystemService(ShortcutManager::class.java) ?: return
            manager.setDynamicShortcuts(
                listOf(
                    build(
                        context = context,
                        id = ID_NEW_NOTE,
                        labelRes = R.string.new_note,
                        iconRes = R.drawable.ic_notes,
                        action = ACTION_NEW_NOTE,
                    ),
                    build(
                        context = context,
                        id = ID_NEW_CHECKLIST,
                        labelRes = R.string.shortcut_new_checklist,
                        iconRes = R.drawable.ic_check_box,
                        action = ACTION_NEW_CHECKLIST,
                    ),
                ),
            )
        }
    }

    private fun build(
        context: Context,
        id: String,
        labelRes: Int,
        iconRes: Int,
        action: String,
    ): ShortcutInfo {
        val label = context.getString(labelRes)
        val intent = Intent(context, MainActivity::class.java).apply {
            this.action = action
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP,
            )
        }
        return ShortcutInfo.Builder(context, id)
            .setShortLabel(label)
            .setLongLabel(label)
            .setIcon(Icon.createWithResource(context, iconRes))
            .setIntent(intent)
            .build()
    }
}

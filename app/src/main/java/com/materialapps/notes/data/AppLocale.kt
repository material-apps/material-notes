package com.materialapps.notes.data

import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

/**
 * In-app language selection.
 *
 * The tags mirror `res/xml/locales_config.xml`. Android 13+ persists the choice in the
 * platform [LocaleManager]; older releases persist it in [SettingsPrefs] and apply it by
 * wrapping the activity base context. No AppCompat dependency is needed.
 */
object AppLocale {

    /** English is the source locale and the default for all 15 supported languages. */
    const val DEFAULT_TAG = "en"

    /** DESIGN.md order: English first, then the other 14 supported locales. */
    val SUPPORTED_TAGS = listOf(
        "en", "id", "de", "es", "it", "pt", "fr", "ja",
        "zh-CN", "hi", "ar", "tr", "nl", "zh-TW", "ko",
    )

    /** Resolves the active tag, preferring the platform choice on Android 13+. */
    fun currentTag(context: Context): String {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val tag = context.getSystemService(LocaleManager::class.java)
                ?.applicationLocales
                ?.takeIf { !it.isEmpty }
                ?.get(0)
                ?.toLanguageTag()
            if (!tag.isNullOrBlank()) return normalize(tag)
        }
        return SettingsPrefs.appLocale(context)
    }

    /** Persists [tag] and applies it immediately. */
    fun select(context: Context, tag: String) {
        val clean = normalize(tag)
        SettingsPrefs.setAppLocale(context, clean)
        // Keep platform formatters (DateUtils, NumberFormat) on the same language as the UI.
        Locale.setDefault(Locale.forLanguageTag(clean))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.getSystemService(LocaleManager::class.java)
                ?.applicationLocales = LocaleList.forLanguageTags(clean)
        }
    }

    /**
     * Wraps the base context on Android 12L and older, where the platform does not keep a
     * per-app locale. Android 13+ applies the [LocaleManager] choice itself. On every API
     * level the process default locale is aligned so date/number formatters match the UI.
     */
    fun wrap(context: Context): Context {
        val tag = currentTag(context)
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) return context

        val configuration = Configuration(context.resources.configuration)
        configuration.setLocale(locale)
        configuration.setLayoutDirection(locale)
        return context.createConfigurationContext(configuration)
    }

    /**
     * Maps any platform tag (for example `pt-BR`, `zh-Hans-CN`, `en-GB`) onto one of the 15
     * supported tags, so the picker always has a valid selection. Unsupported languages
     * fall back to English.
     */
    fun normalize(tag: String?): String {
        val raw = tag?.substringBefore('-')?.lowercase(Locale.ROOT).orEmpty()
        // Android/Java canonicalize Indonesian to the legacy "in" code. Alias it back to the
        // BCP-47 "id" tag used by SUPPORTED_TAGS and localeConfig, otherwise the picker falls
        // through to English. "in" is the only legacy code that maps onto a supported language.
        val language = if (raw == "in") "id" else raw
        if (language == "zh") {
            val lower = tag.orEmpty().lowercase(Locale.ROOT)
            val traditional = lower.contains("hant") ||
                lower.contains("-tw") ||
                lower.contains("-hk") ||
                lower.contains("-mo")
            return if (traditional) "zh-TW" else "zh-CN"
        }
        return if (language in SUPPORTED_TAGS) language else DEFAULT_TAG
    }
}

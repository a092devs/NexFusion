package io.github.a092devs.nexfusion.core

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import io.github.a092devs.nexfusion.updates.AppPreferenceNames
import io.github.a092devs.nexfusion.updates.AppSettings
import java.util.Locale

/** Applies the language chosen in Settings to a context's resources. */
object AppLocale {

    /** Returns the [Locale] for [tag] using BCP-47 tags. */
    fun localeFor(tag: String): Locale {
        val normalized = AppPreferenceNames.normalizeLanguage(tag)
        return if (normalized == AppPreferenceNames.LANGUAGE_SIMPLIFIED_CHINESE) {
            Locale.SIMPLIFIED_CHINESE
        } else {
            Locale.forLanguageTag(normalized)
        }
    }

    /** Returns the native display name for [tag] (e.g. "English", "العربية", "简体中文"). */
    fun displayNameFor(tag: String): String {
        val normalized = AppPreferenceNames.normalizeLanguage(tag)
        if (normalized == AppPreferenceNames.LANGUAGE_SIMPLIFIED_CHINESE) return "简体中文"
        val locale = localeFor(normalized)
        val raw = locale.getDisplayName(locale).ifBlank { normalized }
        return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
    }

    /** Wraps [base] so its resources follow the selected language. */
    fun wrap(base: Context): Context {
        val locale = runCatching { localeFor(AppSettings(base).language) }.getOrNull() ?: Locale.ENGLISH
        val configuration = Configuration(base.resources.configuration)
        configuration.setLocale(locale)
        configuration.setLocales(LocaleList(locale))
        return base.createConfigurationContext(configuration)
    }
}

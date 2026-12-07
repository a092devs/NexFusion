package io.github.a092devs.nexfusion.core

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import io.github.a092devs.nexfusion.updates.AppPreferenceNames
import io.github.a092devs.nexfusion.updates.AppSettings
import java.util.Locale

/** Applies the language chosen in Settings to a context's resources. */
object AppLocale {

    /** Returns the locale for [tag]. Defaults to English, Simplified Chinese, or Arabic. */
    fun localeFor(tag: String): Locale = when (AppPreferenceNames.normalizeLanguage(tag)) {
        AppPreferenceNames.LANGUAGE_SIMPLIFIED_CHINESE -> Locale.SIMPLIFIED_CHINESE
        AppPreferenceNames.LANGUAGE_ARABIC -> Locale.forLanguageTag("ar")
        else -> Locale.ENGLISH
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

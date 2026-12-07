package io.github.a092devs.nexfusion.core

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import io.github.a092devs.nexfusion.updates.AppPreferenceNames
import io.github.a092devs.nexfusion.updates.AppSettings
import java.util.Locale

/** Applies the language chosen in Settings to a context's resources, overlaying cached OTA JSON strings. */
object AppLocale {

    /** Returns the [Locale] for [tag] using BCP-47 tags. */
    fun localeFor(tag: String, context: Context? = null): Locale {
        val supported = OtaTranslations.knownLanguageCodes(context)
        val normalized = AppPreferenceNames.normalizeLanguage(tag, supported)
        return if (normalized == AppPreferenceNames.LANGUAGE_SIMPLIFIED_CHINESE) {
            Locale.SIMPLIFIED_CHINESE
        } else {
            Locale.forLanguageTag(normalized)
        }
    }

    /** Returns the native display name for [tag] (e.g. "English", "العربية", "简体中文"). */
    fun displayNameFor(tag: String, context: Context? = null): String {
        val supported = OtaTranslations.knownLanguageCodes(context)
        val normalized = AppPreferenceNames.normalizeLanguage(tag, supported)
        OtaTranslations.displayNameFor(normalized, context)?.let { return it }
        if (normalized == AppPreferenceNames.LANGUAGE_SIMPLIFIED_CHINESE) return "简体中文"
        val locale = localeFor(normalized, context)
        val raw = locale.getDisplayName(locale).ifBlank { normalized }
        return raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase(locale) else it.toString() }
    }

    /** Wraps [base] so its resources follow the selected language and cached OTA JSON overrides. */
    fun wrap(base: Context): Context {
        val selected = runCatching {
            AppPreferenceNames.normalizeLanguage(AppSettings(base).language, OtaTranslations.knownLanguageCodes(base))
        }.getOrDefault(AppPreferenceNames.LANGUAGE_ENGLISH)
        val locale = runCatching { localeFor(selected, base) }.getOrNull() ?: Locale.ENGLISH
        val configuration = Configuration(base.resources.configuration)
        configuration.setLocale(locale)
        configuration.setLocales(LocaleList(locale))
        val localized = base.createConfigurationContext(configuration)
        return OtaContextWrapper(localized, base, selected, locale)
    }

    private class OtaContextWrapper(
        localized: Context,
        private val appBase: Context,
        private val language: String,
        private val locale: Locale,
    ) : ContextWrapper(localized) {
        private val wrappedResources: Resources by lazy {
            OtaResources(localized.resources, appBase, language, locale)
        }

        override fun getResources(): Resources = wrappedResources
    }

    @Suppress("DEPRECATION")
    private class OtaResources(
        private val delegate: Resources,
        private val appBase: Context,
        private val language: String,
        private val locale: Locale,
    ) : Resources(delegate.assets, delegate.displayMetrics, delegate.configuration) {

        private fun resolveOta(id: Int): String? = runCatching {
            val key = delegate.getResourceEntryName(id)
            OtaTranslations.getString(appBase, language, key)
        }.getOrNull()

        override fun getText(id: Int): CharSequence =
            resolveOta(id) ?: delegate.getText(id)

        override fun getText(id: Int, def: CharSequence?): CharSequence =
            resolveOta(id) ?: delegate.getText(id, def)

        override fun getString(id: Int): String =
            resolveOta(id) ?: delegate.getString(id)

        override fun getString(id: Int, vararg formatArgs: Any?): String {
            val ota = resolveOta(id)
            if (ota != null) {
                return runCatching { String.format(locale, ota, *formatArgs) }
                    .getOrElse { delegate.getString(id, *formatArgs) }
            }
            return delegate.getString(id, *formatArgs)
        }
    }
}

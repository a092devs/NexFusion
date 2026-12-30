package io.github.a092devs.nexfusion.updates

import io.github.a092devs.nexfusion.core.BuildConfig
import java.util.Locale

/**
 * Pure preference-name helpers, kept separate from [AppSettings] so they can be unit tested
 * without an Android Context.
 */
object AppPreferenceNames {
    const val THEME_SYSTEM = "system"
    const val THEME_LIGHT = "light"
    const val THEME_DARK = "dark"
    const val THEME_AMOLED = "amoled"

    /** Design system options: AndroidX Material 3, official Miuix, and Apple-inspired Liquid Glass. */
    const val THEME_STYLE_MATERIAL3 = "material3"
    const val THEME_STYLE_MIUIX = "miuix"
    const val THEME_STYLE_LIQUID_GLASS = "liquid_glass"

    /**
     * Historical value of the Miuix style. Early builds stored "miuix_glass"; it is migrated on
     * read so users keep their selected design system.
     */
    const val LEGACY_THEME_STYLE_MIUIX = "miuix_glass"

    /** The Miuix floating navigation bar is opt-in and disabled by default. */
    const val DEFAULT_FLOATING_NAVIGATION = false

    /** The Miuix floating navigation bar translucent liquid blur is disabled by default for optimal performance. */
    const val DEFAULT_FLOATING_BAR_TRANSLUCENT = false

    /** Default app language. Additional languages are auto-discovered from res/values-<lang>/strings.xml. */
    const val LANGUAGE_ENGLISH = "en"
    const val LANGUAGE_SIMPLIFIED_CHINESE = "zh-CN"

    /** Preference order of the language dialog, auto-discovered at build time. */
    val LANGUAGES: List<String> = BuildConfig.SUPPORTED_LANGUAGES.toList()
    val SUPPORTED_LANGUAGES: List<String> = LANGUAGES

    /**
     * Maps any stored language value to a supported one discovered from resources,
     * falling back to the closest system locale match or English.
     */
    fun normalizeLanguage(
        raw: String?,
        supported: List<String> = LANGUAGES,
    ): String {
        val normalizedRaw = raw?.trim()?.replace("_", "-")?.replace("-r", "-")
        if (!normalizedRaw.isNullOrEmpty()) {
            supported.firstOrNull { it.equals(normalizedRaw, ignoreCase = true) }?.let { return it }
            val base = normalizedRaw.substringBefore("-")
            supported.firstOrNull { it.substringBefore("-").equals(base, ignoreCase = true) }?.let { return it }
        }
        val sys = Locale.getDefault()
        val sysTag = sys.toLanguageTag()
        supported.firstOrNull { it.equals(sysTag, ignoreCase = true) }?.let { return it }
        supported.firstOrNull { it.substringBefore("-").equals(sys.language, ignoreCase = true) }?.let { return it }
        return LANGUAGE_ENGLISH
    }

    /**
     * Color scheme options. Default is the refreshed cyan palette; remaining values
     * are fixed accent seeds applied consistently to both Material 3 and Miuix design systems.
     */
    const val COLOR_SCHEME_DEFAULT = "default"
    const val COLOR_SCHEME_SUNSET = "sunset"
    const val COLOR_SCHEME_EMERALD = "emerald"
    const val COLOR_SCHEME_ROSE = "rose"
    const val COLOR_SCHEME_AMBER = "amber"
    const val COLOR_SCHEME_INDIGO = "indigo"
    const val COLOR_SCHEME_FUCHSIA = "fuchsia"
    const val COLOR_SCHEME_LIME = "lime"

    /** Preference order of the colour-scheme dialog. */
    val COLOR_SCHEMES = listOf(
        COLOR_SCHEME_DEFAULT,
        COLOR_SCHEME_SUNSET,
        COLOR_SCHEME_EMERALD,
        COLOR_SCHEME_ROSE,
        COLOR_SCHEME_AMBER,
        COLOR_SCHEME_INDIGO,
        COLOR_SCHEME_FUCHSIA,
        COLOR_SCHEME_LIME,
    )

    /** Maps any stored colour-scheme value to a supported one. */
    fun normalizeColorScheme(raw: String?): String = when (raw) {
        "ocean", "sky" -> COLOR_SCHEME_DEFAULT
        "violet", "blurple" -> COLOR_SCHEME_INDIGO
        in COLOR_SCHEMES -> raw!!
        else -> COLOR_SCHEME_DEFAULT
    }

    /** Home screen app card layout modes. */
    const val APP_LIST_STANDARD = "standard"
    const val APP_LIST_COMPACT = "compact"
    const val APP_LIST_GRID = "grid"

    val APP_LIST_MODES = listOf(APP_LIST_STANDARD, APP_LIST_COMPACT, APP_LIST_GRID)

    fun normalizeAppListMode(raw: String?): String = when (raw) {
        APP_LIST_COMPACT -> APP_LIST_COMPACT
        APP_LIST_GRID -> APP_LIST_GRID
        else -> APP_LIST_STANDARD
    }

    /** Maps any stored theme-style value to a supported one. */
    fun normalizeStyle(raw: String?): String = when (raw) {
        THEME_STYLE_LIQUID_GLASS -> THEME_STYLE_LIQUID_GLASS
        THEME_STYLE_MIUIX, LEGACY_THEME_STYLE_MIUIX -> THEME_STYLE_MIUIX
        else -> THEME_STYLE_MATERIAL3
    }

    /** Maps any stored colour-mode value to a supported one. */
    fun normalizeTheme(raw: String?): String = when (raw) {
        THEME_LIGHT -> THEME_LIGHT
        THEME_DARK -> THEME_DARK
        THEME_AMOLED -> THEME_AMOLED
        else -> THEME_SYSTEM
    }

    fun isMiuix(style: String?): Boolean = normalizeStyle(style) == THEME_STYLE_MIUIX
    fun isLiquidGlass(style: String?): Boolean = normalizeStyle(style) == THEME_STYLE_LIQUID_GLASS
}

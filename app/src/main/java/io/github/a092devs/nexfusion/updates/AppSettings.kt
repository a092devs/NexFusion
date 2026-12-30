package io.github.a092devs.nexfusion.updates

import android.content.Context

/** NexFusion's own settings, in its private preferences. */
class AppSettings(context: Context) {
    private val prefs = context.getSharedPreferences("prefs", Context.MODE_PRIVATE)

    var notifyAppUpdates: Boolean
        get() = prefs.getBoolean("notify_app_updates", true)
        set(value) = prefs.edit().putBoolean("notify_app_updates", value).apply()

    var notifyPatchUpdates: Boolean
        get() = prefs.getBoolean("notify_patch_updates", true)
        set(value) = prefs.edit().putBoolean("notify_patch_updates", value).apply()

    /**
     * Whether to automatically download and install updates for installed patch bundles in the background.
     */
    var autoUpdatePatches: Boolean
        get() = prefs.getBoolean("auto_update_patches", false)
        set(value) = prefs.edit().putBoolean("auto_update_patches", value).apply()

    /**
     * Selected app language: "en" or "zh-CN". Defaults to English.
     */
    var language: String
        get() = AppPreferenceNames.normalizeLanguage(prefs.getString("app_language", null))
        set(value) = prefs.edit().putString("app_language", AppPreferenceNames.normalizeLanguage(value)).apply()

    /**
     * Selected colour mode: "system", "light", or "dark".
     */
    var theme: String
        get() = AppPreferenceNames.normalizeTheme(prefs.getString("app_theme", null))
        set(value) = prefs.edit().putString("app_theme", AppPreferenceNames.normalizeTheme(value)).apply()

    /** Whether the user has completed the first-launch UI style picker. */
    var hasCompletedUiOnboarding: Boolean
        get() = prefs.getBoolean("ui_style_onboarding_done", false)
        set(value) = prefs.edit().putBoolean("ui_style_onboarding_done", value).apply()

    /**
     * Selected design system: "material3", "miuix", or "liquid_glass".
     *
     * The legacy "miuix_glass" value is migrated on read so the selection survives.
     */
    var themeStyle: String
        get() {
            val stored = prefs.getString("app_theme_style", null)
            val normalized = AppPreferenceNames.normalizeStyle(stored)
            if (stored != null && stored != normalized) {
                prefs.edit().putString("app_theme_style", normalized).apply()
            }
            return normalized
        }
        set(value) = prefs.edit().putString("app_theme_style", AppPreferenceNames.normalizeStyle(value)).apply()

    /**
     * Selected colour scheme: "default" or a fixed accent ("violet", "emerald", "amber",
     * "rose", "ocean"). Applied to both design systems.
     */
    var colorScheme: String
        get() = AppPreferenceNames.normalizeColorScheme(prefs.getString("app_color_scheme", null))
        set(value) = prefs.edit()
            .putString("app_color_scheme", AppPreferenceNames.normalizeColorScheme(value))
            .apply()

    /**
     * Miuix-only: show the floating bottom navigation bar instead of the standard navigation bar.
     * Disabled by default; only consulted while the Miuix design system is selected.
     */
    var miuixFloatingNavigation: Boolean
        get() = prefs.getBoolean("miuix_floating_navigation", AppPreferenceNames.DEFAULT_FLOATING_NAVIGATION)
        set(value) = prefs.edit().putBoolean("miuix_floating_navigation", value).apply()

    /**
     * Miuix-only: enable translucent liquid glass blur effect on the floating navigation bar.
     * Disabled by default for maximum frame rate and fluidity across devices.
     */
    var miuixFloatingBarTranslucent: Boolean
        get() = prefs.getBoolean("miuix_floating_bar_translucent", AppPreferenceNames.DEFAULT_FLOATING_BAR_TRANSLUCENT)
        set(value) = prefs.edit().putBoolean("miuix_floating_bar_translucent", value).apply()

    /**
     * Whether to hide applications from the Home screen that are supported by installed bundles
     * but not currently installed on the device.
     */
    var hideUninstalledApps: Boolean
        get() = prefs.getBoolean("hide_uninstalled_apps", false)
        set(value) = prefs.edit().putBoolean("hide_uninstalled_apps", value).apply()

    /** Home screen app card layout: "standard", "compact", or "grid". */
    var appListMode: String
        get() = AppPreferenceNames.normalizeAppListMode(prefs.getString("app_list_mode", null))
        set(value) = prefs.edit()
            .putString("app_list_mode", AppPreferenceNames.normalizeAppListMode(value))
            .apply()

    /** Whether to display package names on Home app cards. */
    var showPackageName: Boolean
        get() = prefs.getBoolean("show_package_name", true)
        set(value) = prefs.edit().putBoolean("show_package_name", value).apply()

    /** Whether verbose hook/DexKit diagnostic logging is enabled in release builds. */
    var verboseLogging: Boolean
        get() = prefs.getBoolean("verbose_logging", false)
        set(value) = prefs.edit().putBoolean("verbose_logging", value).apply()

    /** Selected sort order for patches on AppPatchesScreen. */
    var patchSortOrder: String
        get() = prefs.getString("patch_sort_order", "NAME_ASC") ?: "NAME_ASC"
        set(value) = prefs.edit().putString("patch_sort_order", value).apply()

    /**
     * Package names of supported applications the user chose to exclude/ignore from patching.
     * Excluded apps are silenced from scope warnings, update notifications, and in-process hooks.
     */
    var ignoredPackages: Set<String>
        get() = prefs.getStringSet("ignored_packages", emptySet()) ?: emptySet()
        set(value) = prefs.edit().putStringSet("ignored_packages", value).apply()

    fun isPackageIgnored(packageName: String): Boolean =
        ignoredPackages.contains(packageName)

    fun setPackageIgnored(packageName: String, ignored: Boolean) {
        val current = ignoredPackages.toMutableSet()
        if (ignored) current.add(packageName) else current.remove(packageName)
        ignoredPackages = current
    }

    /** Version last notified about per update key, so every version notifies once. */
    fun lastNotified(key: String): String? = prefs.getString("notified_$key", null)

    fun setLastNotified(key: String, version: String) =
        prefs.edit().putString("notified_$key", version).apply()

    companion object {
        const val THEME_SYSTEM = AppPreferenceNames.THEME_SYSTEM
        const val THEME_LIGHT = AppPreferenceNames.THEME_LIGHT
        const val THEME_DARK = AppPreferenceNames.THEME_DARK
        const val THEME_AMOLED = AppPreferenceNames.THEME_AMOLED

        const val THEME_STYLE_MATERIAL3 = AppPreferenceNames.THEME_STYLE_MATERIAL3
        const val THEME_STYLE_MIUIX = AppPreferenceNames.THEME_STYLE_MIUIX
        const val THEME_STYLE_LIQUID_GLASS = AppPreferenceNames.THEME_STYLE_LIQUID_GLASS

        const val COLOR_SCHEME_DEFAULT = AppPreferenceNames.COLOR_SCHEME_DEFAULT
    }
}

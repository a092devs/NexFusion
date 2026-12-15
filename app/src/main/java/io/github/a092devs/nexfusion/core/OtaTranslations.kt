package io.github.a092devs.nexfusion.core

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

/**
 * Over-the-air (OTA) JSON translation store.
 *
 * Fetches `translations/index.json` and per-language JSON files from GitHub, caches them under
 * `filesDir/translations/`, and overlays them on top of built-in Android resources so new
 * languages and translation fixes reach users without requiring an APK update.
 */
object OtaTranslations {

    data class OtaLanguage(
        val code: String,
        val name: String,
        val file: String,
    )

    private const val DIR_NAME = "translations"
    private const val INDEX_FILE = "index.json"
    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 10_000

    private val stringCache = ConcurrentHashMap<String, Map<String, String>>()
    @Volatile
    private var cachedIndex: List<OtaLanguage>? = null

    private fun baseRawUrl(): String =
        "https://raw.githubusercontent.com/${BuildConfig.UPDATE_REPOSITORY}/main/translations/"

    private fun translationsDir(context: Context): File =
        File(context.filesDir, DIR_NAME).apply { if (!exists()) mkdirs() }

    private fun languageFile(context: Context, code: String): File {
        val safe = code.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        return File(translationsDir(context), "app_$safe.json")
    }

    /** Parses an `index.json` payload into [OtaLanguage] entries. */
    fun parseIndexJson(rawJson: String): List<OtaLanguage> = runCatching {
        val root = JSONObject(rawJson)
        val arr = root.optJSONArray("languages") ?: return emptyList()
        buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val code = obj.optString("code").trim()
                val name = obj.optString("name").trim()
                val file = obj.optString("file").trim()
                if (code.isNotEmpty() && file.isNotEmpty()) {
                    add(OtaLanguage(code = code, name = name.ifEmpty { code }, file = file))
                }
            }
        }
    }.getOrDefault(emptyList())

    /** Parses a flat `{ "key": "value" }` language JSON into a map. */
    fun parseLanguageJson(rawJson: String): Map<String, String> = runCatching {
        val obj = JSONObject(rawJson)
        val map = HashMap<String, String>(obj.length())
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = obj.optString(k, "")
            if (v.isNotEmpty()) {
                map[k] = v
            }
        }
        map
    }.getOrDefault(emptyMap())

    /** Returns all known language codes (built-in + cached OTA index). */
    fun knownLanguageCodes(context: Context? = null): List<String> {
        val index = cachedIndex ?: context?.let { loadCachedIndex(it) }
        val builtIn = BuildConfig.SUPPORTED_LANGUAGES.toList()
        if (index.isNullOrEmpty()) return builtIn
        val merged = LinkedHashSet<String>(builtIn)
        index.forEach { merged.add(it.code) }
        return merged.toList()
    }

    /** Returns the cached native display name for [code] from `index.json`, if available. */
    fun displayNameFor(code: String, context: Context? = null): String? {
        val index = cachedIndex ?: context?.let { loadCachedIndex(it) } ?: return null
        return index.firstOrNull { it.code.equals(code, ignoreCase = true) }?.name
    }

    /** Looks up a translated string for [language] and [key] from memory/disk cache. */
    fun getString(context: Context, language: String, key: String): String? {
        val map = stringCache[language] ?: loadCachedLanguage(context, language)
        return map[key]
    }

    private fun loadCachedIndex(context: Context): List<OtaLanguage>? {
        val file = File(translationsDir(context), INDEX_FILE)
        if (!file.exists()) return null
        val parsed = runCatching { parseIndexJson(file.readText()) }.getOrNull() ?: return null
        cachedIndex = parsed
        return parsed
    }

    private fun apkLastUpdateTime(context: Context): Long = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
    }.getOrDefault(0L)

    private fun loadCachedLanguage(context: Context, language: String): Map<String, String> {
        val file = languageFile(context, language)
        if (!file.exists()) {
            stringCache[language] = emptyMap()
            return emptyMap()
        }
        if (file.lastModified() < apkLastUpdateTime(context)) {
            runCatching { file.delete() }
            stringCache[language] = emptyMap()
            return emptyMap()
        }
        val parsed = runCatching { parseLanguageJson(file.readText()) }.getOrDefault(emptyMap())
        stringCache[language] = parsed
        return parsed
    }

    /** Fetches `translations/index.json` from GitHub and updates the local cache. */
    fun syncIndex(context: Context): List<OtaLanguage> {
        val raw = fetchText("${baseRawUrl()}$INDEX_FILE") ?: return cachedIndex ?: loadCachedIndex(context).orEmpty()
        val parsed = parseIndexJson(raw)
        if (parsed.isNotEmpty()) {
            runCatching { File(translationsDir(context), INDEX_FILE).writeText(raw) }
            cachedIndex = parsed
        }
        return parsed
    }

    /** Downloads the OTA JSON for [language] if listed in `index.json` (syncing index if needed). */
    fun downloadLanguage(context: Context, language: String): Boolean {
        val index = cachedIndex ?: loadCachedIndex(context) ?: syncIndex(context)
        val entry = index.firstOrNull { it.code.equals(language, ignoreCase = true) }
            ?: syncIndex(context).firstOrNull { it.code.equals(language, ignoreCase = true) }
            ?: return false
        val raw = fetchText("${baseRawUrl()}${entry.file}") ?: return false
        val parsed = parseLanguageJson(raw)
        if (parsed.isEmpty()) return false
        runCatching { languageFile(context, entry.code).writeText(raw) }
        stringCache[entry.code] = parsed
        return true
    }

    private fun fetchText(urlString: String): String? = runCatching {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
        }
        try {
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else {
                null
            }
        } finally {
            conn.disconnect()
        }
    }.getOrNull()
}

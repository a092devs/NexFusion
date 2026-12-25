package io.github.a092devs.nexfusion.manager

import android.content.Context
import io.github.a092devs.nexfusion.core.BuildConfig
import io.github.a092devs.nexfusion.core.compatibility.VersionComparator
import io.github.a092devs.nexfusion.ui.screens.cleanChangelog
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/**
 * Provenance classification of a patch source.
 */
enum class SourceProvenance {
    OFFICIAL,
    COMMUNITY,
    NEXFUSION,
    CUSTOM;

    companion object {
        fun fromUrl(url: String): SourceProvenance {
            val lower = url.lowercase().trim()
            return when {
                lower.contains("morpheapp") -> OFFICIAL
                lower.contains("a092devs/nexfusion") || lower.contains("a092devs") -> NEXFUSION
                lower.contains("2eno/nexfusion-patches") -> COMMUNITY
                else -> CUSTOM
            }
        }
    }
}

/**
 * A place NexFusion downloads patch bundles from, like a Morphe patch source.
 *
 * [url] is either a GitHub repository (`owner/repo` or `https://github.com/owner/repo`), whose
 * latest release provides the bundles as `.nxb` assets, or the URL of a bundle JSON file:
 * ```json
 * { "version": "1.2.0", "download_url": "https://…/bundle.nxb", "description": "changelog" }
 * ```
 */
data class PatchSource(
    val id: String,
    val name: String,
    val url: String,
    /** Also consider GitHub pre-releases. */
    val prerelease: Boolean = false,
    /** Whether this source is enabled for catalog discovery and updates. */
    val enabled: Boolean = true,
    /** Provenance classification of this source. */
    val provenance: SourceProvenance = SourceProvenance.CUSTOM,
    /** Release version whose bundles are installed, null if none are. */
    val installedVersion: String? = null,
    /** Epoch timestamp of the last successful refresh. */
    val lastRefreshTime: Long = 0L,
    /** Error message from the last refresh attempt, if any. */
    val lastError: String? = null,
) {
    val githubRepository: String?
        get() = GITHUB_REPO.matchEntire(url.trim().removeSuffix("/").removeSuffix(".git"))?.groupValues?.get(1)

    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("url", url)
        .put("prerelease", prerelease)
        .put("enabled", enabled)
        .put("provenance", provenance.name)
        .put("installedVersion", installedVersion)
        .put("lastRefreshTime", lastRefreshTime)
        .put("lastError", lastError)

    companion object {
        private val GITHUB_REPO = Regex("""(?:https?://github\.com/)?([\w.-]+/[\w.-]+)""")

        fun fromJson(json: JSONObject): PatchSource {
            val url = json.getString("url")
            val provenanceName = json.optString("provenance")
            val provenance = runCatching { SourceProvenance.valueOf(provenanceName) }
                .getOrElse { SourceProvenance.fromUrl(url) }

            return PatchSource(
                id = json.getString("id"),
                name = json.getString("name"),
                url = url,
                prerelease = json.optBoolean("prerelease", false),
                enabled = json.optBoolean("enabled", true),
                provenance = provenance,
                installedVersion = json.optString("installedVersion").takeIf { it.isNotEmpty() && it != "null" },
                lastRefreshTime = json.optLong("lastRefreshTime", 0L),
                lastError = json.optString("lastError").takeIf { it.isNotEmpty() && it != "null" },
            )
        }

        fun create(
            name: String,
            url: String,
            prerelease: Boolean = false,
            provenance: SourceProvenance = SourceProvenance.fromUrl(url),
        ) = PatchSource(
            id = UUID.randomUUID().toString(),
            name = name.trim().ifEmpty { url.substringAfterLast('/') },
            url = url.trim(),
            prerelease = prerelease,
            enabled = true,
            provenance = provenance,
        )

        /** The unified NexFusion Patches repository (NexFusion, a092devs). */
        val default = PatchSource(
            id = "default",
            name = "NexFusion Patches",
            url = "a092devs/Nexfusion-Patches",
            provenance = SourceProvenance.NEXFUSION,
        )

        /** The community-requested NexFusion Extras repository (a092devs). */
        val extras = PatchSource(
            id = "extras",
            name = "NexFusion Extras",
            url = "a092devs/NexFusion-Extras",
            provenance = SourceProvenance.NEXFUSION,
        )

        /** The community NexFusion Patches repository (2eno). */
        val twoeno = PatchSource(
            id = "twoeno",
            name = "2eno NexFusion Patches",
            url = "2eno/NexFusion-Patches",
            provenance = SourceProvenance.COMMUNITY,
        )

        /** Suggestions available in the Add Source dialog. */
        val SUGGESTED_SOURCES: List<PatchSource> = listOf(twoeno)
        val PRESET_SOURCES = listOf(default, extras)

        /** Sorts NexFusion Patches first, NexFusion Extras second, then remaining sources alphabetically. */
        val DisplayComparator: Comparator<PatchSource> = compareBy(
            {
                when (it.id) {
                    default.id -> 0
                    extras.id -> 1
                    else -> 2
                }
            },
            { it.name.lowercase() },
            { it.id },
        )
    }
}

internal fun String.normalizedSha256OrNull(): String? =
    trim().removePrefix("sha256:").removePrefix("SHA256:").trim().lowercase()
        .takeIf { it.length == 64 && it.all { c -> c in '0'..'9' || c in 'a'..'f' } }

/** A release of a [PatchSource]. */
data class SourceRelease(
    val version: String,
    val changelog: String,
    val pageUrl: String?,
    /** File name to download URL of each bundle in the release. */
    val bundles: List<Pair<String, String>>,
    /** Optional expected SHA-256 hex digest keyed by bundle file name. */
    val bundleChecksums: Map<String, String> = emptyMap(),
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("version", version)
        put("changelog", changelog)
        put("pageUrl", pageUrl)
        val array = JSONArray()
        bundles.forEach { (name, downloadUrl) ->
            array.put(
                JSONObject()
                    .put("name", name)
                    .put("url", downloadUrl)
                    .apply { bundleChecksums[name]?.let { put("sha256", it) } },
            )
        }
        put("bundles", array)
    }

    companion object {
        fun fromJson(json: JSONObject): SourceRelease {
            val bundleArray = json.optJSONArray("bundles")
            val checksums = mutableMapOf<String, String>()
            val bundleList = if (bundleArray != null) {
                (0 until bundleArray.length()).mapNotNull { i ->
                    val obj = bundleArray.optJSONObject(i) ?: return@mapNotNull null
                    val name = obj.getString("name")
                    obj.optString("sha256", "").normalizedSha256OrNull()?.let { checksums[name] = it }
                    name to obj.getString("url")
                }
            } else emptyList()

            return SourceRelease(
                version = json.getString("version"),
                changelog = json.optString("changelog", ""),
                pageUrl = json.optString("pageUrl").takeIf { it.isNotEmpty() && it != "null" },
                bundles = bundleList,
                bundleChecksums = checksums,
            )
        }
    }
}

/** Persistent cache for source releases so metadata survives network failures and app restarts. */
class SourceReleaseCache(context: Context) {
    private val prefs = context.getSharedPreferences("sources_release_cache", Context.MODE_PRIVATE)

    fun get(sourceId: String): SourceRelease? {
        val raw = prefs.getString(sourceId, null) ?: return null
        return runCatching { SourceRelease.fromJson(JSONObject(raw)) }.getOrNull()
    }

    fun put(sourceId: String, release: SourceRelease) {
        prefs.edit().putString(sourceId, release.toJson().toString()).apply()
    }

    fun remove(sourceId: String) {
        prefs.edit().remove(sourceId).apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }
}

/** Persists the configured sources in the manager's own preferences. */
class SourceStore(context: Context) {
    private val prefs = context.getSharedPreferences("sources", Context.MODE_PRIVATE)

    fun all(): List<PatchSource> {
        val raw = prefs.getString(KEY, null)
        if (raw == null) {
            val initial = listOf(PatchSource.default, PatchSource.extras)
            prefs.edit().putBoolean(KEY_EXTRAS_SEEDED, true).apply()
            write(initial)
            return initial
        }
        val loaded = runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).map { PatchSource.fromJson(array.getJSONObject(it)) }
        }.getOrDefault(listOf(PatchSource.default, PatchSource.extras))

        val migrated = migrateSources(loaded).sortedWith(PatchSource.DisplayComparator)
        if (migrated != loaded) {
            write(migrated)
        }
        return migrated
    }

    private fun migrateSources(sources: List<PatchSource>): List<PatchSource> {
        val result = mutableListOf<PatchSource>()
        var defaultIncluded = false

        for (source in sources) {
            val repo = source.githubRepository
            val isDefaultRepo = source.id == "default" ||
                repo.equals("a092devs/Nexfusion-Patches", ignoreCase = true) ||
                repo.equals("a092devs/NexFusion", ignoreCase = true)
            if (isDefaultRepo) {
                if (!defaultIncluded) {
                    result.add(
                        PatchSource.default.copy(
                            installedVersion = source.installedVersion ?: PatchSource.default.installedVersion,
                            enabled = source.enabled,
                            lastRefreshTime = source.lastRefreshTime,
                            lastError = source.lastError,
                        )
                    )
                    defaultIncluded = true
                }
            } else {
                // Preserve all other user sources as-is without hardcoding or rewriting!
                result.add(source)
            }
        }

        if (!defaultIncluded) {
            result.add(0, PatchSource.default)
        }

        // One-time seed of NexFusion Extras for existing users upgrading; stays removed if user deletes it later.
        if (!prefs.getBoolean(KEY_EXTRAS_SEEDED, false)) {
            val hasExtras = result.any {
                it.id == PatchSource.extras.id ||
                    it.githubRepository.equals("a092devs/NexFusion-Extras", ignoreCase = true)
            }
            if (!hasExtras) {
                result.add(PatchSource.extras)
            }
            prefs.edit().putBoolean(KEY_EXTRAS_SEEDED, true).apply()
        }

        return result.distinctBy { it.id }
    }

    fun get(id: String) = all().find { it.id == id }

    fun save(source: PatchSource) = write(all().filter { it.id != source.id } + source)

    fun setEnabled(id: String, enabled: Boolean) {
        val updated = all().map { if (it.id == id) it.copy(enabled = enabled) else it }
        write(updated)
    }

    fun updateStatus(id: String, lastRefresh: Long, lastError: String?) {
        val updated = all().map {
            if (it.id == id) it.copy(lastRefreshTime = lastRefresh, lastError = lastError) else it
        }
        write(updated)
    }

    fun remove(id: String) = write(all().filter { it.id != id })

    private fun write(sources: List<PatchSource>) {
        val array = JSONArray()
        sources.sortedWith(PatchSource.DisplayComparator).forEach { array.put(it.toJson()) }
        prefs.edit().putString(KEY, array.toString()).apply()
    }

    private companion object {
        const val KEY = "sources"
        const val KEY_EXTRAS_SEEDED = "extras_seeded_v1"
    }
}

/** Fetches releases of patch sources. Blocking; call off the main thread. */
object SourceClient {
    const val BUNDLE_EXTENSION = ".nxb"

    fun parseReleaseVersion(tag: String, bundles: List<Pair<String, String>>, releaseName: String = ""): String {
        if (!tag.equals("beta", ignoreCase = true) &&
            !tag.equals("nightly", ignoreCase = true) &&
            !tag.equals("autobuild", ignoreCase = true)
        ) {
            if (tag.any { it.isDigit() }) return tag
        }
        for ((name, _) in bundles) {
            val match = Regex("""(?:nexfusion|bundle|patches)[-_]v?(\d+\.\d+\.\d+(?:[-_][a-zA-Z0-9.]+)?)\.nxb""", RegexOption.IGNORE_CASE).find(name)
                ?: Regex("""v?(\d+\.\d+\.\d+(?:[-_][a-zA-Z0-9.]+)?)\.nxb""", RegexOption.IGNORE_CASE).find(name)
            if (match != null) {
                return match.groupValues[1]
            }
        }
        val nameMatch = Regex("""v?(\d+\.\d+\.\d+(?:[-_][a-zA-Z0-9.]+)?(?:[-_]beta(?:\.\d+)?)?)""", RegexOption.IGNORE_CASE).find(releaseName)
        if (nameMatch != null) {
            return nameMatch.groupValues[1]
        }
        return tag
    }

    fun latestRelease(source: PatchSource, includePrerelease: Boolean = false): SourceRelease {
        val repository = source.githubRepository
        return if (repository != null && !source.url.contains("raw.githubusercontent.com")) {
            latestGitHubRelease(repository, source.prerelease || includePrerelease)
        } else {
            jsonRelease(source.url)
        }
    }

    private fun latestGitHubRelease(repository: String, prerelease: Boolean): SourceRelease {
        val apiResponse = runCatching {
            get("https://api.github.com/repos/$repository/releases?per_page=20")
        }
        if (apiResponse.isSuccess) {
            val result = runCatching { parseGitHubReleasesJson(apiResponse.getOrThrow(), repository, prerelease) }
            if (result.isSuccess && result.getOrNull() != null) {
                return result.getOrThrow()!!
            }
        }

        // Fallback: parse releases.atom and expanded_assets directly from github.com (immune to API rate limits)
        val fallbackResult = runCatching {
            fallbackFromAtom(repository, prerelease)
        }
        if (fallbackResult.isSuccess && fallbackResult.getOrNull() != null) {
            return fallbackResult.getOrThrow()!!
        }

        val primaryError = apiResponse.exceptionOrNull()
        val fallbackError = fallbackResult.exceptionOrNull()
        throw SourceException("Failed to fetch releases from $repository: ${primaryError?.message ?: fallbackError?.message}")
    }

    private fun parseGitHubReleasesJson(response: String, repository: String, prerelease: Boolean): SourceRelease? {
        val releases = JSONArray(response)
        val candidates = (0 until releases.length()).map { releases.getJSONObject(it) }
            .filter { !it.optBoolean("draft") }
            .filter { it.getJSONArray("assets").let { assets ->
                (0 until assets.length()).any { i -> assets.getJSONObject(i).getString("name").endsWith(BUNDLE_EXTENSION) }
            } }
            .sortedWith { r1, r2 ->
                val tag1 = r1.optString("tag_name", "")
                val tag2 = r2.optString("tag_name", "")
                if (tag1.equals("beta", ignoreCase = true) && !tag2.equals("beta", ignoreCase = true)) -1
                else if (tag2.equals("beta", ignoreCase = true) && !tag1.equals("beta", ignoreCase = true)) 1
                else VersionComparator.compare(tag2, tag1)
            }
        // Without a stable release, fall back to pre-releases, e.g. for projects still in alpha.
        val allowPrerelease = prerelease || candidates.none { !it.optBoolean("prerelease") }
        val compatibleCandidates = candidates.filter { isReleaseCompatible(it.optString("body", ""), it.optString("tag_name", ""), BuildConfig.VERSION_NAME) }
        val effectiveCandidates = compatibleCandidates.ifEmpty { candidates }

        for (release in effectiveCandidates) {
            if (release.optBoolean("prerelease") && !allowPrerelease) continue
            val assets = release.getJSONArray("assets")
            val assetObjects = (0 until assets.length()).map { assets.getJSONObject(it) }
                .filter { it.getString("name").endsWith(BUNDLE_EXTENSION) }
            val rawBundles = assetObjects.map { it.getString("name") to it.getString("browser_download_url") }
            val bundles = deduplicateBundleAssets(rawBundles)
            if (bundles.isEmpty()) continue
            val checksums = buildMap {
                for (asset in assetObjects) {
                    val name = asset.getString("name")
                    asset.optString("digest", "").normalizedSha256OrNull()?.let { put(name, it) }
                }
            }
            return SourceRelease(
                version = parseReleaseVersion(release.getString("tag_name"), bundles, release.optString("name", "")),
                changelog = release.optString("body"),
                pageUrl = release.optString("html_url"),
                bundles = bundles,
                bundleChecksums = checksums,
            )
        }
        return null
    }

    private fun fallbackFromAtom(repository: String, prerelease: Boolean): SourceRelease? {
        val atomXml = get("https://github.com/$repository/releases.atom")
        val entryRegex = Regex("""<entry>([\s\S]*?)</entry>""")
        val titleRegex = Regex("""<title>([^<]+)</title>""")
        val linkRegex = Regex("""<link[^>]*href="([^"]+)"""")
        val contentRegex = Regex("""<content[^>]*>([\s\S]*?)</content>""")

        data class AtomCandidate(val tag: String, val title: String, val body: String, val pageUrl: String, val isPrerelease: Boolean)

        val candidates = entryRegex.findAll(atomXml).mapNotNull { match ->
            val block = match.groupValues[1]
            val link = linkRegex.find(block)?.groupValues?.get(1).orEmpty()
            val title = titleRegex.find(block)?.groupValues?.get(1)?.trim().orEmpty()
            val tag = link.substringAfterLast("/releases/tag/", "").takeIf { it.isNotEmpty() }
                ?: title
            val isSpecialPre = tag.equals("autobuild", ignoreCase = true) || tag.equals("nightly", ignoreCase = true) || tag.equals("beta", ignoreCase = true)
            if (tag.isEmpty() || (!isSpecialPre && VersionComparator.compare(tag, "0.0.0") <= 0)) return@mapNotNull null
            val content = cleanChangelog(contentRegex.find(block)?.groupValues?.get(1).orEmpty())
            val isPre = tag.contains('-') || isSpecialPre
            AtomCandidate(tag, title, content, link, isPre)
        }.sortedWith { a, b ->
            val isPreA = a.tag.equals("autobuild", ignoreCase = true) || a.tag.equals("nightly", ignoreCase = true) || a.tag.equals("beta", ignoreCase = true)
            val isPreB = b.tag.equals("autobuild", ignoreCase = true) || b.tag.equals("nightly", ignoreCase = true) || b.tag.equals("beta", ignoreCase = true)
            if (isPreA && !isPreB) -1
            else if (isPreB && !isPreA) 1
            else VersionComparator.compare(b.tag, a.tag)
        }.toList()

        val allowPrerelease = prerelease || candidates.none { !it.isPrerelease }
        val compatibleCandidates = candidates.filter { isReleaseCompatible(it.body, it.tag, BuildConfig.VERSION_NAME) }
        val effectiveCandidates = compatibleCandidates.ifEmpty { candidates }

        for (candidate in effectiveCandidates) {
            if (candidate.isPrerelease && !allowPrerelease) continue
            val expandedAssets = runCatching {
                get("https://github.com/$repository/releases/expanded_assets/${candidate.tag}")
            }.getOrNull() ?: continue

            val rawBundles = Regex("""href="(/[^"]+/releases/download/[^"]+?\.nxb)"""").findAll(expandedAssets)
                .map { match ->
                    val url = "https://github.com" + match.groupValues[1]
                    val name = url.substringAfterLast('/')
                    name to url
                }.toList()

            val bundles = deduplicateBundleAssets(rawBundles)
            if (bundles.isEmpty()) continue

            return SourceRelease(
                version = parseReleaseVersion(candidate.tag, bundles, candidate.title),
                changelog = candidate.body,
                pageUrl = candidate.pageUrl,
                bundles = bundles,
            )
        }
        return null
    }

    private fun isReleaseCompatible(release: JSONObject, managerVersion: String): Boolean =
        isReleaseCompatible(release.optString("body", ""), release.optString("tag_name", ""), managerVersion)

    private fun isReleaseCompatible(body: String, tagName: String, managerVersion: String): Boolean {
        val cleanManager = managerVersion.trim().removePrefix("v").removePrefix("V").trim()
        val managerSeries = cleanManager.split('.').take(2).joinToString(".")

        // 1. Explicit metadata in release notes
        val minManagerMatch = Regex("""(?:min[-_]manager(?:[-_]version)?|compatible[-_]manager)\s*[:=]\s*([0-9.]+)""", RegexOption.IGNORE_CASE)
            .find(body)?.groupValues?.get(1)
        if (minManagerMatch != null) {
            if (VersionComparator.compare(cleanManager, minManagerMatch) < 0) return false
        }

        val seriesMatch = Regex("""(?:compat(?:ibility)?[-_]series|manager[-_]series)\s*[:=]\s*([0-9.]+)""", RegexOption.IGNORE_CASE)
            .find(body)?.groupValues?.get(1)
        if (seriesMatch != null) {
            val seriesCmp = VersionComparator.compare(seriesMatch, managerSeries)
            if (seriesCmp != 0) return false
        }

        // 2. Coordinated versioning convention:
        // If release tag follows semantic versioning X.Y.Z, check if it targets a higher manager series
        val cleanTag = tagName.trim().removePrefix("v").removePrefix("V").trim()
        val tagSegments = cleanTag.split('.')
        if (tagSegments.size >= 3 && tagSegments.all { it.takeWhile { c -> c.isDigit() }.isNotEmpty() }) {
            val tagSeries = tagSegments.take(2).joinToString(".")
            if (VersionComparator.compare(tagSeries, managerSeries) > 0) {
                return false
            }
        }

        return true
    }

    private fun deduplicateBundleAssets(assets: List<Pair<String, String>>): List<Pair<String, String>> {
        val byBase = mutableMapOf<String, Pair<String, String>>()
        for (asset in assets) {
            val name = asset.first.removeSuffix(BUNDLE_EXTENSION)
            val baseName = name.split('-').first()
            val existing = byBase[baseName]
            if (existing == null) {
                byBase[baseName] = asset
            } else {
                if (name.contains('-') && !existing.first.contains('-')) {
                    byBase[baseName] = asset
                }
            }
        }
        return byBase.values.toList()
    }

    private fun jsonRelease(url: String): SourceRelease {
        val json = JSONObject(get(url))
        val downloadUrl = json.optString("download_url").takeIf { it.isNotEmpty() }
            ?: throw SourceException("$url has no download_url")
        requireHttps(downloadUrl)
        val bundleName = downloadUrl.substringAfterLast('/')
        val sha256 = json.optString("sha256", "").normalizedSha256OrNull()
        return SourceRelease(
            version = json.optString("version", downloadUrl),
            changelog = json.optString("description"),
            pageUrl = null,
            bundles = listOf(bundleName to downloadUrl),
            bundleChecksums = if (sha256 != null) mapOf(bundleName to sha256) else emptyMap(),
        )
    }

    private const val MAX_TEXT_BYTES = 2 * 1024 * 1024L
    const val MAX_BUNDLE_BYTES = 150 * 1024 * 1024L
    private const val MAX_REDIRECTS = 5

    fun requireHttps(url: String) {
        val uri = runCatching { java.net.URI(url.trim()) }.getOrNull()
            ?: throw SourceException("Invalid URL: $url")
        if (!uri.scheme.equals("https", ignoreCase = true) || uri.host.isNullOrBlank()) {
            throw SourceException("Only HTTPS URLs are allowed: $url")
        }
    }

    fun get(url: String): String {
        val conn = open(url)
        val len = conn.contentLengthLong
        if (len > MAX_TEXT_BYTES) {
            conn.disconnect()
            throw SourceException("Response too large ($len bytes) from $url")
        }
        return conn.inputStream.use { input ->
            val out = java.io.ByteArrayOutputStream()
            val buf = ByteArray(DEFAULT_BUFFER_SIZE)
            var total = 0L
            while (true) {
                val read = input.read(buf)
                if (read < 0) break
                total += read
                if (total > MAX_TEXT_BYTES) {
                    throw SourceException("Response exceeded $MAX_TEXT_BYTES bytes from $url")
                }
                out.write(buf, 0, read)
            }
            out.toByteArray().decodeToString()
        }
    }

    fun open(url: String): HttpURLConnection {
        var current = url.trim()
        repeat(MAX_REDIRECTS + 1) {
            requireHttps(current)
            val connection = URL(current).openConnection() as HttpURLConnection
            connection.instanceFollowRedirects = false
            connection.connectTimeout = 15_000
            connection.readTimeout = 30_000
            connection.setRequestProperty("User-Agent", "NexFusion/${BuildConfig.VERSION_NAME}")
            if (current.startsWith("https://api.github.com/")) {
                connection.setRequestProperty("Accept", "application/vnd.github+json")
            }
            val code = connection.responseCode
            if (code in 300..399) {
                val location = connection.getHeaderField("Location")
                connection.disconnect()
                if (location.isNullOrBlank()) {
                    throw SourceException("Redirect without Location header for $current")
                }
                current = java.net.URI(current).resolve(location).toString()
                return@repeat
            }
            if (code !in 200..299) {
                connection.disconnect()
                throw SourceException("HTTP $code for $current")
            }
            return connection
        }
        throw SourceException("Too many redirects for $url")
    }
}

class SourceException(message: String) : Exception(message)

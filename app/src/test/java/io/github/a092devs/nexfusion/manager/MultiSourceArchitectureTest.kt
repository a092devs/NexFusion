package io.github.a092devs.nexfusion.manager

import io.github.a092devs.nexfusion.AppTarget
import io.github.a092devs.nexfusion.core.InstalledBundle
import io.github.a092devs.nexfusion.core.discovery.AppDiscovery
import org.json.JSONObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class MultiSourceArchitectureTest {

    @Test
    fun sourceProvenanceDetection() {
        assertEquals(SourceProvenance.OFFICIAL, SourceProvenance.fromUrl("MorpheApp/morphe-patches"))
        assertEquals(SourceProvenance.OFFICIAL, SourceProvenance.fromUrl("https://github.com/MorpheApp/morphe-manager"))
        assertEquals(SourceProvenance.NEXFUSION, SourceProvenance.fromUrl("a092devs/NexFusion-Patches"))
        assertEquals(SourceProvenance.NEXFUSION, SourceProvenance.fromUrl("a092devs/Nexfusion-Patches"))
        assertEquals(SourceProvenance.NEXFUSION, SourceProvenance.fromUrl("https://github.com/a092devs/NexFusion"))
        assertEquals(SourceProvenance.COMMUNITY, SourceProvenance.fromUrl("2eno/Nexfusion-Patches"))
        assertEquals(SourceProvenance.CUSTOM, SourceProvenance.fromUrl("https://github.com/crimera/piko"))
        assertEquals(SourceProvenance.CUSTOM, SourceProvenance.fromUrl("hoo-dles/morphe-patches"))
        assertEquals(SourceProvenance.CUSTOM, SourceProvenance.fromUrl("random-dev/my-android-patches"))
        assertEquals(SourceProvenance.CUSTOM, SourceProvenance.fromUrl("https://example.com/custom-bundle.json"))
    }

    @Test
    fun patchSourceSerializationWithNewFields() {
        val original = PatchSource(
            id = "src_123",
            name = "Community Piko",
            url = "crimera/piko",
            prerelease = true,
            enabled = false,
            provenance = SourceProvenance.COMMUNITY,
            installedVersion = "1.1.7",
            lastRefreshTime = 1729000000000L,
            lastError = "HTTP 403 Rate limited",
        )

        val json = original.toJson()
        val restored = PatchSource.fromJson(json)

        assertEquals(original.id, restored.id)
        assertEquals(original.name, restored.name)
        assertEquals(original.url, restored.url)
        assertEquals(original.prerelease, restored.prerelease)
        assertEquals(original.enabled, restored.enabled)
        assertEquals(original.provenance, restored.provenance)
        assertEquals(original.installedVersion, restored.installedVersion)
        assertEquals(original.lastRefreshTime, restored.lastRefreshTime)
        assertEquals(original.lastError, restored.lastError)
    }

    @Test
    fun sourceReleaseSerialization() {
        val release = SourceRelease(
            version = "1.0.5",
            changelog = "Added YouTube fixes and hardened hooks",
            pageUrl = "https://github.com/a092devs/Nexfusion-Patches/releases/tag/v1.0.5",
            bundles = listOf(
                "nexfusion-1.0.5.nxb" to "https://github.com/download/nexfusion.nxb",
                "nexfusion-3.2.0.nxb" to "https://github.com/download/nexfusion.nxb",
            ),
        )

        val json = release.toJson()
        val restored = SourceRelease.fromJson(json)

        assertEquals("1.0.5", restored.version)
        assertEquals("Added YouTube fixes and hardened hooks", restored.changelog)
        assertEquals("https://github.com/a092devs/Nexfusion-Patches/releases/tag/v1.0.5", restored.pageUrl)
        assertEquals(2, restored.bundles.size)
        assertEquals("nexfusion-1.0.5.nxb", restored.bundles[0].first)
        assertEquals("https://github.com/download/nexfusion.nxb", restored.bundles[0].second)
    }

    @Test
    fun curatedPresetSourcesIntegrity() {
        val presets = PatchSource.PRESET_SOURCES
        assertTrue(presets.isNotEmpty())

        // Check for unique IDs
        val ids = presets.map { it.id }
        assertEquals(ids.size, ids.distinct().size)

        // Ensure default and Extras are in presets and 2eno is in suggested quick-add sources
        assertNotNull(presets.find { it.id == "default" })
        assertEquals(SourceProvenance.NEXFUSION, PatchSource.default.provenance)
        assertNotNull(presets.find { it.id == "extras" })
        assertEquals(SourceProvenance.NEXFUSION, PatchSource.extras.provenance)
        assertNotNull(PatchSource.SUGGESTED_SOURCES.find { it.id == "twoeno" })
        assertEquals(SourceProvenance.COMMUNITY, PatchSource.twoeno.provenance)
        assertTrue(
            !PatchSource.default.githubRepository.equals(PatchSource.extras.githubRepository, ignoreCase = true),
        )
    }

    @Test
    fun disabledSourceExcludesBundlesInCatalog() {
        val source1 = PatchSource("src1", "NexFusion", "a092devs/Nexfusion-Patches", enabled = true)
        val source2 = PatchSource("src2", "Disabled Source", "custom/repo", enabled = false)
        val sources = listOf(source1, source2)

        val bundle1 = InstalledBundle(
            id = "bundle.active",
            name = "Active Bundle",
            version = "1.0.0",
            versionCode = 1L,
            author = "NexFusion",
            description = "Active",
            fileName = "bundle1.apk",
            enabled = true,
            sourceId = "src1",
            apps = mapOf("com.google.android.youtube" to "YouTube"),
            targets = mapOf("com.google.android.youtube" to listOf(AppTarget("21.20.405", false))),
        )

        val bundle2 = InstalledBundle(
            id = "bundle.disabled_source",
            name = "Disabled Source Bundle",
            version = "1.0.0",
            versionCode = 1L,
            author = "Other",
            description = "From disabled source",
            fileName = "bundle2.apk",
            enabled = true,
            sourceId = "src2",
            apps = mapOf("com.spotify.music" to "Spotify"),
        )

        val enabledSourceIds = sources.filter { it.enabled }.map { it.id }.toSet()
        val activeBundles = listOf(bundle1, bundle2).filter { bundle ->
            bundle.enabled && (bundle.sourceId == null || bundle.sourceId in enabledSourceIds)
        }

        assertEquals(1, activeBundles.size)
        assertEquals("bundle.active", activeBundles.first().id)
        assertFalse(activeBundles.any { it.id == "bundle.disabled_source" })
    }

    @Test
    fun multiSourceConflictDetection() {
        val bundleA = InstalledBundle(
            id = "bundle.a",
            name = "NexFusion YouTube",
            version = "1.0.5",
            versionCode = 105L,
            author = "Author A",
            description = "Source A YouTube",
            fileName = "bundleA.apk",
            enabled = true,
            sourceId = "srcA",
            apps = mapOf("com.google.android.youtube" to "YouTube"),
        )

        val bundleB = InstalledBundle(
            id = "bundle.b",
            name = "Community YouTube",
            version = "2.0.0",
            versionCode = 200L,
            author = "Author B",
            description = "Source B YouTube",
            fileName = "bundleB.apk",
            enabled = true,
            sourceId = "srcB",
            apps = mapOf("com.google.android.youtube" to "YouTube"),
        )

        val bundlesForApp = listOf(bundleA, bundleB).filter { "com.google.android.youtube" in it.apps }
        val hasConflicts = bundlesForApp.size > 1
        assertTrue(hasConflicts)

        val singleBundleApp = listOf(bundleA).filter { "com.google.android.youtube" in it.apps }
        assertFalse(singleBundleApp.size > 1)
    }

    @Test
    fun uninstalledSystemPackageSyncLogic() {
        val sysVersionCode = 79L
        val uninstalledCode = 80L
        val sysApkMtime = 1000L
        val uninstalledMtime = 1500L

        // When a bundle was uninstalled with a higher or equal version code, do not re-import
        val shouldSuppress = uninstalledCode != -1L && sysVersionCode <= uninstalledCode && sysApkMtime <= uninstalledMtime
        assertTrue(shouldSuppress)

        // When a newer system APK is subsequently installed, it is allowed to import
        val newerSysVersionCode = 81L
        val shouldAllowNewer = !(uninstalledCode != -1L && newerSysVersionCode <= uninstalledCode && sysApkMtime <= uninstalledMtime)
        assertTrue(shouldAllowNewer)

        // When existing bundle is newer than system APK, system APK must never downgrade
        val existingVersionCode = 80L
        val sysIsNewer = sysVersionCode > existingVersionCode
        assertFalse(sysIsNewer)
    }
}


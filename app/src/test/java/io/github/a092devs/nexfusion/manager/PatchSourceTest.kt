package io.github.a092devs.nexfusion.manager

import io.github.a092devs.nexfusion.core.InstalledBundle
import io.github.a092devs.nexfusion.updates.AppUpdateChecker
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PatchSourceTest {
    private fun repo(url: String) = PatchSource.create("test", url).githubRepository

    @Test
    fun githubRepository() {
        assertEquals("a092devs/NexFusion", repo("a092devs/NexFusion"))
        assertEquals("a092devs/NexFusion", repo("https://github.com/a092devs/NexFusion"))
        assertEquals("a092devs/NexFusion", repo("https://github.com/a092devs/NexFusion/"))
        assertEquals("a092devs/NexFusion", repo(" https://github.com/a092devs/NexFusion.git "))
        assertEquals("some.org/patches_x", repo("some.org/patches_x"))
    }

    @Test
    fun jsonSourceIsNotARepository() {
        assertNull(repo("https://example.com/patches-bundle.json"))
        assertNull(repo("https://github.com/a092devs/NexFusion/releases/latest"))
    }

    @Test
    fun versionCodeOfTag() {
        assertEquals(12, AppUpdateChecker.versionCodeOf("3.0.12"))
        assertEquals(6, AppUpdateChecker.versionCodeOf("3.0.6-alpha"))
        assertEquals(7, AppUpdateChecker.versionCodeOf("v3.0.7"))
        assertEquals(0, AppUpdateChecker.versionCodeOf("autobuild"))
    }

    @Test
    fun parseReleaseVersionExtractsSemverFromBundleAsset() {
        assertEquals(
            "4.2.2",
            SourceClient.parseReleaseVersion("beta", listOf("nexfusion-4.2.2.nxb" to "https://..."))
        )
        assertEquals(
            "4.2.2",
            SourceClient.parseReleaseVersion("4.2.2", listOf("nexfusion-4.2.2.nxb" to "https://..."))
        )
        assertEquals(
            "1.2.3",
            SourceClient.parseReleaseVersion("beta", listOf("bundle-1.2.3.nxb" to "https://..."))
        )
        assertEquals(
            "4.2.2-rc.1",
            SourceClient.parseReleaseVersion("beta", listOf("nexfusion-4.2.2-rc.1.nxb" to "https://..."))
        )
        assertEquals(
            "unknown",
            SourceClient.parseReleaseVersion("unknown", emptyList())
        )
    }

    @Test
    fun sourceDisplayComparatorPinsDefaultFirstThenAlphabetical() {
        val alpha = PatchSource.create("Alpha Patches", "example/alpha")
        val zeta = PatchSource.create("zeta Patches", "example/zeta")
        val beta = PatchSource.create("Beta Patches", "example/beta")
        val sorted = listOf(zeta, alpha, PatchSource.default, beta)
            .sortedWith(PatchSource.DisplayComparator)

        assertEquals(
            listOf(PatchSource.default.id, alpha.id, beta.id, zeta.id),
            sorted.map { it.id },
        )
    }

    @Test
    fun bundleDisplayComparatorPinsDefaultSourceFirstThenAlphabetical() {
        fun bundle(id: String, name: String, sourceId: String?) = InstalledBundle(
            id = id,
            name = name,
            version = "1.0.0",
            versionCode = 1L,
            author = "test",
            description = "",
            fileName = "$id.nxb",
            enabled = true,
            sourceId = sourceId,
            apps = emptyMap(),
        )

        val alpha = bundle("com.example.alpha", "Alpha Bundle", "community-1")
        val imported = bundle("com.example.imported", "Aaa Imported", null)
        val nexfusion = bundle("com.example.nf", "NexFusion Patches", PatchSource.default.id)
        val spoofed = bundle("com.example.spoof", "000 NexFusion Patches", "community-2")
        val sorted = listOf(alpha, spoofed, imported, nexfusion)
            .sortedWith(InstalledBundle.DisplayComparator)

        assertEquals(
            listOf(nexfusion.id, spoofed.id, imported.id, alpha.id),
            sorted.map { it.id },
        )
    }
}

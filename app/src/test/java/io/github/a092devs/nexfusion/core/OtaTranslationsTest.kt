package io.github.a092devs.nexfusion.core

import io.github.a092devs.nexfusion.updates.AppPreferenceNames
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class OtaTranslationsTest {

    @Test
    fun parseIndexJsonExtractsLanguages() {
        val raw = """
            {
              "version": 1,
              "languages": [
                { "code": "en", "name": "English", "file": "app/en.json" },
                { "code": "es", "name": "Español", "file": "app/es.json" }
              ]
            }
        """.trimIndent()
        val parsed = OtaTranslations.parseIndexJson(raw)
        assertEquals(2, parsed.size)
        assertEquals("es", parsed[1].code)
        assertEquals("Español", parsed[1].name)
        assertEquals("app/es.json", parsed[1].file)
    }

    @Test
    fun parseLanguageJsonReadsFlatMapAndIgnoresEmpty() {
        val raw = """
            {
              "nav_home": "Inicio",
              "nav_settings": "Ajustes",
              "empty_key": ""
            }
        """.trimIndent()
        val map = OtaTranslations.parseLanguageJson(raw)
        assertEquals(2, map.size)
        assertEquals("Inicio", map["nav_home"])
        assertEquals("Ajustes", map["nav_settings"])
        assertTrue("empty_key" !in map)
    }

    @Test
    fun normalizeLanguageAcceptsOtaLanguages() {
        val otaSupported = listOf("en", "ar", "hi", "zh-CN", "es")
        assertEquals("es", AppPreferenceNames.normalizeLanguage("es", otaSupported))
        assertEquals("zh-CN", AppPreferenceNames.normalizeLanguage("zh-rCN", otaSupported))
    }
}

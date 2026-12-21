package com.example

import com.example.data.model.Canto
import com.example.data.model.Estrofa
import com.example.search.HymnSearchEngine
import com.example.search.SearchMatchType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HymnSearchEngineTest {

    private val sampleCantos = listOf(
        Canto(
            id = 1,
            numero = "1",
            numeroBase = 1,
            titulo = "HE AQUÍ QUE TU ERES HERMOSO",
            letra_completa = listOf(
                Estrofa("1", "He aquí que tu eres hermoso,\nOh Redentor Jesús, mi bienhechor!", false),
                Estrofa("Coro", "Cantar de los cantares,\nCanta su pueblo;\nEres hermoso, santo Cordero.", true)
            ),
            tags = listOf("adoracion", "amor de dios"),
            favoritos = false,
            veces_usado = 0
        ),
        Canto(
            id = 45,
            numero = "45",
            numeroBase = 45,
            titulo = "HERMOSA ES LA SANTIDAD",
            letra_completa = listOf(
                Estrofa("1", "Hermosa es la santidad de nuestro Salvador,\nPara gloria mía cantaré con amor.", false),
                Estrofa("Coro", "Gloria, gloria al Señor Jesús.", true)
            ),
            tags = listOf("adoracion", "santidad"),
            favoritos = false,
            veces_usado = 0
        ),
        Canto(
            id = 145,
            numero = "145",
            numeroBase = 145,
            titulo = "GLORIA AL CORDERO",
            letra_completa = listOf(
                Estrofa("1", "Cantemos todos hoy con gran fervor,\nDando loor al santo Redentor.", false)
            ),
            tags = listOf("alabanza"),
            favoritos = false,
            veces_usado = 0
        )
    )

    private val index = HymnSearchEngine.buildIndex(sampleCantos)

    @Test
    fun exactNumberSearchPutsNumberFirst() {
        val resp = HymnSearchEngine.search("45", index)
        assertFalse(resp.isSemanticFallback)
        assertTrue(resp.results.isNotEmpty())
        assertEquals("45", resp.results.first().canto.numero)
        assertEquals(SearchMatchType.EXACT_NUMBER, resp.results.first().matchType)
    }

    @Test
    fun partialCaseAccentInsensitiveTitleSearchWorks() {
        val resp = HymnSearchEngine.search("hermosa", index)
        assertFalse(resp.isSemanticFallback)
        assertTrue(resp.results.any { it.canto.numero == "45" && it.matchType == SearchMatchType.PARTIAL_TITLE })
    }

    @Test
    fun unorderedPhraseSearchFindsReorderedLyrics() {
        val resp = HymnSearchEngine.search("para mi gloria", index)
        assertFalse(resp.isSemanticFallback)
        assertTrue(resp.results.any { it.canto.numero == "45" && it.matchType == SearchMatchType.PHRASE_MATCH })
    }

    @Test
    fun fuzzyTypoSearchToleratesOneOrTwoErrors() {
        val resp = HymnSearchEngine.search("glroia", index)
        assertFalse(resp.isSemanticFallback)
        assertTrue(resp.results.isNotEmpty())
    }

    @Test
    fun noExactMatchReturnsSemanticFallbackAndThreeSuggestions() {
        val resp = HymnSearchEngine.search("misericordia perdon sangre", index)
        assertTrue(resp.isSemanticFallback)
        assertTrue(resp.results.isNotEmpty())
        assertEquals(3, resp.didYouMeanSuggestions.size)
    }

    @Test
    fun suffixedHymnFormatterAndFallbackWorkCorrectly() {
        assertEquals("315-A", com.example.data.model.HymnNumberFormatter.formatNumber(315, "a"))
        assertEquals("315", com.example.data.model.HymnNumberFormatter.formatNumber(315, ""))
        assertEquals("A", com.example.data.model.HymnNumberFormatter.extractSuffixFromDocId("hymn-315-A"))
        assertEquals("B", com.example.data.model.HymnNumberFormatter.extractSuffixFromDocId("hymn-315-b"))
        assertEquals("", com.example.data.model.HymnNumberFormatter.extractSuffixFromDocId("hymn-315"))
        assertEquals(315 to "A", com.example.data.model.HymnNumberFormatter.resolveNumberAndSuffix("315", null, "hymn-315-A"))
        assertEquals(315 to "B", com.example.data.model.HymnNumberFormatter.parseNumericQuery("315-B"))
        assertEquals(315 to "A", com.example.data.model.HymnNumberFormatter.parseNumericQuery("315A"))
        assertEquals(315 to "A", com.example.data.model.HymnNumberFormatter.parseNumericQuery("315 A"))
        assertEquals(315 to null, com.example.data.model.HymnNumberFormatter.parseNumericQuery("315"))
        assertEquals("/himnos/315-A.mp3", com.example.data.model.HymnNumberFormatter.buildFallbackAudioPath("hymns", 315, "A"))
        assertEquals("/himnos/315.mp3", com.example.data.model.HymnNumberFormatter.buildFallbackAudioPath("hymns", 315, ""))
    }

    @Test
    fun suffixedVariantsSearchAndSortInOrder() {
        val variants = listOf(
            Canto(
                id = 316,
                docId = "hymn-316",
                numero = "316",
                numeroBase = 316,
                numberSuffix = "",
                titulo = "CANTO TRES DIECISEIS",
                letra_completa = listOf(Estrofa("1", "Letra del 316", false)),
                tags = emptyList(),
                favoritos = false,
                veces_usado = 0
            ),
            Canto(
                id = 3152,
                docId = "hymn-315-B",
                numero = "315-B",
                numeroBase = 315,
                numberSuffix = "B",
                titulo = "CUANDO LOS SIERVOS",
                letra_completa = listOf(Estrofa("1", "Cuando los siervos cantan", false)),
                tags = emptyList(),
                favoritos = false,
                veces_usado = 0
            ),
            Canto(
                id = 314,
                docId = "hymn-314",
                numero = "314",
                numeroBase = 314,
                numberSuffix = "",
                titulo = "CANTO TRES CATORCE",
                letra_completa = listOf(Estrofa("1", "Letra del 314", false)),
                tags = emptyList(),
                favoritos = false,
                veces_usado = 0
            ),
            Canto(
                id = 3151,
                docId = "hymn-315-A",
                numero = "315-A",
                numeroBase = 315,
                numberSuffix = "A",
                titulo = "UNA NOCHE SOÑABA",
                letra_completa = listOf(Estrofa("1", "Una noche soñaba con el Señor", false)),
                tags = emptyList(),
                favoritos = false,
                veces_usado = 0
            )
        )
        val sorted = variants.sortedWith(compareBy<Canto> { it.numeroBase }.thenBy { it.numberSuffix })
        assertEquals(listOf("314", "315-A", "315-B", "316"), sorted.map { it.displayNumber })

        val varIndex = HymnSearchEngine.buildIndex(sorted)

        val q315 = HymnSearchEngine.search("315", varIndex)
        assertEquals(listOf("315-A", "315-B"), q315.results.map { it.canto.displayNumber })

        for (q in listOf("315-A", "315A", "315 A", "315-a")) {
            val res = HymnSearchEngine.search(q, varIndex)
            assertTrue("Query $q should find 315-A", res.results.isNotEmpty())
            assertEquals("hymn-315-A", res.results.first().canto.docId)
            assertEquals(SearchMatchType.EXACT_NUMBER, res.results.first().matchType)
        }

        val q315b = HymnSearchEngine.search("315B", varIndex)
        assertEquals("hymn-315-B", q315b.results.first().canto.docId)
    }

    @Test
    fun announcementStoryValidityChecksActiveAndExpiration() {
        val now = 1_750_000_000_000L
        val activeFuture = com.example.data.model.AnnouncementStory(
            id = "a1",
            mediaType = "text",
            text = "Aviso vigente",
            isActive = true,
            expiresAtMillis = now + 60_000L
        )
        val expired = activeFuture.copy(id = "a2", expiresAtMillis = now - 1_000L)
        val inactive = activeFuture.copy(id = "a3", isActive = false)

        assertTrue(activeFuture.isCurrentlyValid(now))
        assertFalse(expired.isCurrentlyValid(now))
        assertFalse(inactive.isCurrentlyValid(now))
    }
}

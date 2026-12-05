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
}

package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.Canto
import com.example.data.model.HimnarioBundleJson
import com.example.search.HymnSearchEngine
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Cantar de Cantares", appName)
    }

    @Test
    fun `bundled himnario json loads all 635 hymns and searches under 300ms`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val json = context.assets.open("himnario.json").bufferedReader().use { it.readText() }
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val bundle = moshi.adapter(HimnarioBundleJson::class.java).fromJson(json)
        assertNotNull(bundle)
        assertNotNull(bundle?.portada)
        assertEquals(635, bundle?.cantos?.size)

        val cantos = bundle!!.cantos.map { cj ->
            val baseNum = Regex("""\d+""").find(cj.numero)?.value?.toIntOrNull() ?: cj.id
            Canto(
                id = cj.id,
                numero = cj.numero,
                numeroBase = baseNum,
                titulo = cj.titulo,
                letra_completa = cj.letra_completa,
                tags = cj.tags,
                favoritos = cj.favoritos,
                veces_usado = cj.veces_usado
            )
        }
        val index = HymnSearchEngine.buildIndex(cantos)

        val numResp = HymnSearchEngine.search("45", index)
        assertEquals("45", numResp.results.first().canto.numero)
        assertTrue("Expected < 300ms, got ${numResp.elapsedMs}ms", numResp.elapsedMs < 300L)

        val wordResp = HymnSearchEngine.search("gloria", index)
        assertTrue(wordResp.results.size > 10)
        assertTrue("Expected < 300ms, got ${wordResp.elapsedMs}ms", wordResp.elapsedMs < 300L)

        val phraseResp = HymnSearchEngine.search("para mi gloria", index)
        assertTrue(phraseResp.results.isNotEmpty())
        assertTrue("Expected < 300ms, got ${phraseResp.elapsedMs}ms", phraseResp.elapsedMs < 300L)
    }
}

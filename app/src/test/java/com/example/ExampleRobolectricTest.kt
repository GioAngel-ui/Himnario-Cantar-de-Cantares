package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.Canto
import com.example.data.model.HimnarioBundleJson
import com.example.search.HymnSearchEngine
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        assertEquals("Himnario EBP", appName)
    }

    @Test
    fun `bundled himnario json loads 637 hymns, 26 estribillos, info inicial, and clean orthography under 300ms`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val json = context.assets.open("himnario.json").bufferedReader().use { it.readText() }
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val bundle = moshi.adapter(HimnarioBundleJson::class.java).fromJson(json)
        assertNotNull(bundle)
        assertNotNull(bundle?.portada)
        assertEquals(2, bundle?.version)
        assertEquals(637, bundle?.cantos?.size)
        assertEquals(26, bundle?.estribillos?.size)
        assertNotNull(bundle?.informacion_inicial)

        val info = bundle!!.informacion_inicial!!
        assertEquals(31, info.zonas.size)
        assertEquals("La Península de Yucatán", info.zonas[12].nombre)
        assertEquals("Estado de Jalisco", info.zonas[26].nombre)
        assertEquals(5, info.secciones_doctrinales.size)
        assertTrue(info.colofon_estribillos.contains("Espíritu Santo"))

        val est17 = bundle.estribillos.first { it.numero == 17 }
        assertTrue(est17.letra.contains("tierra santa es"))
        assertFalse(est17.letra.contains("tierrra"))

        val c518 = bundle.cantos.first { it.numero == "518" }
        assertTrue(c518.letra_completa.first().texto.contains("inmortal"))
        assertFalse(c518.letra_completa.first().texto.contains("inmoral"))

        val c536 = bundle.cantos.first { it.numero == "536" }
        assertEquals("NO TE DÉ TEMOR HABLAR DE CRISTO", c536.titulo)

        assertTrue(bundle.portada!!.creditos_app.contains("Giovanni Angel Iturralde"))
        assertTrue(bundle.portada!!.nota_adicional.isEmpty())

        val cantos = bundle.cantos.map { cj ->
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

        val h476 = HymnSearchEngine.search("476", index)
        assertEquals("476", h476.results.first().canto.numero)
        assertEquals("NADA ME AFLIGE", h476.results.first().canto.titulo)
        assertTrue("Expected < 300ms, got ${h476.elapsedMs}ms", h476.elapsedMs < 300L)

        val h485 = HymnSearchEngine.search("485", index)
        assertEquals("485", h485.results.first().canto.numero)
        assertEquals("YO ESPERO LA VICTORIA", h485.results.first().canto.titulo)
        assertTrue("Expected < 300ms, got ${h485.elapsedMs}ms", h485.elapsedMs < 300L)

        val wordResp = HymnSearchEngine.search("gloria", index)
        assertTrue(wordResp.results.size > 10)
        assertTrue("Expected < 300ms, got ${wordResp.elapsedMs}ms", wordResp.elapsedMs < 300L)

        val phraseResp = HymnSearchEngine.search("para mi gloria", index)
        assertTrue(phraseResp.results.isNotEmpty())
        assertTrue("Expected < 300ms, got ${phraseResp.elapsedMs}ms", phraseResp.elapsedMs < 300L)
    }
}

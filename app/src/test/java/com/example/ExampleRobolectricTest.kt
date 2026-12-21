package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.HimnarioDatabase
import com.example.data.local.HymnPlaylistEntity
import com.example.data.local.HymnPlaylistItemEntity
import com.example.data.model.Canto
import com.example.data.model.Corito
import com.example.data.model.Estribillo
import com.example.data.model.Estrofa
import com.example.data.model.HimnarioBundleJson
import com.example.data.model.HymnNumberFormatter
import com.example.data.model.RemoteAppTheme
import com.example.data.preferences.AppThemePalette
import com.example.data.remote.model.FirestoreDocParsers
import com.example.data.remote.model.RemoteHymnDoc
import com.example.data.remote.model.RemoteStanza
import com.example.search.HymnSearchEngine
import com.example.ui.share.ShareBackgroundStyle
import com.example.ui.share.ShareImageRenderer
import com.example.ui.theme.colorSchemeForPalette
import com.example.ui.theme.colorSchemeFromRemoteTheme
import com.squareup.moshi.Moshi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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
    fun `read string and named firestore database id from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        val dbId = context.getString(R.string.firestore_database_id)
        assertEquals("Himnario EBP", appName)
        assertEquals("ai-studio-b853ba4a-81c7-4f32-ab2d-a2409bb450da", dbId)
    }

    @Test
    fun `bundled himnario json loads via KSP adapters without reflection in under 300ms`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val json = context.assets.open("himnario.json").bufferedReader().use { it.readText() }
        val moshi = Moshi.Builder().build()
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

        val portada = requireNotNull(bundle.portada)
        assertTrue(portada.creditos_app.contains("Giovanni Angel Iturralde"))
        assertTrue(portada.nota_adicional.isEmpty())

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

    @Test
    fun `share image renderer generates bitmap for hymns, estribillos, and coritos`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val sampleCanto = Canto(
            id = 485,
            numero = "485",
            numeroBase = 485,
            titulo = "YO ESPERO LA VICTORIA",
            letra_completa = listOf(
                Estrofa("1", "Yo espero la victoria\nDe Jesús mi Salvador", es_coro = false),
                Estrofa("Coro", "Pero yo confío en Dios\nQue nada me pasará", es_coro = true)
            ),
            tags = emptyList(),
            favoritos = false,
            veces_usado = 0
        )
        val content = ShareImageRenderer.fromCanto(sampleCanto)
        assertEquals("Canto 485", content.badge)
        assertEquals(2, content.sections.size)
        assertEquals(
            "Himnario Cantar de Cantares - Iglesia del Dios Vivo Columna y Apoyo de la Verdad El Buen Pastor",
            ShareImageRenderer.FOOTER_LEGEND
        )

        val imageBgBitmap = ShareImageRenderer.renderBitmap(
            context,
            content,
            ShareBackgroundStyle.IMG_CIELO
        )
        assertEquals(1080, imageBgBitmap.width)
        assertTrue(imageBgBitmap.height >= 1350)

        val officialRefrainContent = ShareImageRenderer.fromEstribillo(
            Estribillo(18, "EL ESPÍRITU DE DIOS ESTÁ EN ESTE LUGAR", "", "El Espíritu de Dios está aquí")
        )
        assertEquals("Estribillo Oficial 18", officialRefrainContent.badge)
        val colorBgBitmap = ShareImageRenderer.renderBitmap(
            context,
            officialRefrainContent,
            ShareBackgroundStyle.COLOR_VINO
        )
        assertEquals(1080, colorBgBitmap.width)
        assertTrue(colorBgBitmap.height >= 1350)

        val coritoContent = ShareImageRenderer.fromCorito(
            Corito(
                docId = "chorus-001",
                numero = "1",
                numeroBase = 1,
                titulo = "BENDITO SEA JEHOVÁ",
                category = "Alabanza",
                lyricsPlain = "Bendito sea Jehová la Roca"
            )
        )
        assertEquals("Estribillo 1", coritoContent.badge)
        assertEquals(1, coritoContent.sections.size)
    }

    @Test
    fun `all 10 local palettes and remote theme hex parser work safely`() {
        val lightBackgrounds = AppThemePalette.entries
            .map { colorSchemeForPalette(it, darkTheme = false).background }
            .toSet()
        val darkBackgrounds = AppThemePalette.entries
            .map { colorSchemeForPalette(it, darkTheme = true).background }
            .toSet()
        assertEquals(10, AppThemePalette.entries.size)
        assertEquals(10, lightBackgrounds.size)
        assertEquals(10, darkBackgrounds.size)

        val remote = RemoteAppTheme(
            id = "convencion-2026",
            name = "Convención Anual",
            occasion = "Fiesta de Primavera",
            primaryColor = "#7B1E26",
            accentColor = "#C99A3B",
            surfaceMode = "warm"
        )
        val lightRemote = colorSchemeFromRemoteTheme(remote, darkTheme = false)
        val darkRemote = colorSchemeFromRemoteTheme(remote, darkTheme = true)
        assertTrue(lightRemote.background != darkRemote.background)
    }

    @Test
    fun `cloudflare R2 URL resolver and stanza parser handle all formats`() {
        assertEquals(
            "https://cdn.ejemplo.com/audios/hymn-001.mp3",
            FirestoreDocParsers.resolveMediaUrl("audios/hymn-001.mp3", "https://cdn.ejemplo.com/")
        )
        assertEquals(
            "https://pub.r2.dev/direct.mp3",
            FirestoreDocParsers.resolveMediaUrl("https://pub.r2.dev/direct.mp3", "https://cdn.ejemplo.com/")
        )
        assertEquals(
            "https://audio.ebp.org/himnos/001.mp3",
            HymnNumberFormatter.buildAutoR2AudioUrl("hymns", 1, "", "https://audio.ebp.org/")
        )
        assertEquals(
            "https://audio.ebp.org/himnos/315-A.mp3",
            HymnNumberFormatter.buildAutoR2AudioUrl("hymns", 315, "a", "https://audio.ebp.org")
        )
        assertEquals(
            "https://audio.ebp.org/himnos/587.mp3",
            HymnNumberFormatter.buildAutoR2AudioUrl("hymns", 587, "", "https://audio.ebp.org")
        )
        assertEquals(
            "https://audio.ebp.org/estribillos/012.mp3",
            HymnNumberFormatter.buildAutoR2AudioUrl("refrains", 12, "", "https://audio.ebp.org")
        )
        assertEquals(
            "https://audio.ebp.org/coritos/005.mp3",
            HymnNumberFormatter.buildAutoR2AudioUrl("choruses", 5, "", "https://audio.ebp.org")
        )
        assertEquals(
            "",
            HymnNumberFormatter.buildAutoR2AudioUrl("hymns", 1, "", "")
        )
        val doc = RemoteHymnDoc(
            docId = "hymn-001",
            section = "hymns",
            number = "1",
            title = "SANTO, SANTO, SANTO",
            category = "Adoración y Alabanza",
            stanzas = listOf(
                RemoteStanza("s1", "verse", "Estrofa 1", "Santo, Santo, Santo"),
                RemoteStanza("s2", "chorus", "Coro", "Gloria a DIOS")
            )
        )
        val estrofas = FirestoreDocParsers.toEstrofas(doc)
        assertEquals(2, estrofas.size)
        assertFalse(estrofas[0].es_coro)
        assertEquals("Estrofa 1", estrofas[0].numero_estrofa)
        assertEquals("Santo, Santo, Santo", estrofas[0].texto)
        assertTrue(estrofas[1].es_coro)
        assertEquals("Coro", estrofas[1].numero_estrofa)
        assertEquals("Gloria a DIOS", estrofas[1].texto)
        assertEquals("SANTO, SANTO, SANTO", HymnSearchEngine.formatDisplayTitle("SANTO, SANTO, SANTO"))
        assertEquals("Yo Espero la Victoria", HymnSearchEngine.formatDisplayTitle("Yo Espero la Victoria"))
    }

    @Test
    fun `custom playlists persist hymns, rename, and cascade delete cleanly`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, HimnarioDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.playlistDao()
            val playlistId = dao.insertPlaylist(
                HymnPlaylistEntity(name = "Culto Dominical", createdAtMillis = 1000L, updatedAtMillis = 1000L)
            )
            dao.insertPlaylistItem(
                HymnPlaylistItemEntity(
                    playlistId = playlistId,
                    songDocId = "hymn-315-A",
                    section = "hymns",
                    addedAtMillis = 1001L,
                    sortOrder = 0
                )
            )
            dao.insertPlaylistItem(
                HymnPlaylistItemEntity(
                    playlistId = playlistId,
                    songDocId = "refrain-018",
                    section = "refrains",
                    addedAtMillis = 1002L,
                    sortOrder = 1
                )
            )

            assertEquals(1, dao.observeAllPlaylists().first().size)
            assertEquals(2, dao.observeAllPlaylistItems().first().size)

            dao.renamePlaylist(playlistId, "Culto Especial", 2000L)
            assertEquals("Culto Especial", dao.observeAllPlaylists().first().first().name)

            dao.deletePlaylist(playlistId)
            assertTrue(dao.observeAllPlaylists().first().isEmpty())
            assertTrue(dao.observeAllPlaylistItems().first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun `main activity launches cleanly without crashing`() {
        androidx.test.core.app.ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                assertNotNull(activity)
            }
        }
    }
}

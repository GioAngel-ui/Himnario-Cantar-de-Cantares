package com.example.data.repository

import android.content.Context
import com.example.data.local.CantoDao
import com.example.data.local.CantoEntity
import com.example.data.local.HistorialDao
import com.example.data.local.HistorialEntity
import com.example.data.model.Canto
import com.example.data.model.CantoJson
import com.example.data.model.Estribillo
import com.example.data.model.Estrofa
import com.example.data.model.HimnarioBundleJson
import com.example.data.model.HistorialItem
import com.example.data.model.InformacionInicial
import com.example.data.model.PortadaInfo
import com.example.data.preferences.ReadingPreferencesRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class HimnarioRepository(
    private val context: Context,
    private val cantoDao: CantoDao,
    private val historialDao: HistorialDao
) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val bundleAdapter = moshi.adapter(HimnarioBundleJson::class.java)
    private val estrofaListType = Types.newParameterizedType(List::class.java, Estrofa::class.java)
    private val estrofaAdapter = moshi.adapter<List<Estrofa>>(estrofaListType)
    private val stringListType = Types.newParameterizedType(List::class.java, String::class.java)
    private val stringListAdapter = moshi.adapter<List<String>>(stringListType)

    private val _portada = MutableStateFlow<PortadaInfo?>(null)
    val portada: StateFlow<PortadaInfo?> = _portada.asStateFlow()

    private val _estribillos = MutableStateFlow<List<Estribillo>>(emptyList())
    val estribillos: StateFlow<List<Estribillo>> = _estribillos.asStateFlow()

    private val _informacionInicial = MutableStateFlow<InformacionInicial?>(null)
    val informacionInicial: StateFlow<InformacionInicial?> = _informacionInicial.asStateFlow()

    val allCantos: Flow<List<Canto>> = cantoDao.observeAllCantos().map { entities ->
        entities.map { it.toDomain() }
    }

    val favoriteCantos: Flow<List<Canto>> = cantoDao.observeFavorites().map { entities ->
        entities.map { it.toDomain() }
    }

    val historyItems: Flow<List<HistorialItem>> = historialDao.observeRecentHistory().map { list ->
        list.map {
            HistorialItem(
                id = it.id,
                cantoId = it.cantoId,
                numero = it.numero,
                titulo = it.titulo,
                timestampMillis = it.timestampMillis
            )
        }
    }

    suspend fun ensureInitialized(prefsRepo: ReadingPreferencesRepository? = null) = withContext(Dispatchers.IO) {
        val jsonText = context.assets.open("himnario.json").bufferedReader().use { it.readText() }
        val bundle = bundleAdapter.fromJson(jsonText) ?: return@withContext

        _portada.value = bundle.portada
        _estribillos.value = bundle.estribillos
        _informacionInicial.value = bundle.informacion_inicial

        val existing = cantoDao.getAllSnapshot()
        val savedVersion = prefsRepo?.catalogVersion?.first() ?: 0

        if (existing.isEmpty()) {
            cantoDao.insertAll(bundle.cantos.map { it.toEntity() })
            prefsRepo?.setCatalogVersion(bundle.version)
        } else if (bundle.version > savedVersion) {
            val existingByNum = existing.associateBy { it.numero }
            var nextId = (existing.maxOfOrNull { it.id } ?: 0) + 1
            val synced = bundle.cantos.map { cj ->
                val prev = existingByNum[cj.numero]
                if (prev != null) {
                    cj.toEntity().copy(
                        id = prev.id,
                        favoritos = prev.favoritos,
                        vecesUsado = prev.vecesUsado
                    )
                } else {
                    cj.toEntity().copy(id = nextId++)
                }
            }
            cantoDao.insertAll(synced)
            prefsRepo?.setCatalogVersion(bundle.version)
        } else {
            val existingNumbers = existing.map { it.numero }.toHashSet()
            val missing = bundle.cantos.filter { it.numero !in existingNumbers }
            if (missing.isNotEmpty()) {
                var nextId = (existing.maxOfOrNull { it.id } ?: 0) + 1
                val newEntities = missing.map { cj ->
                    cj.toEntity().copy(id = nextId++)
                }
                cantoDao.insertAll(newEntities)
            }
        }
    }

    suspend fun getCantoById(id: Int): Canto? = withContext(Dispatchers.IO) {
        cantoDao.getCantoById(id)?.toDomain()
    }

    suspend fun toggleFavorite(id: Int, newFavorite: Boolean) = withContext(Dispatchers.IO) {
        cantoDao.updateFavorite(id, newFavorite)
    }

    suspend fun recordView(canto: Canto) = withContext(Dispatchers.IO) {
        cantoDao.incrementUsage(canto.id)
        historialDao.insertHistory(
            HistorialEntity(
                cantoId = canto.id,
                numero = canto.numero,
                titulo = canto.titulo,
                timestampMillis = System.currentTimeMillis()
            )
        )
        historialDao.trimToLast50()
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        historialDao.clearHistory()
    }

    suspend fun importCantosFromJson(rawJson: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val bundle = bundleAdapter.fromJson(rawJson)
                ?: throw IllegalArgumentException("Formato JSON inválido")
            val existingMap = cantoDao.getAllSnapshot().associateBy { it.numero }
            var nextId = (existingMap.values.maxOfOrNull { it.id } ?: 0) + 1
            val merged = bundle.cantos.map { cj ->
                val prev = existingMap[cj.numero]
                cj.toEntity().copy(
                    id = prev?.id ?: nextId++,
                    favoritos = prev?.favoritos ?: cj.favoritos,
                    vecesUsado = prev?.vecesUsado ?: cj.veces_usado
                )
            }
            cantoDao.insertAll(merged)
            if (bundle.estribillos.isNotEmpty()) {
                _estribillos.value = bundle.estribillos
            }
            if (bundle.informacion_inicial != null) {
                _informacionInicial.value = bundle.informacion_inicial
            }
            merged.size
        }
    }

    private fun CantoJson.toEntity(): CantoEntity {
        val baseNum = Regex("""\d+""").find(numero)?.value?.toIntOrNull() ?: id
        return CantoEntity(
            id = id,
            numero = numero,
            numeroBase = baseNum,
            titulo = titulo,
            letraJson = estrofaAdapter.toJson(letra_completa),
            tagsJson = stringListAdapter.toJson(tags),
            favoritos = favoritos,
            vecesUsado = veces_usado
        )
    }

    private fun CantoEntity.toDomain(): Canto {
        val estrofas = runCatching { estrofaAdapter.fromJson(letraJson) }.getOrNull().orEmpty()
        val tagsList = runCatching { stringListAdapter.fromJson(tagsJson) }.getOrNull().orEmpty()
        return Canto(
            id = id,
            numero = numero,
            numeroBase = numeroBase,
            titulo = titulo,
            letra_completa = estrofas,
            tags = tagsList,
            favoritos = favoritos,
            veces_usado = vecesUsado
        )
    }
}

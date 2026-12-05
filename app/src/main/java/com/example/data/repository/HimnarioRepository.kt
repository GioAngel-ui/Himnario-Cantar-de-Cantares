package com.example.data.repository

import android.content.Context
import com.example.data.local.CantoDao
import com.example.data.local.CantoEntity
import com.example.data.local.HistorialDao
import com.example.data.local.HistorialEntity
import com.example.data.model.Canto
import com.example.data.model.CantoJson
import com.example.data.model.Estrofa
import com.example.data.model.HimnarioBundleJson
import com.example.data.model.HistorialItem
import com.example.data.model.PortadaInfo
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

    suspend fun ensureInitialized() = withContext(Dispatchers.IO) {
        val jsonText = context.assets.open("himnario.json").bufferedReader().use { it.readText() }
        val bundle = bundleAdapter.fromJson(jsonText)
        if (bundle != null) {
            _portada.value = bundle.portada
            if (cantoDao.getCount() == 0) {
                val entities = bundle.cantos.map { it.toEntity() }
                cantoDao.insertAll(entities)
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
            val existingMap = cantoDao.getAllSnapshot().associateBy { it.id }
            val merged = bundle.cantos.map { cj ->
                val prev = existingMap[cj.id]
                cj.toEntity().copy(
                    favoritos = prev?.favoritos ?: cj.favoritos,
                    vecesUsado = prev?.vecesUsado ?: cj.veces_usado
                )
            }
            cantoDao.insertAll(merged)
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

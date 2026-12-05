package com.example.data.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class Estrofa(
    val numero_estrofa: String,
    val texto: String,
    val es_coro: Boolean
)

@JsonClass(generateAdapter = true)
data class PortadaInfo(
    val titulo: String,
    val subtitulo: String,
    val templo: String,
    val epigrafe_cita: String,
    val epigrafe_referencia: String,
    val historia: String,
    val creditos_autor: String,
    val contacto: String,
    val sitio_web: String,
    val agradecimientos: List<String>,
    val nota_adicional: String
)

@JsonClass(generateAdapter = true)
data class CantoJson(
    val id: Int,
    val numero: String,
    val titulo: String,
    val letra_completa: List<Estrofa>,
    val tags: List<String> = emptyList(),
    val favoritos: Boolean = false,
    val veces_usado: Int = 0
)

@JsonClass(generateAdapter = true)
data class HimnarioBundleJson(
    val portada: PortadaInfo? = null,
    val cantos: List<CantoJson>
)

data class Canto(
    val id: Int,
    val numero: String,
    val numeroBase: Int,
    val titulo: String,
    val letra_completa: List<Estrofa>,
    val tags: List<String>,
    val favoritos: Boolean,
    val veces_usado: Int
)

data class HistorialItem(
    val id: Long,
    val cantoId: Int,
    val numero: String,
    val titulo: String,
    val timestampMillis: Long
)

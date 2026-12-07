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
    val creditos_app: String = "",
    val contacto: String,
    val sitio_web: String,
    val agradecimientos: List<String>,
    val nota_adicional: String = ""
)

@JsonClass(generateAdapter = true)
data class Estribillo(
    val numero: Int,
    val titulo: String,
    val subtitulo: String = "",
    val letra: String
)

@JsonClass(generateAdapter = true)
data class ZonaObispado(
    val numero: Int,
    val nombre: String
)

@JsonClass(generateAdapter = true)
data class SeccionDoctrinal(
    val titulo: String,
    val contenido: String
)

@JsonClass(generateAdapter = true)
data class InformacionInicial(
    val titulo_oficial: String,
    val templo_nombre: String,
    val templo_cita: String,
    val proposito_alabanza: String,
    val alabanza_cita_texto: String,
    val alabanza_cita_referencia: String,
    val directorio_titulo: String,
    val zonas: List<ZonaObispado>,
    val secciones_doctrinales: List<SeccionDoctrinal>,
    val colofon_estribillos: String = ""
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
    val version: Int = 1,
    val portada: PortadaInfo? = null,
    val cantos: List<CantoJson>,
    val estribillos: List<Estribillo> = emptyList(),
    val informacion_inicial: InformacionInicial? = null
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

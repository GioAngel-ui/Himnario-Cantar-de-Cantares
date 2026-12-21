package com.example.data.model

/**
 * Utilidad compartida para formateo, extracción, normalización y ordenamiento
 * de cantos con sufijo / variante (por ejemplo: 315-A y 315-B).
 */
object HymnNumberFormatter {

    private val DOC_ID_SUFFIX_REGEX = Regex("^[a-zA-Z]+-\\d+-([A-Za-z0-9]{1,4})$")
    private val RAW_NUMBER_WITH_SUFFIX_REGEX = Regex("^(\\d{1,4})(?:\\s*-\\s*|\\s+)([A-Za-z0-9]{1,4})$")
    private val COMPACT_NUMBER_LETTER_REGEX = Regex("^(\\d{1,4})([A-Za-z][A-Za-z0-9]{0,3})$")
    private val DIGITS_ONLY_REGEX = Regex("^(\\d{1,4})$")

    fun normalizeSuffix(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return raw.trim()
            .uppercase()
            .filter { it.isLetterOrDigit() }
            .take(4)
    }

    /**
     * Extrae el sufijo del final del ID de documento de Firestore si termina en -[A-Z0-9]+
     * después del bloque numérico (ej. "hymn-315-A" -> "A", "hymn-315" -> "").
     */
    fun extractSuffixFromDocId(docId: String): String {
        val clean = docId.trim()
        val match = DOC_ID_SUFFIX_REGEX.matchEntire(clean) ?: return ""
        return normalizeSuffix(match.groupValues[1])
    }

    /**
     * Extrae (número entero, sufijo en mayúsculas) combinando campo explícito, número crudo y docId.
     */
    fun resolveNumberAndSuffix(
        rawNumber: Any?,
        explicitSuffix: String?,
        docId: String
    ): Pair<Int, String> {
        var parsedNum: Int? = null
        var parsedSuffix = normalizeSuffix(explicitSuffix)

        when (rawNumber) {
            is Number -> parsedNum = rawNumber.toInt()
            is String -> {
                val trimmed = rawNumber.trim()
                val withSep = RAW_NUMBER_WITH_SUFFIX_REGEX.matchEntire(trimmed)
                val compact = COMPACT_NUMBER_LETTER_REGEX.matchEntire(trimmed)
                val digits = DIGITS_ONLY_REGEX.matchEntire(trimmed)
                when {
                    withSep != null -> {
                        parsedNum = withSep.groupValues[1].toIntOrNull()
                        if (parsedSuffix.isEmpty()) {
                            parsedSuffix = normalizeSuffix(withSep.groupValues[2])
                        }
                    }
                    compact != null -> {
                        parsedNum = compact.groupValues[1].toIntOrNull()
                        if (parsedSuffix.isEmpty()) {
                            parsedSuffix = normalizeSuffix(compact.groupValues[2])
                        }
                    }
                    digits != null -> {
                        parsedNum = digits.groupValues[1].toIntOrNull()
                    }
                    else -> {
                        parsedNum = Regex("""\d+""").find(trimmed)?.value?.toIntOrNull()
                    }
                }
            }
        }

        if (parsedNum == null) {
            parsedNum = Regex("""\d+""").find(docId)?.value?.toIntOrNull() ?: 0
        }
        if (parsedSuffix.isEmpty()) {
            parsedSuffix = extractSuffixFromDocId(docId)
        }
        return parsedNum to parsedSuffix
    }

    /**
     * Formato oficial compartido:
     * - Con sufijo: "315-A"
     * - Sin sufijo: "315"
     */
    fun formatNumber(number: Int, numberSuffix: String): String {
        val cleanSuffix = normalizeSuffix(numberSuffix)
        return if (cleanSuffix.isNotEmpty()) "$number-$cleanSuffix" else number.toString()
    }

    fun formatNumber(numberStr: String, numberSuffix: String): String {
        val trimmed = numberStr.trim()
        val cleanSuffix = normalizeSuffix(numberSuffix)
        if (trimmed.isEmpty()) return ""
        val base = Regex("""^\d+""").find(trimmed)?.value ?: trimmed
        return if (cleanSuffix.isNotEmpty()) "$base-$cleanSuffix" else base
    }

    /**
     * Construye el ID estándar de Firestore incluyendo sufijo cuando existe:
     * ej. hymn-315-A, hymn-315, refrain-012-A, chorus-001.
     */
    fun buildDocId(section: String, number: Int, numberSuffix: String): String {
        val prefix = when (section.trim().lowercase()) {
            "refrains", "estribillos" -> "refrain"
            "choruses", "coritos" -> "chorus"
            else -> "hymn"
        }
        val padded = number.coerceAtLeast(0).toString().padStart(3, '0')
        val cleanSuffix = normalizeSuffix(numberSuffix)
        return if (cleanSuffix.isNotEmpty()) "$prefix-$padded-$cleanSuffix" else "$prefix-$padded"
    }

    /**
     * Formatea el número de audio en 3 dígitos con ceros a la izquierda + sufijo si aplica
     * (ej. "001", "315-A", "587").
     */
    fun formatPaddedAudioNumber(number: Int, numberSuffix: String): String {
        val padded = number.coerceAtLeast(0).toString().padStart(3, '0')
        val cleanSuffix = normalizeSuffix(numberSuffix)
        return if (cleanSuffix.isNotEmpty()) "$padded-$cleanSuffix" else padded
    }

    /**
     * Construye ruta relativa de audio automático por convención en R2
     * (ej. "/himnos/001.mp3", "/himnos/315-A.mp3", "/estribillos/012.mp3", "/coritos/005.mp3").
     */
    fun buildFallbackAudioPath(section: String, number: Int, numberSuffix: String): String {
        val folder = when (section.trim().lowercase()) {
            "refrains", "estribillos", "estribillos oficiales" -> "estribillos"
            "choruses", "coritos" -> "coritos"
            else -> "himnos"
        }
        val formatted = formatPaddedAudioNumber(number, numberSuffix)
        return "/$folder/$formatted.mp3"
    }

    /**
     * Construye la URL automática de audio en Cloudflare R2 cuando `audioUrl` viene vacío
     * pero existe `cloudflareAudioBaseUrl` en `/appConfig/active`.
     */
    fun buildAutoR2AudioUrl(
        section: String,
        number: Int,
        numberSuffix: String,
        audioBaseUrl: String
    ): String {
        val base = audioBaseUrl.trim().trimEnd('/')
        if (base.isEmpty() || number <= 0) return ""
        return "$base${buildFallbackAudioPath(section, number, numberSuffix)}"
    }

    /**
     * Analiza una consulta numérica del usuario:
     * - "315" -> Pair(315, null)
     * - "315-A", "315A", "315 A" -> Pair(315, "A")
     * - No numérica -> null
     */
    fun parseNumericQuery(rawQuery: String): Pair<Int, String?>? {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return null

        DIGITS_ONLY_REGEX.matchEntire(trimmed)?.let { m ->
            val n = m.groupValues[1].toIntOrNull() ?: return null
            return n to null
        }
        RAW_NUMBER_WITH_SUFFIX_REGEX.matchEntire(trimmed)?.let { m ->
            val n = m.groupValues[1].toIntOrNull() ?: return null
            val s = normalizeSuffix(m.groupValues[2])
            return n to s.ifEmpty { null }
        }
        COMPACT_NUMBER_LETTER_REGEX.matchEntire(trimmed)?.let { m ->
            val n = m.groupValues[1].toIntOrNull() ?: return null
            val s = normalizeSuffix(m.groupValues[2])
            return n to s.ifEmpty { null }
        }
        return null
    }
}

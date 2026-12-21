package com.example.search

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import com.example.data.model.Canto
import com.example.data.model.HymnNumberFormatter
import java.text.Normalizer
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

enum class SearchMatchType(val priority: Int, val label: String) {
    EXACT_NUMBER(1, "Número exacto"),
    EXACT_TITLE(2, "Título"),
    PARTIAL_TITLE(2, "Título"),
    PHRASE_MATCH(3, "Frase en letra"),
    WORD_MATCH(4, "Palabra en letra"),
    SEMANTIC_SUGGESTION(5, "Afinidad temática")
}

@Immutable
data class SearchResult(
    val canto: Canto,
    val matchType: SearchMatchType,
    val score: Double,
    val matchedStanzaLabel: String?,
    val matchedSnippet: String?,
    val highlightTerms: Set<String>
)

@Immutable
data class SearchResponse(
    val query: String,
    val results: List<SearchResult>,
    val isSemanticFallback: Boolean,
    val didYouMeanSuggestions: List<String>,
    val elapsedMs: Long
)

data class IndexedStanza(
    val label: String,
    val esCoro: Boolean,
    val rawText: String,
    val normText: String,
    val tokens: List<String>
)

data class IndexedHymn(
    val canto: Canto,
    val normNumber: String,
    val normTitle: String,
    val titleTokens: List<String>,
    val stanzas: List<IndexedStanza>,
    val normAllLyrics: String,
    val uniqueContentWords: Set<String>,
    val normTags: List<String>,
    val conceptIds: Set<Int>
)

object HymnSearchEngine {

    private val DIACRITICS_REGEX = Regex("\\p{Mn}+")
    private val NON_ALNUM_REGEX = Regex("[^a-z0-9\\s]")
    private val MULTI_SPACE_REGEX = Regex("\\s+")
    private val WORD_REGEX = Regex("[\\p{L}\\p{N}]+")

    private val STOP_WORDS = setOf(
        "el", "la", "los", "las", "un", "una", "unos", "unas", "de", "del",
        "a", "al", "en", "y", "e", "o", "u", "que", "por", "para", "con",
        "sin", "su", "sus", "tu", "tus", "mi", "mis", "me", "te", "se", "nos",
        "es", "son", "fue", "soy", "yo", "oh", "ah", "si", "no", "lo", "le", "les",
        "mas", "pero", "como", "cual", "cuando", "donde", "quien", "ya", "muy"
    )

    // Spanish Biblical / Hymnal semantic concept clusters for offline semantic similarity
    private val SEMANTIC_CONCEPTS: List<List<String>> = listOf(
        listOf("adoracion", "adorar", "adorad", "alabar", "alabad", "alabanza", "loor", "loores", "honra", "gloria", "ensalzar", "exaltar", "majestad", "santo", "digno", "cantico", "cantad", "aleluya", "hosanna"),
        listOf("amor", "amado", "amar", "ternura", "carino", "misericordia", "compasion", "bondad", "dulce", "corazon", "amigo", "fiel"),
        listOf("salvacion", "salvo", "salvar", "salvador", "redencion", "redentor", "redimido", "rescate", "libertad", "libre", "gracia", "vida eterna", "perdon", "perdonar"),
        listOf("cruz", "calvario", "madero", "sangre", "cordero", "sacrificio", "murio", "clavado", "herido", "sufrimiento", "dolor", "pasion"),
        listOf("arrepentimiento", "arrepentido", "pecado", "pecador", "culpa", "culpas", "maldad", "perdoname", "limpia", "manchas", "humilde", "contrito"),
        listOf("bautismo", "bautizar", "bautizados", "agua", "fuente", "sumergir", "sepultado", "nacer", "nuevo nacimiento", "hechos"),
        listOf("espiritu", "consolador", "pentecostes", "aposento", "fuego", "llama", "uncion", "dones", "poder", "llename"),
        listOf("venida", "viene", "vendra", "regreso", "volver", "volvera", "trompeta", "nubes", "pronto", "esperar", "esperando", "velad", "vela", "esposa", "bodas", "rey"),
        listOf("fe", "confiar", "confianza", "roca", "escudo", "amparo", "refugio", "fortaleza", "seguro", "firme", "temor", "no temas", "ayuda"),
        listOf("oracion", "orar", "clamar", "clamor", "ruego", "suplica", "rodillas", "escuchame", "atiende", "oigo", "voz"),
        listOf("consuelo", "tristeza", "llanto", "lagrimas", "prueba", "pruebas", "tempestad", "tormenta", "angustia", "afliccion", "fatiga", "descanso", "paz"),
        listOf("cielo", "celestial", "mansion", "mansiones", "hogar", "patria", "jerusalen", "sion", "corona", "eternidad", "gloria", "oro", "palestina"),
        listOf("servicio", "servir", "obrero", "trabajar", "trabajo", "sembrar", "sembrador", "mies", "evangelio", "predicar", "testigo", "mensajero", "mision"),
        listOf("soldado", "batalla", "lucha", "luchar", "escuadron", "vencer", "victoria", "triunfo", "enemigo", "armas", "guerra", "pelear"),
        listOf("sanidad", "sanar", "sano", "enfermo", "enfermos", "medico", "salud", "milagro", "curar", "levantar"),
        listOf("iglesia", "pueblo", "hermanos", "comunion", "unidad", "unidos", "congregacion", "cuerpo", "grey", "rebano", "oveja", "pastor"),
        listOf("biblia", "escrituras", "palabra", "ley", "mandamiento", "verdad", "luz", "lumbrera", "camino", "senda"),
        listOf("gozo", "alegria", "feliz", "felicidad", "regocijo", "dicha", "contento", "jubilo", "sonreir"),
        listOf("cena", "pan", "copa", "vino", "memorial", "conmemoracion", "mesa"),
        listOf("matrimonio", "esposo", "esposa", "hogar", "familia", "benditos", "novios")
    )

    fun normalizeText(input: String): String {
        if (input.isEmpty()) return ""
        val decomposed = Normalizer.normalize(input, Normalizer.Form.NFD)
        val noAccents = DIACRITICS_REGEX.replace(decomposed, "")
        val lower = noAccents.lowercase()
        val cleaned = NON_ALNUM_REGEX.replace(lower, " ")
        return MULTI_SPACE_REGEX.replace(cleaned, " ").trim()
    }

    fun tokenize(normText: String): List<String> {
        if (normText.isBlank()) return emptyList()
        return normText.split(' ').filter { it.isNotEmpty() }
    }

    fun buildIndex(cantos: List<Canto>): List<IndexedHymn> {
        return cantos.map { canto ->
            val normNum = normalizeText(canto.displayNumber)
            val normTitle = normalizeText(canto.titulo)
            val titleTokens = tokenize(normTitle)
            val indexedStanzas = canto.letra_completa.map { est ->
                val label = if (est.es_coro) "Coro" else "Estrofa ${est.numero_estrofa}"
                val norm = normalizeText(est.texto)
                IndexedStanza(
                    label = label,
                    esCoro = est.es_coro,
                    rawText = est.texto,
                    normText = norm,
                    tokens = tokenize(norm)
                )
            }
            val allLyricsNorm = indexedStanzas.joinToString(" ") { it.normText }
            val uniqueWords = HashSet<String>(128)
            uniqueWords.addAll(titleTokens)
            for (st in indexedStanzas) {
                uniqueWords.addAll(st.tokens)
            }
            val normTags = canto.tags.map { normalizeText(it) }
            val concepts = HashSet<Int>()
            val combinedText = "$normTitle $allLyricsNorm ${normTags.joinToString(" ")}"
            SEMANTIC_CONCEPTS.forEachIndexed { idx, words ->
                if (words.any { w -> uniqueWords.contains(w) || (w.contains(' ') && combinedText.contains(w)) }) {
                    concepts.add(idx)
                }
            }
            IndexedHymn(
                canto = canto,
                normNumber = normNum,
                normTitle = normTitle,
                titleTokens = titleTokens,
                stanzas = indexedStanzas,
                normAllLyrics = allLyricsNorm,
                uniqueContentWords = uniqueWords,
                normTags = normTags,
                conceptIds = concepts
            )
        }
    }

    fun search(rawQuery: String, index: List<IndexedHymn>): SearchResponse {
        val startNs = System.nanoTime()
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) {
            val ms = (System.nanoTime() - startNs) / 1_000_000L
            return SearchResponse(rawQuery, emptyList(), false, emptyList(), ms)
        }

        val normQuery = normalizeText(trimmed)
        if (normQuery.isEmpty()) {
            val ms = (System.nanoTime() - startNs) / 1_000_000L
            return SearchResponse(rawQuery, emptyList(), false, emptyList(), ms)
        }

        val queryTokens = tokenize(normQuery)
        val parsedNumeric = HymnNumberFormatter.parseNumericQuery(trimmed)

        val matched = ArrayList<SearchResult>(64)

        // 1. Numeric query mode (e.g. "45", "315", "315-A", "315A", "315 A")
        if (parsedNumeric != null) {
            val (qNum, qSuffix) = parsedNumeric
            val qDigits = qNum.toString()
            for (h in index) {
                if (qSuffix != null) {
                    val exactVariant = h.canto.numeroBase == qNum &&
                        h.canto.numberSuffix.equals(qSuffix, ignoreCase = true)
                    val prefixVariant = h.canto.numeroBase == qNum &&
                        h.canto.numberSuffix.startsWith(qSuffix, ignoreCase = true)
                    if (exactVariant || prefixVariant) {
                        matched.add(
                            SearchResult(
                                canto = h.canto,
                                matchType = SearchMatchType.EXACT_NUMBER,
                                score = if (exactVariant) 1000.0 else 850.0,
                                matchedStanzaLabel = null,
                                matchedSnippet = h.stanzas.firstOrNull()?.rawText?.lineSequence()?.take(2)?.joinToString(" / "),
                                highlightTerms = setOf(normQuery)
                            )
                        )
                    }
                } else {
                    val exactBase = h.canto.numeroBase == qNum
                    if (exactBase) {
                        matched.add(
                            SearchResult(
                                canto = h.canto,
                                matchType = SearchMatchType.EXACT_NUMBER,
                                score = if (h.canto.numberSuffix.isEmpty()) 1000.0 else 995.0,
                                matchedStanzaLabel = null,
                                matchedSnippet = h.stanzas.firstOrNull()?.rawText?.lineSequence()?.take(2)?.joinToString(" / "),
                                highlightTerms = setOf(normQuery)
                            )
                        )
                    } else if (h.canto.numeroBase.toString().startsWith(qDigits)) {
                        matched.add(
                            SearchResult(
                                canto = h.canto,
                                matchType = SearchMatchType.EXACT_NUMBER,
                                score = 500.0 - h.canto.numeroBase * 0.01,
                                matchedStanzaLabel = null,
                                matchedSnippet = h.stanzas.firstOrNull()?.rawText?.lineSequence()?.take(2)?.joinToString(" / "),
                                highlightTerms = setOf(normQuery)
                            )
                        )
                    }
                }
            }
            if (matched.isNotEmpty()) {
                val sorted = matched.sortedWith(
                    compareByDescending<SearchResult> { it.score }
                        .thenBy { it.canto.numeroBase }
                        .thenBy { it.canto.numberSuffix }
                )
                val ms = (System.nanoTime() - startNs) / 1_000_000L
                return SearchResponse(rawQuery, sorted, false, emptyList(), ms)
            }
        }

        // 2, 3, 4. Combined Title, Phrase, and Word (including Fuzzy 1-2 char errors)
        val contentQueryTokens = queryTokens.filter { it !in STOP_WORDS }.ifEmpty { queryTokens }

        for (h in index) {
            var bestType: SearchMatchType? = null
            var bestScore = 0.0
            var bestLabel: String? = null
            var bestSnippet: String? = null
            val matchedTerms = HashSet<String>()

            // A) Check Title matches (Priority 2)
            if (h.normTitle == normQuery) {
                bestType = SearchMatchType.EXACT_TITLE
                bestScore = 950.0
                matchedTerms.addAll(queryTokens)
            } else if (h.normTitle.contains(normQuery)) {
                bestType = SearchMatchType.PARTIAL_TITLE
                bestScore = 880.0 - (h.normTitle.length - normQuery.length) * 0.2
                matchedTerms.addAll(queryTokens)
            } else {
                // Check all query tokens (fuzzy/substring) in title
                val titleMatched = matchTokensInList(queryTokens, h.titleTokens)
                if (titleMatched.matchedCount == queryTokens.size && queryTokens.isNotEmpty()) {
                    bestType = SearchMatchType.PARTIAL_TITLE
                    bestScore = 820.0 + titleMatched.qualityScore * 30.0
                    matchedTerms.addAll(titleMatched.matchedTargetWords)
                } else if (queryTokens.size == 1 && titleMatched.matchedCount == 1) {
                    bestType = SearchMatchType.PARTIAL_TITLE
                    bestScore = 800.0 + titleMatched.qualityScore * 30.0
                    matchedTerms.addAll(titleMatched.matchedTargetWords)
                }
            }

            // B) Check Stanzas & Choruses for Phrase Match (Priority 3) or Word Match (Priority 4)
            var bestStanzaScore = -1.0
            var bestStanzaType: SearchMatchType? = null
            var bestStanzaObj: IndexedStanza? = null
            val stanzaMatchedWords = HashSet<String>()

            for (st in h.stanzas) {
                // Contiguous phrase match
                if (queryTokens.size >= 2 && st.normText.contains(normQuery)) {
                    val sc = 760.0 + if (st.esCoro) 10.0 else 0.0
                    if (sc > bestStanzaScore) {
                        bestStanzaScore = sc
                        bestStanzaType = SearchMatchType.PHRASE_MATCH
                        bestStanzaObj = st
                        stanzaMatchedWords.clear()
                        stanzaMatchedWords.addAll(queryTokens)
                    }
                    continue
                }

                // Multi-word unordered / incomplete / fuzzy phrase match (e.g. "para mi gloria" -> "para gloria mia")
                if (queryTokens.size >= 2) {
                    val res = matchTokensInList(queryTokens, st.tokens)
                    val contentRes = matchTokensInList(contentQueryTokens, st.tokens)
                    val allContentMatched = contentRes.matchedCount == contentQueryTokens.size
                    val ratio = res.matchedCount.toDouble() / queryTokens.size.toDouble()
                    if (allContentMatched || ratio >= 0.75) {
                        val proximityBonus = computeProximityScore(res.matchedPositions)
                        val orderBonus = if (isRoughlyInOrder(res.matchedPositions)) 12.0 else 0.0
                        val sc = 650.0 + (ratio * 50.0) + (proximityBonus * 35.0) + orderBonus + res.qualityScore * 10.0
                        if (sc > bestStanzaScore) {
                            bestStanzaScore = sc
                            bestStanzaType = SearchMatchType.PHRASE_MATCH
                            bestStanzaObj = st
                            stanzaMatchedWords.clear()
                            stanzaMatchedWords.addAll(res.matchedTargetWords)
                        }
                        continue
                    }
                }

                // Single word or partial token match in stanza (Priority 4)
                val wordRes = matchTokensInList(contentQueryTokens, st.tokens)
                if (wordRes.matchedCount > 0) {
                    val coverage = wordRes.matchedCount.toDouble() / contentQueryTokens.size.toDouble()
                    val sc = 300.0 + (coverage * 120.0) + (wordRes.exactCount * 25.0) + (wordRes.qualityScore * 40.0)
                    if (sc > bestStanzaScore) {
                        bestStanzaScore = sc
                        bestStanzaType = SearchMatchType.WORD_MATCH
                        bestStanzaObj = st
                        stanzaMatchedWords.clear()
                        stanzaMatchedWords.addAll(wordRes.matchedTargetWords)
                    }
                }
            }

            if (bestType != null) {
                // Title matched; if stanza also matched, keep title priority and include snippet from matched stanza
                val snippetSource = bestStanzaObj ?: h.stanzas.firstOrNull()
                matchedTerms.addAll(stanzaMatchedWords)
                matched.add(
                    SearchResult(
                        canto = h.canto,
                        matchType = bestType,
                        score = bestScore + (if (bestStanzaScore > 0) 15.0 else 0.0),
                        matchedStanzaLabel = bestStanzaObj?.label,
                        matchedSnippet = snippetSource?.let { extractBestSnippet(it.rawText, matchedTerms, queryTokens) },
                        highlightTerms = matchedTerms
                    )
                )
            } else if (bestStanzaType != null && bestStanzaObj != null) {
                matched.add(
                    SearchResult(
                        canto = h.canto,
                        matchType = bestStanzaType,
                        score = bestStanzaScore,
                        matchedStanzaLabel = bestStanzaObj.label,
                        matchedSnippet = extractBestSnippet(bestStanzaObj.rawText, stanzaMatchedWords, queryTokens),
                        highlightTerms = stanzaMatchedWords
                    )
                )
            }
        }

        if (matched.isNotEmpty()) {
            // Strict ordering: Priority 1 -> 2 -> 3 -> 4, then score descending, then hymn number
            val sorted = matched.sortedWith(
                compareBy<SearchResult> { it.matchType.priority }
                    .thenByDescending { it.score }
                    .thenBy { it.canto.numeroBase }
                    .thenBy { it.canto.numberSuffix }
            )
            val ms = (System.nanoTime() - startNs) / 1_000_000L
            return SearchResponse(rawQuery, sorted, false, emptyList(), ms)
        }

        // 5. Semantic Fallback (No exact/fuzzy match -> top 5 closest by meaning & keywords + 3 "¿Quisiste decir...?")
        val semanticResults = findSemanticSuggestions(normQuery, queryTokens, contentQueryTokens, index)
        val didYouMean = generateDidYouMeanSuggestions(normQuery, queryTokens, index)
        val ms = (System.nanoTime() - startNs) / 1_000_000L
        return SearchResponse(
            query = rawQuery,
            results = semanticResults,
            isSemanticFallback = true,
            didYouMeanSuggestions = didYouMean,
            elapsedMs = ms
        )
    }

    private data class TokenMatchSummary(
        val matchedCount: Int,
        val exactCount: Int,
        val qualityScore: Double,
        val matchedTargetWords: Set<String>,
        val matchedPositions: List<Int>
    )

    private fun charMask(s: String): Int {
        var mask = 0
        for (i in 0 until s.length) {
            val c = s[i]
            if (c in 'a'..'z') {
                mask = mask or (1 shl (c - 'a'))
            } else if (c in '0'..'9') {
                mask = mask or (1 shl 26)
            }
        }
        return mask
    }

    private fun matchTokensInList(queryTokens: List<String>, targetTokens: List<String>): TokenMatchSummary {
        if (queryTokens.isEmpty() || targetTokens.isEmpty()) {
            return TokenMatchSummary(0, 0, 0.0, emptySet(), emptyList())
        }
        var matchedCount = 0
        var exactCount = 0
        var qualitySum = 0.0
        val matchedTargets = HashSet<String>(queryTokens.size)
        val positions = ArrayList<Int>(queryTokens.size)

        for (qt in queryTokens) {
            var bestQ = 0.0
            var bestWord: String? = null
            var bestPos = -1
            var isExact = false

            val maxDist = maxAllowedEditDistance(qt)
            val qtMask = charMask(qt)

            for (i in targetTokens.indices) {
                val tt = targetTokens[i]
                if (tt == qt) {
                    bestQ = 1.0
                    bestWord = tt
                    bestPos = i
                    isExact = true
                    break
                }
                if (qt.length >= 4 && tt.startsWith(qt)) {
                    val q = 0.88
                    if (q > bestQ) {
                        bestQ = q
                        bestWord = tt
                        bestPos = i
                    }
                    continue
                }
                if (maxDist > 0 && qt.length >= 2 && abs(tt.length - qt.length) <= maxDist) {
                    // O(1) bitmask lower bound: every char present in qt missing from tt costs >= 1 edit
                    val missingInTt = Integer.bitCount(qtMask and charMask(tt).inv())
                    if (missingInTt > maxDist) continue

                    val dist = boundedEditDistance(qt, tt, maxDist)
                    if (dist <= maxDist) {
                        val q = 1.0 - (dist.toDouble() / (max(qt.length, tt.length) + 1))
                        if (q > bestQ) {
                            bestQ = q
                            bestWord = tt
                            bestPos = i
                        }
                    }
                }
            }

            if (bestWord != null) {
                matchedCount++
                if (isExact) exactCount++
                qualitySum += bestQ
                matchedTargets.add(bestWord)
                positions.add(bestPos)
            }
        }

        val avgQ = if (queryTokens.isNotEmpty()) qualitySum / queryTokens.size else 0.0
        return TokenMatchSummary(matchedCount, exactCount, avgQ, matchedTargets, positions)
    }

    private fun maxAllowedEditDistance(word: String): Int = when {
        word.length <= 1 -> 0
        word.length <= 5 -> 1
        else -> 2
    }

    /**
     * Zero-2D-allocation bounded Damerau-Levenshtein distance using flat IntArray rows.
     */
    fun boundedEditDistance(a: String, b: String, maxDist: Int): Int {
        val n = a.length
        val m = b.length
        if (abs(n - m) > maxDist) return maxDist + 1
        if (a == b) return 0
        if (n == 0) return m
        if (m == 0) return n

        var prevPrev = IntArray(m + 1)
        var prev = IntArray(m + 1) { it }
        var curr = IntArray(m + 1)

        for (i in 1..n) {
            curr[0] = i
            var rowMin = i
            val ca = a[i - 1]
            for (j in 1..m) {
                val cb = b[j - 1]
                val cost = if (ca == cb) 0 else 1
                var v = min(min(prev[j] + 1, curr[j - 1] + 1), prev[j - 1] + cost)
                if (i > 1 && j > 1 && ca == b[j - 2] && a[i - 2] == cb) {
                    val trans = prevPrev[j - 2] + cost
                    if (trans < v) v = trans
                }
                curr[j] = v
                if (v < rowMin) rowMin = v
            }
            if (rowMin > maxDist) return maxDist + 1
            val tmp = prevPrev
            prevPrev = prev
            prev = curr
            curr = tmp
        }
        return prev[m]
    }

    private fun computeProximityScore(positions: List<Int>): Double {
        if (positions.size <= 1) return 1.0
        val minP = positions.min()
        val maxP = positions.max()
        val span = maxP - minP + 1
        val ideal = positions.size
        return (ideal.toDouble() / span.toDouble()).coerceIn(0.0, 1.0)
    }

    private fun isRoughlyInOrder(positions: List<Int>): Boolean {
        if (positions.size <= 1) return true
        for (i in 1 until positions.size) {
            if (positions[i] < positions[i - 1]) return false
        }
        return true
    }

    private fun findSemanticSuggestions(
        normQuery: String,
        queryTokens: List<String>,
        contentQueryTokens: List<String>,
        index: List<IndexedHymn>
    ): List<SearchResult> {
        // Identify matching semantic concepts for query tokens (even fuzzy!)
        val queryConcepts = HashSet<Int>()
        val expandedWords = HashSet<String>(contentQueryTokens)

        SEMANTIC_CONCEPTS.forEachIndexed { idx, cluster ->
            var hit = false
            for (qt in contentQueryTokens) {
                for (cw in cluster) {
                    if (cw == qt || cw.contains(qt) || qt.contains(cw) ||
                        (qt.length >= 4 && boundedEditDistance(qt, cw, 2) <= 2)
                    ) {
                        hit = true
                        break
                    }
                }
                if (hit) break
            }
            if (hit) {
                queryConcepts.add(idx)
                expandedWords.addAll(cluster)
            }
        }

        val queryTrigrams = charNgrams(normQuery, 3)

        val scored = ArrayList<SearchResult>(index.size)
        for (h in index) {
            var score = 0.0
            // 1. Concept cluster overlap
            if (queryConcepts.isNotEmpty()) {
                val overlap = h.conceptIds.count { it in queryConcepts }
                score += overlap * 25.0
            }
            // 2. Expanded synonym overlap
            var synonymHits = 0
            val matchedSynonyms = HashSet<String>()
            for (ew in expandedWords) {
                if (!ew.contains(' ') && ew in h.uniqueContentWords) {
                    synonymHits++
                    matchedSynonyms.add(ew)
                }
            }
            score += min(synonymHits, 6) * 10.0
            // 3. Tag similarity
            for (tag in h.normTags) {
                if (contentQueryTokens.any { qt -> tag.contains(qt) || boundedEditDistance(qt, tag, 2) <= 2 }) {
                    score += 18.0
                }
            }
            // 4. Character trigram similarity against title + tags (handles heavy typos / morphological variations)
            val titleTrigrams = charNgrams(h.normTitle, 3)
            val jaccard = jaccardSimilarity(queryTrigrams, titleTrigrams)
            score += jaccard * 40.0

            if (score > 1.0) {
                val bestStanza = h.stanzas.firstOrNull { st ->
                    matchedSynonyms.any { it in st.tokens }
                } ?: h.stanzas.firstOrNull()
                scored.add(
                    SearchResult(
                        canto = h.canto,
                        matchType = SearchMatchType.SEMANTIC_SUGGESTION,
                        score = score,
                        matchedStanzaLabel = bestStanza?.label,
                        matchedSnippet = bestStanza?.let {
                            extractBestSnippet(it.rawText, matchedSynonyms, queryTokens)
                        },
                        highlightTerms = matchedSynonyms
                    )
                )
            }
        }

        val top5 = scored.sortedWith(
            compareByDescending<SearchResult> { it.score }
                .thenByDescending { it.canto.veces_usado }
                .thenBy { it.canto.numeroBase }
                .thenBy { it.canto.numberSuffix }
        ).take(5)

        if (top5.isNotEmpty()) return top5

        // Ultimate fallback if query was completely unrecognizable gibberish: return 5 representative/popular hymns
        return index.take(5).map { h ->
            SearchResult(
                canto = h.canto,
                matchType = SearchMatchType.SEMANTIC_SUGGESTION,
                score = 1.0,
                matchedStanzaLabel = h.stanzas.firstOrNull()?.label,
                matchedSnippet = h.stanzas.firstOrNull()?.rawText?.lineSequence()?.take(2)?.joinToString(" / "),
                highlightTerms = emptySet()
            )
        }
    }

    private fun generateDidYouMeanSuggestions(
        normQuery: String,
        queryTokens: List<String>,
        index: List<IndexedHymn>
    ): List<String> {
        val suggestions = LinkedHashSet<String>()

        // 1. If numeric query didn't match, suggest closest valid hymn numbers
        val qNum = HymnNumberFormatter.parseNumericQuery(normQuery)?.first ?: normQuery.toIntOrNull()
        if (qNum != null) {
            index.sortedWith(
                compareBy<IndexedHymn> { abs(it.canto.numeroBase - qNum) }
                    .thenBy { it.canto.numeroBase }
                    .thenBy { it.canto.numberSuffix }
            )
                .take(3)
                .forEach { suggestions.add("${it.canto.displayNumber} - ${formatDisplayTitle(it.canto.titulo)}") }
            return suggestions.take(3).toList()
        }

        // 2. Closest corrected word from the hymnal vocabulary
        if (queryTokens.size == 1) {
            val qt = queryTokens.first()
            val vocab = HashSet<String>(4000)
            for (h in index) {
                vocab.addAll(h.uniqueContentWords)
            }
            val bestWords = vocab
                .asSequence()
                .filter { it.length >= 3 && abs(it.length - qt.length) <= 3 }
                .map { w -> w to boundedEditDistance(qt, w, 3) }
                .filter { it.second <= 3 }
                .sortedWith(compareBy<Pair<String, Int>> { it.second }.thenBy { abs(it.first.length - qt.length) })
                .map { it.first }
                .take(3)
                .toList()
            suggestions.addAll(bestWords)
        }

        // 3. Closest hymn titles by trigram + token overlap
        if (suggestions.size < 3) {
            val qTri = charNgrams(normQuery, 3)
            val bestTitles = index
                .map { h ->
                    val sim = jaccardSimilarity(qTri, charNgrams(h.normTitle, 3))
                    h to sim
                }
                .sortedByDescending { it.second }
                .take(3)
                .map { formatDisplayTitle(it.first.canto.titulo) }
            suggestions.addAll(bestTitles)
        }

        return suggestions.take(3).toList()
    }

    private fun charNgrams(text: String, n: Int): Set<String> {
        val padded = " $text "
        if (padded.length < n) return setOf(padded)
        val out = HashSet<String>(padded.length)
        for (i in 0..(padded.length - n)) {
            out.add(padded.substring(i, i + n))
        }
        return out
    }

    private fun jaccardSimilarity(a: Set<String>, b: Set<String>): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val inter = a.count { it in b }
        val union = a.size + b.size - inter
        return if (union == 0) 0.0 else inter.toDouble() / union.toDouble()
    }

    private fun extractBestSnippet(
        rawText: String,
        matchedTerms: Set<String>,
        queryTokens: List<String>
    ): String {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return ""
        val terms = (matchedTerms + queryTokens).filter { it.length >= 2 }
        if (terms.isEmpty()) return lines.take(2).joinToString(" / ")

        var bestIdx = 0
        var bestHits = -1
        lines.forEachIndexed { idx, line ->
            val normLine = normalizeText(line)
            val hits = terms.count { normLine.contains(it) }
            if (hits > bestHits) {
                bestHits = hits
                bestIdx = idx
            }
        }
        val start = bestIdx.coerceAtMost((lines.size - 2).coerceAtLeast(0))
        return lines.subList(start, min(lines.size, start + 2)).joinToString("\n")
    }

    fun formatDisplayTitle(rawTitle: String): String {
        // Conservar exactamente las mayúsculas y formato editados en Firestore/web.
        return rawTitle
    }

    /**
     * Highlights matched words/phrases inside raw text in bright yellow,
     * preserving original casing, accents, and punctuation.
     */
    fun highlightText(
        rawText: String,
        query: String,
        highlightTerms: Set<String>,
        highlightBg: Color,
        highlightTextColor: Color
    ): AnnotatedString {
        if (query.isBlank() && highlightTerms.isEmpty()) {
            return AnnotatedString(rawText)
        }
        val normQuery = normalizeText(query)
        val qTokens = tokenize(normQuery).filter { it !in STOP_WORDS && it.length >= 2 }
        val allNormTerms = (highlightTerms + qTokens).filter { it.length >= 2 }.toSet()
        if (allNormTerms.isEmpty() && normQuery.length < 2) {
            return AnnotatedString(rawText)
        }

        val rangesToHighlight = ArrayList<IntRange>()

        for (match in WORD_REGEX.findAll(rawText)) {
            val word = match.value
            val normWord = normalizeText(word)
            if (normWord.isEmpty()) continue
            val hit = allNormTerms.any { term ->
                normWord == term ||
                    (term.length >= 4 && normWord.startsWith(term)) ||
                    (term.length >= 3 && boundedEditDistance(normWord, term, maxAllowedEditDistance(term)) <= maxAllowedEditDistance(term))
            }
            if (hit) {
                rangesToHighlight.add(match.range)
            }
        }

        return buildAnnotatedString {
            append(rawText)
            for (range in rangesToHighlight) {
                addStyle(
                    style = SpanStyle(
                        background = highlightBg,
                        color = highlightTextColor,
                        fontWeight = FontWeight.Bold
                    ),
                    start = range.first,
                    end = range.last + 1
                )
            }
        }
    }
}

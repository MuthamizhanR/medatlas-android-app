package com.medatlas.qbank.data

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import org.jsoup.parser.Parser
import java.io.File
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets

data class DynamicConceptExtraction(
    val concepts: List<Pair<String, String>>,
    val diseases: List<Pair<String, String>>,
    val symptoms: List<Pair<String, String>>
)

data class StreamParseSummary(
    val foundTestsList: Boolean,
    val chapterCount: Int,
    val totalQuestions: Int,
    val primaryInstitute: String,
    val primarySubjectId: String,
    val primaryVault: String,
    val firstChapterQuestions: List<QuestionEntity>
)

/**
 * Exact Kotlin port of original MedAtlas `medatlas_parser.js`:
 * - True 4 MB chunked streaming parser for `TESTS_LIST` / `QUIZ_DATA` / `QBANK_DATA` and
 *   multi-chapter `<iframe srcdoc="...">` HTML-entity-encoded Turrit QBank HTMLs (100+ MB safe)
 * - Exact `normalizeQuestionRecord`, `extractPathSegments`, `normalizeSubjectId`, `detectVaultType`, `extractExamBadge`
 * - Exact `extractDynamicConceptsFromText` clinical concept & syndrome miner
 * - Plain external image & media URL extraction + trailing-comma JSON recovery
 */
object StreamingHtmlParser {

    private val testsListStartRegex = Regex(
        "(?:(?:const|let|var|window\\.)\\s*)?(?:TESTS_LIST|QUIZ_DATA|QBANK_DATA|QUESTIONS_LIST|CHAPTERS_DATA|questions|mcqs|qbank)\\s*=\\s*\\[",
        RegexOption.IGNORE_CASE
    )
    private val h2TitleRegex = Regex("<h2\\b[^>]*>([\\s\\S]*?)</h2>", RegexOption.IGNORE_CASE)
    private val trailingCommaRegex = Regex(",\\s*([\\}\\]])")
    private val plainImgUrlRegex = Regex(
        "https?://[^\\s\"'<>]+\\.(?:png|jpe?g|webp|gif|svg)(?:\\?[^\\s\"'<>]*)?",
        RegexOption.IGNORE_CASE
    )
    private val mediaTagSrcRegex = Regex(
        "<(?:video|source|iframe)\\b[^>]+src\\s*=\\s*(?:\"([^\"]+)\"|'([^']+)'|([^\\s>]+))",
        RegexOption.IGNORE_CASE
    )
    private val mediaUrlRegex = Regex(
        "https?://(?:(?:www\\.)?(?:youtube\\.com/watch[^\\s\"'<>]+|youtu\\.be/[^\\s\"'<>]+|vimeo\\.com/[^\\s\"'<>]+|drive\\.google\\.com/[^\\s\"'<>]+)|[^\\s\"'<>]+\\.(?:mp4|webm|m3u8|mov|mp3|m4a)(?:\\?[^\\s\"'<>]*)?)",
        RegexOption.IGNORE_CASE
    )
    private val subjectNoiseRegex = Regex(
        "\\b(?:marrow|prepladder|prep|dams|dbmci|bhatia|cerebellum|btr|first\\s*aid|uworld|amboss|anki|qb|qbank|pyq|pyqs|gt|swt|test|tests|mcqs?|notes?|deck|edition\\s*\\d+|ed\\s*\\d+|20\\d\\d|all|module|modules|subject|subjects|chapter|chapters)\\b",
        RegexOption.IGNORE_CASE
    )
    private val pyqVaultRegex = Regex(
        "\\b(?:pyq|pyqs|previous\\s*year|aiims|ini[\\s\\-]*cet|neet[\\s\\-]*pg|fmge|jipmer|pgi|recall)\\b",
        RegexOption.IGNORE_CASE
    )
    private val examVaultRegex = Regex(
        "\\b(?:gt\\d*|grand\\s*test|swt\\d*|subject\\s*wise\\s*test|mock\\d*|mini\\s*test|sim\\d*|cbt\\d*)\\b",
        RegexOption.IGNORE_CASE
    )
    private val examBadgeRegex = Regex(
        "\\b(INI[\\s\\-]*CET|AIIMS|NEET[\\s\\-]*PG|NEET|FMGE|JIPMER|PGI|GT|SWT)\\s*(?:[A-Za-z]+\\s*)?(20\\d\\d|\\d{1,3})\\b",
        RegexOption.IGNORE_CASE
    )
    private val pathSplitRegex = Regex("[/\\\\>|]|::")

    // Dynamic clinical concept miner (ported verbatim from medatlas_parser.js)
    private val CONCEPT_STOP_WORDS = setOf(
        "the", "and", "for", "with", "from", "that", "this", "these", "those", "which", "what", "when", "where", "who", "whom", "whose",
        "patient", "patients", "male", "female", "year", "years", "old", "presents", "presented", "presenting", "history", "clinical",
        "diagnosis", "diagnosed", "treatment", "management", "therapy", "following", "except", "correct", "incorrect", "answer", "option",
        "question", "true", "false", "most", "common", "commonly", "seen", "associated", "causes", "cause", "caused", "feature", "features",
        "finding", "findings", "normal", "abnormal", "increased", "decreased", "high", "low", "acute", "chronic", "primary", "secondary",
        "severe", "mild", "moderate", "early", "late", "first", "second", "third", "stage", "type", "grade", "class", "group", "level",
        "blood", "serum", "plasma", "urine", "tissue", "cell", "cells", "body", "bodies", "organ", "system", "area", "site", "part",
        "case", "cases", "study", "test", "tests", "sign", "signs", "symptom", "symptoms", "disease", "diseases", "syndrome", "syndromes",
        "disorder", "disorders", "condition", "conditions", "lesion", "lesions", "mass", "pain", "fever", "note", "notes", "pearl", "explanation"
    )
    private val LEADING_FILLER_WORDS = setOf(
        "the", "a", "an", "of", "in", "on", "with", "for", "to", "and", "or", "by", "at", "from", "this", "that",
        "these", "his", "her", "its", "their", "most", "more", "less", "some", "any", "all", "no", "not", "seen",
        "show", "shows", "called", "known", "present", "presents"
    )
    private val DISEASE_HEAD_SET = setOf(
        "syndrome", "disease", "carcinoma", "sarcoma", "lymphoma", "leukemia", "anemia", "anaemia",
        "vasculitis", "nephritis", "hepatitis", "meningitis", "cardiomyopathy", "deficiency",
        "toxicity", "poisoning", "palsy", "neuropathy", "fracture", "diverticulum", "stenosis", "hernia"
    )
    private val PHRASE_HEAD_RE = Regex(
        "\\b([A-Za-z][a-zA-Z0-9'’\\-]{2,}(?:[\\s\\-][A-Za-z0-9'’\\-]{2,}){0,2})\\s+(syndrome|disease|triad|pentad|sign|reflex|phenomenon|bodies|body|granules|rosettes|cells|smear|test|maneuver|fracture|palsy|neuropathy|carcinoma|sarcoma|lymphoma|leukemia|anemia|anaemia|vasculitis|nephritis|hepatitis|meningitis|cardiomyopathy|deficiency|toxicity|poisoning|chromosome|translocation|appearance|lesion|nodules|spots|patch|ring|spine|colon|heart|ulcer|diverticulum|stenosis|hernia)\\b",
        RegexOption.IGNORE_CASE
    )
    private val NARRATIVE_PREFIX_RE = Regex(
        "^(?:.*\\b(?:with|of|in|for|by|from|and|or|to|as|is|was|are|has|have|had|child|patient|man|woman|boy|girl|male|female|shows?|presents?|called|known)\\s+)",
        RegexOption.IGNORE_CASE
    )
    private val GENETIC_MARKER_RE = Regex(
        "\\bt\\s*\\(\\s*\\d{1,2}\\s*;\\s*\\d{1,2}\\s*\\)|\\b(?:HLA-[A-Z0-9]+|CD\\d{1,3}[a-z]?|IL-\\d{1,2}|Ig[GMAED]|MEN\\s*[12][AB]?|BRCA[12]|BCR-ABL|PML-RARA|JAK2|BRAF|TP53|KRAS|EGFR|HER2|c-MYC|BCL-2|45,?XO|47,?XXY|trisomy\\s+\\d{1,2})\\b"
    )
    private val MED_MORPH_RE = Regex(
        "\\b([a-z]{4,}(?:itis|osis|oma|pathy|megaly|penia|philia|emia|aemia|uria|plasia|rrhea|rrhoea|scopy|graphy|statin|pril|sartan|olol|cillin|mycin|azole|mab|nib|vir|zole|dipine|prazole))\\b",
        RegexOption.IGNORE_CASE
    )
    private val SYMPTOM_HEAD_RE = Regex(
        "\\b(?:[a-z]{3,}\\s+)?(?:triad|sign|reflex|rash|ptosis|miosis|anhidrosis|jaundice|hematuria|haematuria|hemoptysis|haemoptysis|diplopia|ataxia|chorea|dysphagia|pruritus|erythema|splenomegaly|hepatomegaly|lymphadenopathy|cyanosis|clubbing|murmur|edema|oedema|ascites|seizure|seizures|tremor|rigidity|hypocalcemia|hyperkalemia|hyponatremia|eosinophilia|thrombocytopenia|pancytopenia|proteinuria|oliguria|polyuria|photophobia|nystagmus|vertigo|tinnitus|stridor|wheezing|petechiae|purpura|vesicles|bullae|alopecia|hypoglycemia|hyperglycemia|acidosis|alkalosis|arrhythmia|bradycardia|tachycardia|hypotension|hypertension|hemolysis|haemolysis|steatorrhea|melena|hematemesis|epistaxis|amenorrhea|galactorrhea|hirsutism|gynecomastia|exophthalmos|papilledema|scotoma|hemiparesis|paraplegia|aphasia|dysarthria|hyperreflexia|hyporeflexia|fasciculations|myoclonus|dystonia|opisthotonus|trismus|keratitis|uveitis|conjunctivitis|arthralgia|arthritis|myalgia|synovitis|granuloma|cavitation|consolidation|effusion|pneumothorax|calcification|osteolysis|periosteal)\\b",
        RegexOption.IGNORE_CASE
    )

    private val fileExtRegex = Regex("\\.(?:html?|apkg|json|zip|csv|tsv|txt)$", RegexOption.IGNORE_CASE)
    private val sepRegex = Regex("[_\\-]+")
    private val wsRegex = Regex("\\s+")

    private val compiledSubjectAliases: List<Pair<Regex, String>> by lazy {
        CurriculumCatalog.SUBJECT_ALIASES.entries
            .sortedByDescending { it.key.length }
            .filter { it.key.length >= 3 }
            .map { (alias, subId) ->
                val pattern = if (alias.contains('.')) {
                    "(?:^|\\W)${Regex.escape(alias)}(?:$|\\W)"
                } else {
                    "\\b${Regex.escape(alias)}\\b"
                }
                Regex(pattern, RegexOption.IGNORE_CASE) to subId
            }
    }

    private val instituteMatchers: List<Pair<Regex, String>> = listOf(
        Regex("\\bmarrow\\b") to "Marrow",
        Regex("\\bprepladder\\b|\\bprep\\s*ladder\\b|\\bprep\\s") to "PrepLadder",
        Regex("\\bdams\\b|\\bemedicoz\\b|\\bdqb\\b") to "DAMS",
        Regex("\\bdbmci\\b|\\bbhatia\\b|\\begurukul\\b|\\be\\s*gurukul\\b") to "DBMCI / Bhatia",
        Regex("\\bcerebellum\\b|\\bcereb\\b") to "Cerebellum",
        Regex("\\bbtr\\b|\\bzainab\\b") to "BTR",
        Regex("\\bfirst\\s*aid\\b|\\busmle\\b") to "First Aid",
        Regex("\\bosmosis\\b") to "Osmosis",
        Regex("\\buworld\\b|\\bamboss\\b|\\bdoctutorials\\b|\\bdoctut\\b") to "UWorld / Amboss",
        Regex("\\banki\\b") to "Anki"
    )

    // -------------------------------------------------------------------------
    // 1. MULTI-INSTITUTE / 19-SUBJECT PATH RESOLVER (EXACT medatlas_parser.js)
    // -------------------------------------------------------------------------
    fun extractPathSegments(parsed: JsonObject?): List<String> {
        if (parsed == null) return emptyList()
        val segs = mutableListOf<String>()
        fun pushEl(el: JsonElement?) {
            when (el) {
                is JsonArray -> el.forEach { pushEl(it) }
                is JsonPrimitive -> {
                    val s = el.contentOrNull ?: return
                    ImportersAndCrypto.cleanAntiBotText(s).split(pathSplitRegex).forEach { part ->
                        val t = part.trim()
                        if (t.isNotEmpty()) segs += t
                    }
                }
                else -> Unit
            }
        }
        pushEl(parsed["path"])
        pushEl(parsed["breadcrumbs"])
        pushEl(parsed["folder"])
        pushEl(parsed["category"])
        return segs
    }

    private val usmleSourceHintRegex = Regex("\\b(?:usmle|uworld|nbme|amboss|first\\s*aid|pathoma|sketchy|step\\s*[123]|ck)\\b", RegexOption.IGNORE_CASE)

    fun normalizeSubjectId(candidates: List<String>, fallbackFilename: String = ""): String {
        val all = buildList {
            addAll(candidates)
            if (fallbackFilename.isNotBlank()) add(fallbackFilename)
        }
        val combinedHint = all.joinToString(" ")
        val isUsmleSource = usmleSourceHintRegex.containsMatchIn(combinedHint)

        for (cand in all) {
            if (cand.isBlank()) continue
            val parts = ImportersAndCrypto.cleanAntiBotText(cand)
                .split(pathSplitRegex)
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .reversed()
            val toCheck = if (parts.size > 1) parts + cand else listOf(cand)
            for (piece in toCheck) {
                var s = ImportersAndCrypto.cleanAntiBotText(piece).lowercase()
                s = fileExtRegex.replace(s, "")
                s = sepRegex.replace(s, " ")
                s = subjectNoiseRegex.replace(s, " ")
                s = wsRegex.replace(s, " ").trim()
                if (s.isEmpty()) continue
                if (isUsmleSource) {
                    CurriculumCatalog.USMLE_ALIASES[s]?.let { return it }
                    for ((alias, usmleId) in CurriculumCatalog.USMLE_ALIASES) {
                        if (s.contains(alias)) return usmleId
                    }
                }
                CurriculumCatalog.SUBJECT_ALIASES[s]?.let { return it }
                for ((regex, subId) in compiledSubjectAliases) {
                    if (regex.containsMatchIn(s)) return subId
                }
            }
        }
        return if (isUsmleSource) "usmle_gen" else "medicine"
    }

    private fun matchInstituteToken(raw: String): String? {
        val hay = sepRegex.replace(raw.lowercase(), " ")
        for ((re, inst) in instituteMatchers) {
            if (re.containsMatchIn(hay)) return inst
        }
        return null
    }

    fun detectInstituteWithPath(filename: String, pathArr: List<String>, sampleText: String, override: String): String {
        if (override != "auto" && override.isNotBlank()) return override
        if (pathArr.isNotEmpty()) {
            matchInstituteToken(pathArr.joinToString(" "))?.let { return it }
        }
        matchInstituteToken(filename)?.let { return it }
        matchInstituteToken(sampleText.take(800))?.let { return it }
        if (filename.lowercase().endsWith(".apkg")) return "Anki"
        return "Custom"
    }

    fun detectVaultType(filename: String, pathArr: List<String>, title: String, override: String): String {
        if (override != "auto" && override.isNotBlank()) return override
        val hay = sepRegex.replace("$filename ${pathArr.joinToString(" ")} $title".lowercase(), " ")
        return when {
            pyqVaultRegex.containsMatchIn(hay) -> "pyq"
            examVaultRegex.containsMatchIn(hay) -> "exam"
            else -> "qbank"
        }
    }

    fun extractExamBadge(title: String, vault: String): String {
        val t = ImportersAndCrypto.cleanAntiBotText(title)
        val m = examBadgeRegex.find(t)
        if (m != null) {
            return "${wsRegex.replace(m.groupValues[1].uppercase(), "-")} ${m.groupValues[2]}"
        }
        return when (vault) {
            "pyq" -> "PYQ"
            "exam" -> "EXAM"
            else -> ""
        }
    }

    // -------------------------------------------------------------------------
    // 2. DYNAMIC CLINICAL CONCEPT MINER (PORTED FROM medatlas_parser.js)
    // -------------------------------------------------------------------------
    fun extractDynamicConceptsFromText(plainText: String, extraClozes: List<String> = emptyList()): DynamicConceptExtraction {
        if (plainText.length < 10) return DynamicConceptExtraction(emptyList(), emptyList(), emptyList())
        val concepts = LinkedHashMap<String, String>()
        val diseases = LinkedHashMap<String, String>()
        val symptoms = LinkedHashMap<String, String>()

        fun normalizeKey(raw: String): String = raw.lowercase()
            .replace(Regex("['’]s\\b"), "")
            .replace(Regex("[^a-z0-9();\\-]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        fun addTerm(raw: String, target: MutableMap<String, String>) {
            val clean = raw.replace(Regex("\\s+"), " ").trim()
            if (clean.length !in 4..48) return
            val words = clean.lowercase().split(Regex("\\s+"))
            if (words.all { it in CONCEPT_STOP_WORDS }) return
            if (words.size == 1 && (clean.length < 6 || words[0] in CONCEPT_STOP_WORDS)) return
            if (words.size > 1 && words[0] in LEADING_FILLER_WORDS) return
            val key = normalizeKey(clean)
            if (key.length < 4 || key in CONCEPT_STOP_WORDS) return
            if (!target.containsKey(key)) {
                target[key] = clean.replaceFirstChar { it.uppercaseChar() }
            }
        }

        for (m in PHRASE_HEAD_RE.findAll(plainText)) {
            val trimmedPrefix = NARRATIVE_PREFIX_RE.replace(m.groupValues[1], "").trim()
            if (trimmedPrefix.isEmpty()) continue
            val full = "$trimmedPrefix ${m.groupValues[2]}".trim()
            val head = m.groupValues[2].lowercase()
            addTerm(full, concepts)
            if (head in DISEASE_HEAD_SET) addTerm(full, diseases) else addTerm(full, symptoms)
        }

        for (m in GENETIC_MARKER_RE.findAll(plainText)) {
            val tok = m.value.trim()
            addTerm(tok, concepts)
            addTerm(tok, symptoms)
        }

        for (m in MED_MORPH_RE.findAll(plainText)) {
            val tok = m.groupValues[1].trim()
            addTerm(tok, concepts)
            if (Regex("(?:itis|osis|oma|pathy|emia|aemia)$", RegexOption.IGNORE_CASE).containsMatchIn(tok) &&
                !SYMPTOM_HEAD_RE.containsMatchIn(tok)
            ) {
                addTerm(tok, diseases)
            } else if (Regex("(?:megaly|penia|philia|uria|rrhea|rrhoea)$", RegexOption.IGNORE_CASE).containsMatchIn(tok)) {
                addTerm(tok, symptoms)
            }
        }

        for (m in SYMPTOM_HEAD_RE.findAll(plainText)) {
            val sym = m.value.trim()
            val words = sym.lowercase().split(Regex("\\s+"))
            val cleanedSym = if (words.size > 1 && words[0] in CONCEPT_STOP_WORDS) words.drop(1).joinToString(" ") else sym
            if (cleanedSym.length >= 4 && cleanedSym.lowercase() !in CONCEPT_STOP_WORDS) {
                addTerm(cleanedSym, symptoms)
            }
        }

        for (cz in extraClozes) {
            if (cz.length in 4..42) addTerm(cz, concepts)
        }

        return DynamicConceptExtraction(
            concepts = concepts.entries.map { it.key to it.value },
            diseases = diseases.entries.map { it.key to it.value },
            symptoms = symptoms.entries.map { it.key to it.value }
        )
    }

    // -------------------------------------------------------------------------
    // 3. SAFE JSON OBJECT PARSER & IMAGE / MEDIA EXTRACTORS
    // -------------------------------------------------------------------------
    fun safeParseJsonObject(rawObjStr: String): JsonObject? {
        runCatching {
            return ImportersAndCrypto.json.parseToJsonElement(rawObjStr) as? JsonObject
        }
        val cleaned = trailingCommaRegex.replace(ImportersAndCrypto.stripZeroWidth(rawObjStr), "$1")
        return runCatching {
            ImportersAndCrypto.json.parseToJsonElement(cleaned) as? JsonObject
        }.getOrNull()
    }

    fun extractPlainImageUrls(text: String?): List<String> {
        if (text.isNullOrBlank()) return emptyList()
        val cleaned = ImportersAndCrypto.stripZeroWidth(text)
        return plainImgUrlRegex.findAll(cleaned).map { it.value.trim() }.distinct().toList()
    }

    private fun extractImageUrlsFromJsonFields(obj: JsonObject, keys: List<String>, vararg htmlSources: String?): List<String> {
        val urls = LinkedHashSet<String>()
        fun pushUrl(u: String?) {
            if (u.isNullOrBlank()) return
            var s = ImportersAndCrypto.stripZeroWidth(u).trim()
            if (s.isEmpty() || s.equals("null", true) || s.equals("undefined", true)) return
            if (s.startsWith("//")) s = "https:$s"
            urls += s
        }
        fun walk(el: JsonElement?) {
            when (el) {
                is JsonPrimitive -> pushUrl(el.contentOrNull)
                is JsonArray -> el.forEach { walk(it) }
                is JsonObject -> pushUrl(el.str("url", "src", "image", "link", "href", "path"))
                else -> Unit
            }
        }
        for (k in keys) walk(obj[k])
        for (h in htmlSources) {
            if (h.isNullOrBlank()) continue
            urls += ImportersAndCrypto.extractImageUrls(h)
            urls += extractPlainImageUrls(h)
        }
        return urls.toList()
    }

    private fun extractMediaUrlsFromJsonFields(obj: JsonObject, keys: List<String>, vararg htmlSources: String?): List<String> {
        val urls = LinkedHashSet<String>()
        fun pushUrl(u: String?) {
            if (u.isNullOrBlank()) return
            var s = ImportersAndCrypto.stripZeroWidth(u).trim()
            if (s.isEmpty() || s.equals("null", true) || s.equals("undefined", true)) return
            if (s.startsWith("//")) s = "https:$s"
            if (!s.startsWith("http://", true) && !s.startsWith("https://", true)) return
            if (Regex("\\.(?:png|jpe?g|webp|gif|svg)(?:\\?|$)", RegexOption.IGNORE_CASE).containsMatchIn(s)) return
            urls += s
        }
        fun walk(el: JsonElement?) {
            when (el) {
                is JsonPrimitive -> pushUrl(el.contentOrNull)
                is JsonArray -> el.forEach { walk(it) }
                is JsonObject -> pushUrl(el.str("url", "src", "link", "href", "video_url"))
                else -> Unit
            }
        }
        for (k in keys) walk(obj[k])
        for (h in htmlSources) {
            if (h.isNullOrBlank()) continue
            val ch = ImportersAndCrypto.stripZeroWidth(h)
            for (m in mediaTagSrcRegex.findAll(ch)) {
                pushUrl(m.groupValues[1].ifBlank { m.groupValues[2].ifBlank { m.groupValues[3] } })
            }
            for (m in mediaUrlRegex.findAll(ch)) {
                pushUrl(m.value)
            }
        }
        return urls.toList()
    }

    // -------------------------------------------------------------------------
    // 4. EXACT `normalizeQuestionRecord` PORT (from medatlas_parser.js)
    // -------------------------------------------------------------------------
    fun normalizeQuestionRecord(
        q: JsonObject,
        moduleId: String,
        chapterId: String,
        chapterTitle: String,
        subjectId: String,
        institute: String,
        vault: String,
        questionNumber: Int,
        imagesDir: File? = null,
        relativeImageMap: Map<String, String> = emptyMap()
    ): QuestionEntity? {
        val rawStemPrimary = q.str("raw_text", "text", "question", "stem", "question_text", "questionText")
        val rawTextField = q.str("text")
        val stemClean = ImportersAndCrypto.cleanAntiBotText(rawStemPrimary)
        val qImages = extractImageUrlsFromJsonFields(
            q,
            listOf("question_images", "images", "image", "q_images", "stem_images", "imageUrl", "image_url"),
            rawStemPrimary,
            rawTextField
        )
        if (stemClean.isBlank() && qImages.isEmpty()) return null
        if (stemClean.equals("What is 2 + 2?", ignoreCase = true)) return null

        val optLabels = mutableListOf<String>()
        val optTexts = mutableListOf<String>()
        val optImagesAll = mutableListOf<String>()
        var ansIdx = -1

        val optsEl = q["options"] ?: q["choices"]
        if (optsEl is JsonArray) {
            optsEl.forEachIndexed { oi, item ->
                val defaultLbl = ('A' + oi).toString()
                when (item) {
                    is JsonObject -> {
                        val lbl = ImportersAndCrypto.cleanAntiBotText(item.str("label")).ifBlank { defaultLbl }
                        val rawOpt = item.str("text", "value", "option", "option_text", "body")
                        val txt = ImportersAndCrypto.cleanAntiBotText(rawOpt)
                        val oImgs = extractImageUrlsFromJsonFields(item, listOf("images", "image", "img"), rawOpt)
                        val corr = item.bool("correct", "is_correct", "isCorrect", "isRight")
                        if (txt.isNotBlank() || oImgs.isNotEmpty()) {
                            if (corr && ansIdx < 0) ansIdx = optTexts.size
                            optLabels += lbl
                            optTexts += txt.ifBlank { "[Option $lbl Image]" }
                            optImagesAll += oImgs
                        }
                    }
                    is JsonPrimitive -> {
                        val rawOpt = item.contentOrNull.orEmpty()
                        val txt = ImportersAndCrypto.cleanAntiBotText(rawOpt)
                        val oImgs = extractImageUrlsFromJsonFields(JsonObject(emptyMap()), emptyList(), rawOpt)
                        if (txt.isNotBlank() || oImgs.isNotEmpty()) {
                            optLabels += defaultLbl
                            optTexts += txt.ifBlank { "[Option $defaultLbl Image]" }
                            optImagesAll += oImgs
                        }
                    }
                    else -> Unit
                }
            }
        }

        // Fallback to flat option keys (a/b/c/d, option_a..option_d) if options array wasn't present
        if (optTexts.size < 2) {
            val flatKeySets = listOf(
                listOf("a", "b", "c", "d", "e"),
                listOf("option_a", "option_b", "option_c", "option_d", "option_e"),
                listOf("optionA", "optionB", "optionC", "optionD", "optionE"),
                listOf("opt1", "opt2", "opt3", "opt4", "opt5")
            )
            for (keys in flatKeySets) {
                val found = keys.mapNotNull { k ->
                    ImportersAndCrypto.cleanAntiBotText(q.str(k)).takeIf { it.isNotBlank() }
                }
                if (found.size >= 2) {
                    found.forEachIndexed { i, t ->
                        optLabels += ('A' + i).toString()
                        optTexts += t
                    }
                    break
                }
            }
        }

        if (optTexts.size < 2) return null

        // Resolve answer index via `correct_answer` / `correctIndex` / `answer`
        if (ansIdx !in optTexts.indices) {
            val caRaw = q.str("correct_answer", "correctAnswer", "correct_option", "correctOption", "correctIndex", "correct", "answer", "ans")
            if (caRaw.isNotBlank()) {
                val ca = ImportersAndCrypto.cleanAntiBotText(caRaw).trim().uppercase()
                ansIdx = optLabels.indexOfFirst { it.uppercase() == ca }
                if (ansIdx < 0) {
                    ansIdx = optTexts.indices.firstOrNull { oi ->
                        ('A' + oi).toString() == ca || oi.toString() == ca
                    } ?: -1
                }
                if (ansIdx < 0) {
                    ansIdx = HtmlQbankParser.resolveAnswerStringToIndex(ca, optTexts)
                }
            }
        }
        if (ansIdx !in optTexts.indices) ansIdx = 0

        val rawExp = q.str("explanation", "solution", "rationale", "ans_desc", "exp")
        val rawPearl = q.str("pearl", "clinicalPearl", "clinical_pearl", "high_yield", "key_point")
        var explanationClean = ImportersAndCrypto.cleanAntiBotText(rawExp)
        var pearlClean = ImportersAndCrypto.cleanAntiBotText(rawPearl)
        if (pearlClean.isBlank() && explanationClean.isNotBlank()) {
            val (e, p) = StructuredParsers.splitInlinePearl(explanationClean)
            explanationClean = e
            pearlClean = p
        }

        val expImages = extractImageUrlsFromJsonFields(
            q,
            listOf("explanation_images", "exp_images", "solution_images", "answer_images"),
            rawExp
        )
        val videoUrls = extractMediaUrlsFromJsonFields(
            q,
            listOf("video", "video_url", "video_link", "videos", "explanation_video"),
            rawExp
        )
        val audioUrls = extractMediaUrlsFromJsonFields(q, listOf("audio", "audio_url", "audios"))

        val questionRawImages = LinkedHashSet<String>().apply {
            addAll(qImages)
            addAll(optImagesAll)
        }.toList()
        val persistedQuestionImages = ImportersAndCrypto.persistImagesOffline(questionRawImages, imagesDir, relativeImageMap)
        val persistedExplanationImages = ImportersAndCrypto.persistImagesOffline(expImages, imagesDir, relativeImageMap)

        val finalStem = stemClean.ifBlank { "Identify the finding shown in the image below:" }
        val finalExp = explanationClean.ifBlank { "Correct option: ${optLabels.getOrElse(ansIdx) { ('A' + ansIdx).toString() }}. ${optTexts[ansIdx]}" }
        val buzz = ImportersAndCrypto.extractBuzzwords("$finalStem $finalExp $pearlClean")

        return QuestionEntity(
            id = "${moduleId}_q_$questionNumber",
            moduleId = moduleId,
            chapterId = chapterId,
            chapterTitle = chapterTitle,
            subjectId = subjectId,
            institute = institute,
            vault = vault,
            questionNumber = questionNumber,
            stem = finalStem,
            optionsJson = ImportersAndCrypto.json.encodeToString(optTexts),
            correctIndex = ansIdx.coerceIn(0, optTexts.lastIndex),
            explanation = finalExp,
            clinicalPearl = pearlClean,
            imageUrlsJson = ImportersAndCrypto.json.encodeToString(persistedQuestionImages),
            explanationImagesJson = ImportersAndCrypto.json.encodeToString(persistedExplanationImages),
            videoUrlsJson = ImportersAndCrypto.json.encodeToString(videoUrls),
            audioUrlsJson = ImportersAndCrypto.json.encodeToString(audioUrls),
            buzzwordsCsv = buzz.joinToString(",")
        )
    }

    // -------------------------------------------------------------------------
    // 5. TRUE 4 MB CHUNKED STREAMING HTML PARSER (`TESTS_LIST` / `QUIZ_DATA` / `QBANK_DATA`)
    //    Handles 100+ MB Marrow/PrepLadder/DAMS/Cerebellum HTML files with < 25 MB RAM!
    // -------------------------------------------------------------------------
    fun streamParseHtml(
        inputStream: InputStream,
        totalBytes: Long,
        filename: String,
        moduleId: String,
        instituteOverride: String,
        subjectOverride: String,
        vaultOverride: String,
        imagesDir: File? = null,
        relativeImageMap: Map<String, String> = emptyMap(),
        onProgress: ((Float, String) -> Unit)? = null,
        onChapterBatch: (List<QuestionEntity>) -> Unit
    ): StreamParseSummary {
        val reader = InputStreamReader(inputStream, StandardCharsets.UTF_8)
        val chunkBuf = CharArray(2 * 1024 * 1024) // ~4 MB UTF-16 chunk buffer
        var bytesReadApprox = 0L
        var sampleText = ""

        var foundTestsList = false
        var inArray = false
        var entityEncoded = false
        var multiArrayMode = false
        var currentSrcdocChapterTitle = ""
        var headerCarry = ""
        var entityCarry = ""

        // Per-chapter metadata cache (avoids recomputing institute/subject/vault on every flat question)
        var cachedFlatKey = ""
        var cachedFlatInst = ""
        var cachedFlatSub = ""
        var cachedFlatVault = ""

        // O(N) streaming JSON object extractor state across chunk boundaries
        var depth = 0
        var inStr = false
        var esc = false
        val objBuf = StringBuilder(32 * 1024)

        var chapterCount = 0
        var totalQuestions = 0
        var primaryInstitute = if (instituteOverride != "auto") instituteOverride else ""
        var primarySubjectId = if (subjectOverride != "auto") subjectOverride else ""
        var primaryVault = if (vaultOverride != "auto") vaultOverride else ""
        var firstChapterQuestions: List<QuestionEntity> = emptyList()
        val flatQuestionAccumulator = mutableListOf<QuestionEntity>()

        fun flushFlatAccumulator(chapterDone: Boolean) {
            if (flatQuestionAccumulator.isNotEmpty()) {
                val batch = flatQuestionAccumulator.toList()
                flatQuestionAccumulator.clear()
                if (chapterDone) chapterCount++
                totalQuestions += batch.size
                if (firstChapterQuestions.isEmpty()) firstChapterQuestions = batch
                onChapterBatch(batch)
            }
        }

        fun processParsedObject(parsed: JsonObject) {
            val qArr = (parsed["questions"] ?: parsed["mcqs"]) as? JsonArray
            if (qArr != null && qArr.isNotEmpty()) {
                val pathArr = extractPathSegments(parsed)
                val baseTitle = ImportersAndCrypto.cleanAntiBotText(
                    parsed.str("title", "name").ifBlank { filename.substringBeforeLast(".") }
                ).ifBlank { "Chapter ${chapterCount + 1}" }

                val inst = detectInstituteWithPath(filename, pathArr, "$baseTitle $sampleText", instituteOverride)
                val subCandidates = buildList {
                    parsed.str("subject", "subject_name", "subjectId").takeIf { it.isNotBlank() }?.let { add(it) }
                    addAll(pathArr.reversed())
                    add(baseTitle)
                }
                val subId = if (subjectOverride != "auto" && CurriculumCatalog.SUBJECT_BY_ID.containsKey(subjectOverride)) {
                    subjectOverride
                } else {
                    normalizeSubjectId(subCandidates, filename)
                }
                val vault = detectVaultType(filename, pathArr, baseTitle, vaultOverride)
                val chapterOrder = chapterCount
                val chapterId = "${moduleId}_ch_${"%04d".format(chapterOrder)}_${baseTitle.lowercase().hashCode()}"

                val chapterQuestions = mutableListOf<QuestionEntity>()
                for (qEl in qArr) {
                    val qObj = qEl as? JsonObject ?: continue
                    val norm = normalizeQuestionRecord(
                        q = qObj,
                        moduleId = moduleId,
                        chapterId = chapterId,
                        chapterTitle = baseTitle,
                        subjectId = subId,
                        institute = inst,
                        vault = vault,
                        questionNumber = totalQuestions + chapterQuestions.size + 1,
                        imagesDir = imagesDir,
                        relativeImageMap = relativeImageMap
                    )
                    if (norm != null) chapterQuestions += norm
                }

                if (chapterQuestions.isNotEmpty()) {
                    chapterCount++
                    totalQuestions += chapterQuestions.size
                    if (primaryInstitute.isBlank()) primaryInstitute = inst
                    if (primarySubjectId.isBlank()) primarySubjectId = subId
                    if (primaryVault.isBlank()) primaryVault = vault
                    if (firstChapterQuestions.isEmpty()) firstChapterQuestions = chapterQuestions
                    onChapterBatch(chapterQuestions)
                }
            } else {
                // Support flat question array inside QUIZ_DATA / <iframe srcdoc="... questions = [{&quot;...}]">
                val baseTitle = filename.substringBeforeLast(".").ifBlank { "Imported QBank" }
                val chTitle = currentSrcdocChapterTitle.ifBlank {
                    parsed.str("chapter", "chapterTitle", "topic")
                }.ifBlank { baseTitle }
                val flatSubHint = parsed.str("subject", "chapter")
                val cacheKey = "$chTitle|$flatSubHint"
                val (inst, subId, vault) = if (cacheKey == cachedFlatKey && cachedFlatInst.isNotBlank()) {
                    Triple(cachedFlatInst, cachedFlatSub, cachedFlatVault)
                } else {
                    val i = detectInstituteWithPath(filename, emptyList(), "$chTitle $sampleText", instituteOverride)
                    val s = if (subjectOverride != "auto" && CurriculumCatalog.SUBJECT_BY_ID.containsKey(subjectOverride)) {
                        subjectOverride
                    } else {
                        normalizeSubjectId(listOf(flatSubHint, chTitle, baseTitle), filename)
                    }
                    val v = detectVaultType(filename, emptyList(), "$chTitle $baseTitle", vaultOverride)
                    cachedFlatKey = cacheKey
                    cachedFlatInst = i
                    cachedFlatSub = s
                    cachedFlatVault = v
                    Triple(i, s, v)
                }
                val chId = "${moduleId}_ch_${"%04d".format(chapterCount)}_${chTitle.lowercase().hashCode()}"
                val norm = normalizeQuestionRecord(
                    q = parsed,
                    moduleId = moduleId,
                    chapterId = chId,
                    chapterTitle = chTitle,
                    subjectId = subId,
                    institute = inst,
                    vault = vault,
                    questionNumber = totalQuestions + flatQuestionAccumulator.size + 1,
                    imagesDir = imagesDir,
                    relativeImageMap = relativeImageMap
                )
                if (norm != null) {
                    flatQuestionAccumulator += norm
                    if (primaryInstitute.isBlank()) primaryInstitute = inst
                    if (primarySubjectId.isBlank()) primarySubjectId = subId
                    if (primaryVault.isBlank()) primaryVault = vault
                    if (flatQuestionAccumulator.size >= 400) {
                        flushFlatAccumulator(chapterDone = false)
                    }
                }
            }
        }

        fun updateLatestH2Title(segment: String) {
            var lastTitle = ""
            for (h2m in h2TitleRegex.findAll(segment)) {
                val cleaned = ImportersAndCrypto.cleanAntiBotText(h2m.groupValues[1])
                if (cleaned.isNotBlank() && cleaned.length <= 140 && !cleaned.equals("Instructions", true)) {
                    lastTitle = cleaned
                }
            }
            if (lastTitle.isNotBlank()) {
                currentSrcdocChapterTitle = lastTitle
            }
        }

        var doneFile = false
        while (!doneFile) {
            val n = reader.read(chunkBuf)
            val isEof = n <= 0
            if (isEof && headerCarry.isEmpty() && entityCarry.isEmpty()) break

            val chunkStr = if (n > 0) String(chunkBuf, 0, n) else ""
            if (n > 0) {
                bytesReadApprox += n
                if (sampleText.isEmpty()) sampleText = chunkStr.take(2000)
                if (!multiArrayMode && chunkStr.contains("srcdoc=", ignoreCase = true)) {
                    multiArrayMode = true
                }
            }

            val workStr = if (inArray) {
                val combined = entityCarry + chunkStr
                entityCarry = ""
                combined
            } else {
                val combined = headerCarry + chunkStr
                headerCarry = ""
                combined
            }

            var cursor = 0
            while (cursor < workStr.length && !doneFile) {
                if (!inArray) {
                    val m = testsListStartRegex.find(workStr, cursor)
                    if (m == null) {
                        updateLatestH2Title(workStr.substring(cursor))
                        if (!isEof) {
                            headerCarry = workStr.takeLast(200)
                        }
                        break
                    }
                    updateLatestH2Title(workStr.substring(cursor, m.range.first))
                    val afterBracket = m.range.last + 1
                    if (!isEof && workStr.length - afterBracket < 32) {
                        headerCarry = workStr.substring(m.range.first)
                        break
                    }
                    var p = afterBracket
                    while (p < workStr.length && workStr[p].isWhitespace()) p++
                    if (p < workStr.length && workStr[p] == ']') {
                        // Skip empty initializer arrays such as `let questions = [];`
                        cursor = p + 1
                        continue
                    }
                    val peek = workStr.substring(p, minOf(workStr.length, p + 32))
                    entityEncoded = peek.contains("&quot;")
                    if (entityEncoded) multiArrayMode = true
                    foundTestsList = true
                    inArray = true
                    depth = 0
                    inStr = false
                    esc = false
                    objBuf.setLength(0)
                    cursor = p
                }

                if (inArray) {
                    while (cursor < workStr.length) {
                        if (entityEncoded && !isEof && workStr.length - cursor < 6) {
                            entityCarry = workStr.substring(cursor)
                            cursor = workStr.length
                            break
                        }
                        if (depth == 0) {
                            val ch = workStr[cursor]
                            if (ch == '{') {
                                depth = 1
                                inStr = false
                                esc = false
                                objBuf.setLength(0)
                                objBuf.append('{')
                                cursor++
                            } else if (ch == ']') {
                                inArray = false
                                flushFlatAccumulator(chapterDone = true)
                                cursor++
                                if (!multiArrayMode && totalQuestions > 0) {
                                    doneFile = true
                                }
                                break
                            } else {
                                cursor++
                            }
                        } else {
                            if (entityEncoded && workStr.startsWith("&quot;", cursor)) {
                                objBuf.append("&quot;")
                                if (inStr) {
                                    if (esc) esc = false else inStr = false
                                } else {
                                    inStr = true
                                }
                                cursor += 6
                                continue
                            }
                            val ch = workStr[cursor]
                            objBuf.append(ch)
                            cursor++
                            if (inStr) {
                                if (esc) {
                                    esc = false
                                } else if (ch == '\\') {
                                    esc = true
                                } else if (!entityEncoded && ch == '"') {
                                    inStr = false
                                }
                            } else {
                                when {
                                    !entityEncoded && ch == '"' -> inStr = true
                                    ch == '{' -> depth++
                                    ch == '}' -> {
                                        depth--
                                        if (depth == 0) {
                                            val rawObj = objBuf.toString()
                                            objBuf.setLength(0)
                                            val jsonText = if (entityEncoded) {
                                                Parser.unescapeEntities(rawObj, false)
                                            } else {
                                                rawObj
                                            }
                                            safeParseJsonObject(jsonText)?.let { processParsedObject(it) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (totalQuestions > 0) {
                val pct = if (totalBytes > 0) (bytesReadApprox.toFloat() / totalBytes.toFloat()).coerceIn(0.10f, 0.94f) else 0.65f
                onProgress?.invoke(pct, "Parsed $chapterCount chapters ($totalQuestions Qs)…")
            } else if (!isEof) {
                val pct = if (totalBytes > 0) (bytesReadApprox.toFloat() / totalBytes.toFloat()).coerceIn(0.05f, 0.85f) else 0.35f
                onProgress?.invoke(pct, "Scanning HTML stream…")
            }
            if (isEof) break
        }

        flushFlatAccumulator(chapterDone = chapterCount == 0)

        return StreamParseSummary(
            foundTestsList = foundTestsList,
            chapterCount = chapterCount,
            totalQuestions = totalQuestions,
            primaryInstitute = primaryInstitute.ifBlank { detectInstituteWithPath(filename, emptyList(), sampleText, instituteOverride) },
            primarySubjectId = primarySubjectId.ifBlank { normalizeSubjectId(listOf(filename), filename) },
            primaryVault = primaryVault.ifBlank { detectVaultType(filename, emptyList(), sampleText.take(300), vaultOverride) },
            firstChapterQuestions = firstChapterQuestions
        )
    }

    private fun JsonObject.str(vararg keys: String): String {
        for (k in keys) {
            val v = (this[k] as? JsonPrimitive)?.contentOrNull
            if (!v.isNullOrBlank()) return v
        }
        return ""
    }

    private fun JsonObject.bool(vararg keys: String): Boolean {
        for (k in keys) {
            val prim = this[k] as? JsonPrimitive ?: continue
            prim.booleanOrNull?.let { return it }
            val s = prim.contentOrNull?.lowercase()?.trim()
            if (s == "true" || s == "1" || s == "yes") return true
        }
        return false
    }
}

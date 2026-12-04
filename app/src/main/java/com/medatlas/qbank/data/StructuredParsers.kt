package com.medatlas.qbank.data

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.io.File

internal data class ParsedSingleMcq(
    val stem: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
    val pearl: String = "",
    val images: List<String> = emptyList()
)

/**
 * Structured parsers for JSON (all QBank & Flashcard schemas + MedAtlas backups),
 * RFC-4180 CSV/TSV (MCQs & Flashcards), and state-machine plaintext heuristic QBanks.
 */
internal object StructuredParsers {

    private val imgMarkerRegex = Regex("\\[\\[IMG:([^\\]]+)\\]\\]")
    private val correctMarkerRegex = Regex("\\[\\[CORRECT_MARK\\]\\]")
    private val checkmarkRegex = Regex("[✓✔☑✅]|\\(\\s*correct\\s*\\)|\\[\\s*correct\\s*\\]", RegexOption.IGNORE_CASE)

    private val explicitQuestionStartRegex = Regex(
        "^\\s*(?:Q(?:uestion)?\\.?\\s*#?\\d+\\s*[.):\\-]|Q\\s*[.\\-:]\\s+|#\\d+[.:)]\\s+)",
        RegexOption.IGNORE_CASE
    )
    private val numberedQuestionStartRegex = Regex("^\\s*\\d{1,4}[.)]\\s+\\S+")
    private val optionLineRegex = Regex("^\\s*(?:\\(?([A-Ea-e])\\)?|\\[([A-Ea-e])\\])\\s*[.):\\-]\\s+(.+)$")
    private val inlineOptionsSplitRegex = Regex("(?=(?:^|\\s{2,}|\\s)(?:\\(?[A-Ea-e]\\)|\\[[A-Ea-e]\\]|[A-Ea-e]\\.)\\s+)")
    private val answerLineRegex = Regex(
        "^\\s*(?:Correct\\s*(?:Answer|Option|Choice)|Right\\s*(?:Answer|Option)|Answer\\s*Key|Answer|Ans\\.?|Key)\\s*(?:is\\s*)?[.\\-=:]?\\s*(.*)$",
        RegexOption.IGNORE_CASE
    )
    private val explanationHeaderRegex = Regex(
        "^\\s*(?:Explanation|Rationale|Solution|Discussion|Exp\\.?|Answer\\s*Explanation|Ref(?:erence)?)\\s*[.\\-:]\\s*(.*)$",
        RegexOption.IGNORE_CASE
    )
    private val pearlHeaderRegex = Regex(
        "(?m)^\\s*(?:Clinical\\s*Pearl|High[\\s\\-]*Yield(?:\\s*Pearl|\\s*Point)?|Key\\s*Point|Take[\\s\\-]*Home(?:\\s*Message)?|Takeaway|Golden\\s*Point|Remember|Pearl)\\s*[.\\-:]\\s*(.+)$",
        RegexOption.IGNORE_CASE
    )
    private val leadingQuestionNumRegex = Regex(
        "^\\s*(?:Q(?:uestion)?\\.?\\s*#?\\d+\\s*[.):\\-]|#\\d+[.:)]|\\d{1,4}[.)]|Q\\s*[.\\-:])\\s*",
        RegexOption.IGNORE_CASE
    )

    // -------------------------------------------------------------------------
    // 1. MULTI-SCHEMA JSON PARSER
    // -------------------------------------------------------------------------
    fun parseJsonContent(
        rawJson: String,
        moduleId: String,
        title: String,
        inst: String,
        subId: String,
        vault: String,
        imagesDir: File? = null,
        relativeImageMap: Map<String, String> = emptyMap()
    ): ImportResult {
        val root = ImportersAndCrypto.json.parseToJsonElement(rawJson)

        // Special case: plain MedAtlas backup JSON (EncryptedVaultBackup)
        if (root is JsonObject && root.containsKey("modules") && (root.containsKey("questions") || root.containsKey("flashcards"))) {
            val backup = runCatching { ImportersAndCrypto.json.decodeFromString<EncryptedVaultBackup>(rawJson) }.getOrNull()
            if (backup != null && (backup.questions.isNotEmpty() || backup.flashcards.isNotEmpty())) {
                val qs = backup.questions.mapIndexed { idx, q ->
                    q.copy(id = "${moduleId}_q_${idx + 1}", moduleId = moduleId)
                }
                val fcs = backup.flashcards.mapIndexed { idx, fc ->
                    fc.copy(id = "${moduleId}_fc_${idx + 1}", moduleId = moduleId)
                }
                val count = if (qs.isNotEmpty()) qs.size else fcs.size
                val type = if (qs.isNotEmpty()) "qbank" else "flashcards"
                return ImportResult(
                    module = StudyModuleEntity(moduleId, title, inst, subId, vault, count, type),
                    questions = qs,
                    flashcards = fcs
                )
            }
        }

        // Recursively collect (chapterTitle, JsonObject) pairs from flat arrays or nested chapters/modules/sections
        val rawItems = mutableListOf<Pair<String, JsonObject>>()
        collectJsonRecords(root, title, rawItems, depth = 0)

        // Heuristic: determine whether numeric `correct`/`answer` values in this JSON batch are 0-based or 1-based
        val numericAnswers = rawItems.mapNotNull { (_, obj) ->
            val raw = obj["correct"] ?: obj["answer"] ?: obj["ans"] ?: obj["correct_option"] ?: obj["correctOption"]
            (raw as? JsonPrimitive)?.intOrNull
        }
        val batchHasZero = numericAnswers.any { it == 0 }

        val questions = mutableListOf<QuestionEntity>()
        val cards = mutableListOf<FlashcardEntity>()

        for ((inheritedChapter, obj) in rawItems) {
            val (options, optCorrectIdx) = extractJsonOptions(obj)
            val stemRaw = obj.str("stem", "question", "question_text", "questionText", "q", "q_text", "text", "prompt", "body", "title")

            if (options.size >= 2 && stemRaw.isNotBlank()) {
                val expRaw = obj.str(
                    "explanation", "exp", "rationale", "solution", "ans_desc", "answer_description",
                    "answerExplanation", "detail", "details", "discussion", "reference", "notes"
                )
                val pearlRaw = obj.str("pearl", "clinicalPearl", "clinical_pearl", "high_yield", "highYield", "key_point", "keyPoint", "takeaway")
                val chTitle = obj.str("chapter", "chapterTitle", "chapter_title", "topic", "topicName", "section", "unit", "module")
                    .ifBlank { inheritedChapter }
                    .ifBlank { title }

                val itemSubOverride = obj.str("subjectId", "subject_id", "subject", "subjectName")
                val qSubId = ImportersAndCrypto.detectSubjectId(chTitle, stemRaw, itemSubOverride.ifBlank { subId })
                val qInst = obj.str("institute", "source", "platform").ifBlank { inst }
                val qVault = obj.str("vault", "category").takeIf { it in setOf("qbank", "pyq", "exam") } ?: vault

                var correctIdx = if (optCorrectIdx in options.indices) optCorrectIdx else parseJsonCorrectIndex(obj, options, batchHasZero)
                if (correctIdx !in options.indices && expRaw.isNotBlank()) {
                    correctIdx = HtmlQbankParser.resolveAnswerFromText(ImportersAndCrypto.cleanAntiBotText(expRaw).take(260), options)
                }
                if (correctIdx !in options.indices) correctIdx = 0

                val stemClean = ImportersAndCrypto.cleanAntiBotText(stemRaw)
                var expClean = ImportersAndCrypto.cleanAntiBotText(expRaw)
                var pearlClean = ImportersAndCrypto.cleanAntiBotText(pearlRaw)
                if (pearlClean.isBlank() && expClean.isNotBlank()) {
                    val (e, p) = splitInlinePearl(expClean)
                    expClean = e
                    pearlClean = p
                }

                val rawImgUrls = collectJsonImageUrls(obj, stemRaw, expRaw)
                val persistedImgs = ImportersAndCrypto.persistImagesOffline(rawImgUrls, imagesDir, relativeImageMap)

                if (stemClean.isNotBlank()) {
                    val buzz = ImportersAndCrypto.extractBuzzwords("$stemClean $expClean $pearlClean")
                    questions += QuestionEntity(
                        id = "${moduleId}_q_${questions.size + 1}",
                        moduleId = moduleId,
                        chapterId = "${moduleId}_ch_${chTitle.lowercase().hashCode()}",
                        chapterTitle = chTitle,
                        subjectId = qSubId,
                        institute = qInst,
                        vault = qVault,
                        questionNumber = questions.size + 1,
                        stem = stemClean,
                        optionsJson = ImportersAndCrypto.json.encodeToString(options),
                        correctIndex = correctIdx,
                        explanation = expClean.ifBlank { "Correct option: ${'A' + correctIdx}. ${options[correctIdx]}" },
                        clinicalPearl = pearlClean,
                        imageUrlsJson = ImportersAndCrypto.json.encodeToString(persistedImgs),
                        buzzwordsCsv = buzz.joinToString(",")
                    )
                }
            } else {
                val front = obj.str("front", "question_front", "cloze", "term", "prompt", "question", "q")
                val back = obj.str("back", "answer", "definition", "extra", "explanation", "a")
                if (front.isNotBlank()) {
                    val deck = obj.str("deck", "deckName", "deck_name", "chapter", "topic").ifBlank { inheritedChapter }.ifBlank { title }
                    val fSub = ImportersAndCrypto.detectSubjectId(deck, front, obj.str("subjectId", "subject").ifBlank { subId })
                    cards += FlashcardEntity(
                        id = "${moduleId}_fc_${cards.size + 1}",
                        moduleId = moduleId,
                        deckName = deck,
                        subjectId = fSub,
                        institute = inst,
                        front = ImportersAndCrypto.cleanAntiBotText(front),
                        back = ImportersAndCrypto.cleanAntiBotText(back).ifBlank { ImportersAndCrypto.cleanAntiBotText(front) }
                    )
                }
            }
        }

        return when {
            questions.isNotEmpty() -> ImportResult(
                module = StudyModuleEntity(moduleId, title, inst, subId, vault, questions.size, "qbank"),
                questions = questions,
                flashcards = cards
            )
            else -> ImportResult(
                module = StudyModuleEntity(moduleId, title, inst, subId, vault, cards.size, "flashcards"),
                flashcards = cards
            )
        }
    }

    private fun collectJsonRecords(
        el: JsonElement,
        currentChapter: String,
        out: MutableList<Pair<String, JsonObject>>,
        depth: Int
    ) {
        if (depth > 8) return
        when (el) {
            is JsonArray -> {
                for (item in el) {
                    if (item is JsonObject) {
                        val nestedTitle = item.str("chapterTitle", "chapter_title", "chapter", "moduleTitle", "sectionTitle", "topic", "name", "title")
                            .ifBlank { currentChapter }
                        val nestedContainers = listOf("questions", "mcqs", "cards", "flashcards", "items", "chapters", "sections", "modules", "units", "topics", "tests", "data", "results")
                        val hasNestedArray = nestedContainers.any { k -> item[k] is JsonArray || item[k] is JsonObject }
                        val looksLikeLeafItem = item.containsKey("options") || item.containsKey("choices") ||
                            item.containsKey("stem") || item.containsKey("front") ||
                            item.containsKey("a") || item.containsKey("optionA") || item.containsKey("option_a") || item.containsKey("opt1")

                        if (looksLikeLeafItem) {
                            out += (currentChapter to item)
                        } else if (hasNestedArray) {
                            for (k in nestedContainers) {
                                item[k]?.let { child -> collectJsonRecords(child, nestedTitle, out, depth + 1) }
                            }
                        } else {
                            out += (currentChapter to item)
                        }
                    } else if (item is JsonArray) {
                        collectJsonRecords(item, currentChapter, out, depth + 1)
                    }
                }
            }
            is JsonObject -> {
                val nextChapter = el.str("chapterTitle", "chapter_title", "chapter", "title", "name", "module", "deckName")
                    .ifBlank { currentChapter }
                val containerKeys = listOf(
                    "questions", "mcqs", "cards", "flashcards", "items",
                    "chapters", "sections", "modules", "units", "topics", "tests", "subjects",
                    "data", "results", "records", "qbank", "quiz"
                )
                var walkedNested = false
                for (k in containerKeys) {
                    val child = el[k]
                    if (child is JsonArray || child is JsonObject) {
                        collectJsonRecords(child, nextChapter, out, depth + 1)
                        walkedNested = true
                    }
                }
                if (!walkedNested) {
                    // Check if object is a map of chapterName -> Array of questions
                    val arrayEntries = el.entries.filter { it.value is JsonArray }
                    if (arrayEntries.isNotEmpty()) {
                        for ((k, v) in arrayEntries) {
                            collectJsonRecords(v, k.ifBlank { nextChapter }, out, depth + 1)
                        }
                    } else if (el.containsKey("stem") || el.containsKey("question") || el.containsKey("front")) {
                        out += (currentChapter to el)
                    }
                }
            }
            else -> Unit
        }
    }

    private fun extractJsonOptions(obj: JsonObject): Pair<List<String>, Int> {
        val optsEl = obj["options"] ?: obj["choices"] ?: obj["answers"] ?: obj["opts"]
        if (optsEl != null) {
            when (optsEl) {
                is JsonArray -> {
                    val opts = mutableListOf<String>()
                    var correctIdx = -1
                    optsEl.forEach { item ->
                        when (item) {
                            is JsonObject -> {
                                val text = ImportersAndCrypto.cleanAntiBotText(
                                    item.str("text", "label", "option", "optionText", "option_text", "value", "body", "choice", "title")
                                )
                                val isRight = item.bool("isCorrect", "is_correct", "correct", "isRight", "is_right", "right", "answer")
                                if (text.isNotBlank()) {
                                    if (isRight && correctIdx < 0) correctIdx = opts.size
                                    opts += text
                                }
                            }
                            is JsonPrimitive -> {
                                val text = ImportersAndCrypto.cleanAntiBotText(item.contentOrNull)
                                if (text.isNotBlank()) opts += text
                            }
                            else -> Unit
                        }
                    }
                    if (opts.size >= 2) return opts to correctIdx
                }
                is JsonObject -> {
                    val ordered = optsEl.entries.sortedBy { it.key.lowercase() }
                    val opts = mutableListOf<String>()
                    var correctIdx = -1
                    for ((_, value) in ordered) {
                        when (value) {
                            is JsonObject -> {
                                val t = ImportersAndCrypto.cleanAntiBotText(value.str("text", "option", "value", "label"))
                                val isRight = value.bool("isCorrect", "is_correct", "correct", "isRight")
                                if (t.isNotBlank()) {
                                    if (isRight && correctIdx < 0) correctIdx = opts.size
                                    opts += t
                                }
                            }
                            is JsonPrimitive -> {
                                val t = ImportersAndCrypto.cleanAntiBotText(value.contentOrNull)
                                if (t.isNotBlank()) opts += t
                            }
                            else -> Unit
                        }
                    }
                    if (opts.size >= 2) return opts to correctIdx
                }
                else -> Unit
            }
        }

        // Flat option key schemas (Marrow / PrepLadder / DAMS / CSV-to-JSON dumps)
        val flatKeySets = listOf(
            listOf("a", "b", "c", "d", "e"),
            listOf("A", "B", "C", "D", "E"),
            listOf("optionA", "optionB", "optionC", "optionD", "optionE"),
            listOf("option_a", "option_b", "option_c", "option_d", "option_e"),
            listOf("opt_a", "opt_b", "opt_c", "opt_d", "opt_e"),
            listOf("optA", "optB", "optC", "optD", "optE"),
            listOf("option1", "option2", "option3", "option4", "option5"),
            listOf("option_1", "option_2", "option_3", "option_4", "option_5"),
            listOf("opt1", "opt2", "opt3", "opt4", "opt5"),
            listOf("choice_a", "choice_b", "choice_c", "choice_d", "choice_e"),
            listOf("choice1", "choice2", "choice3", "choice4", "choice5"),
            listOf("opa", "opb", "opc", "opd", "ope")
        )
        for (keys in flatKeySets) {
            val found = keys.mapNotNull { k ->
                ImportersAndCrypto.cleanAntiBotText((obj[k] as? JsonPrimitive)?.contentOrNull).takeIf { it.isNotBlank() }
            }
            if (found.size >= 2) return found to -1
        }
        return emptyList<String>() to -1
    }

    private fun parseJsonCorrectIndex(obj: JsonObject, options: List<String>, batchHasZero: Boolean): Int {
        val zeroBasedKeys = listOf("correctIndex", "correct_index", "correctOptionIndex", "answerIndex", "answer_index")
        for (k in zeroBasedKeys) {
            val prim = obj[k] as? JsonPrimitive ?: continue
            val content = prim.contentOrNull?.trim() ?: continue
            if (content.isNotBlank()) {
                val idx = HtmlQbankParser.resolveAnswerStringToIndex(content, options, preferZeroBased = true)
                if (idx in options.indices) return idx
            }
        }

        val generalKeys = listOf(
            "correct", "correctOption", "correct_option", "correctAnswer", "correct_answer",
            "answer", "ans", "right_option", "rightOption", "answer_key", "key"
        )
        for (k in generalKeys) {
            val prim = obj[k] as? JsonPrimitive ?: continue
            val content = prim.contentOrNull?.trim() ?: continue
            if (content.isNotBlank()) {
                val idx = HtmlQbankParser.resolveAnswerStringToIndex(content, options, preferZeroBased = batchHasZero)
                if (idx in options.indices) return idx
            }
        }
        return -1
    }

    private fun collectJsonImageUrls(obj: JsonObject, stemRaw: String, expRaw: String): List<String> {
        val urls = LinkedHashSet<String>()
        urls += ImportersAndCrypto.extractImageUrls(stemRaw, expRaw)

        val singleKeys = listOf("image", "img", "imageUrl", "image_url", "questionImage", "question_image", "stemImage", "explanationImage", "explanation_image")
        for (k in singleKeys) {
            val v = (obj[k] as? JsonPrimitive)?.contentOrNull?.trim()
            if (!v.isNullOrBlank()) {
                if (v.contains("<img", true)) {
                    urls += ImportersAndCrypto.extractImageUrls(v)
                } else {
                    urls += v
                }
            }
        }

        val arrayKeys = listOf("images", "imageUrls", "image_urls", "stemImages", "explanationImages", "media")
        for (k in arrayKeys) {
            val arr = obj[k] as? JsonArray ?: continue
            for (el in arr) {
                val v = when (el) {
                    is JsonPrimitive -> el.contentOrNull?.trim()
                    is JsonObject -> el.str("url", "src", "image", "path")
                    else -> null
                }
                if (!v.isNullOrBlank()) urls += v
            }
        }
        return urls.toList()
    }

    // -------------------------------------------------------------------------
    // 2. CSV & TSV PARSER (MCQs or Flashcards)
    // -------------------------------------------------------------------------
    fun parseDelimitedContent(
        rawText: String,
        delimiter: Char,
        moduleId: String,
        title: String,
        inst: String,
        subId: String,
        vault: String
    ): ImportResult? {
        val rows = parseRfcDelimited(rawText, delimiter).filter { row -> row.any { it.isNotBlank() } }
        if (rows.size < 2) return null

        val first = rows.first().map { it.trim().lowercase() }
        val isHeader = first.any {
            it in setOf("question", "stem", "front", "term", "option a", "option_a", "a", "answer", "ans", "back", "definition") ||
                it.contains("question") || it.contains("option")
        }
        val dataRows = if (isHeader) rows.drop(1) else rows
        if (dataRows.isEmpty()) return null

        val avgCols = dataRows.take(20).map { it.size }.average()
        val looksLikeMcq = avgCols >= 5.0 && (
            !isHeader || first.any { it.contains("option") || it.contains("choice") || it == "a" || it == "b" || it.contains("answer") }
            )

        if (looksLikeMcq) {
            val qCol = if (isHeader) first.indexOfFirst { it.contains("question") || it.contains("stem") }.takeIf { it >= 0 } ?: 0 else 0
            val ansCol = if (isHeader) first.indexOfFirst { it.contains("answer") || it == "ans" || it == "key" || it.contains("correct") } else 5
            val expCol = if (isHeader) first.indexOfFirst { it.contains("exp") || it.contains("rationale") || it.contains("solution") } else 6
            val chCol = if (isHeader) first.indexOfFirst { it.contains("chapter") || it.contains("topic") } else -1
            val optCols = if (isHeader) {
                first.indices.filter { idx ->
                    idx != qCol && idx != ansCol && idx != expCol && idx != chCol &&
                        (first[idx].contains("opt") || first[idx].contains("choice") || first[idx] in setOf("a", "b", "c", "d", "e", "1", "2", "3", "4"))
                }.ifEmpty { listOf(1, 2, 3, 4) }
            } else {
                listOf(1, 2, 3, 4)
            }

            val questions = mutableListOf<QuestionEntity>()
            for (row in dataRows) {
                val stem = ImportersAndCrypto.cleanAntiBotText(row.getOrNull(qCol))
                val opts = optCols.mapNotNull { c -> ImportersAndCrypto.cleanAntiBotText(row.getOrNull(c)).takeIf { it.isNotBlank() } }
                if (stem.length < 4 || opts.size < 2) continue
                val ansStr = if (ansCol >= 0) ImportersAndCrypto.cleanAntiBotText(row.getOrNull(ansCol)) else ""
                val expStr = if (expCol >= 0) ImportersAndCrypto.cleanAntiBotText(row.getOrNull(expCol)) else ""
                val chTitle = if (chCol >= 0) ImportersAndCrypto.cleanAntiBotText(row.getOrNull(chCol)).ifBlank { title } else title
                val correctIdx = HtmlQbankParser.resolveAnswerStringToIndex(ansStr, opts).coerceIn(0, opts.lastIndex)
                val buzz = ImportersAndCrypto.extractBuzzwords("$stem $expStr")
                questions += QuestionEntity(
                    id = "${moduleId}_q_${questions.size + 1}",
                    moduleId = moduleId,
                    chapterId = "${moduleId}_ch_${chTitle.lowercase().hashCode()}",
                    chapterTitle = chTitle,
                    subjectId = ImportersAndCrypto.detectSubjectId(chTitle, stem, subId),
                    institute = inst,
                    vault = vault,
                    questionNumber = questions.size + 1,
                    stem = stem,
                    optionsJson = ImportersAndCrypto.json.encodeToString(opts),
                    correctIndex = correctIdx,
                    explanation = expStr.ifBlank { "Correct option: ${'A' + correctIdx}. ${opts[correctIdx]}" },
                    buzzwordsCsv = buzz.joinToString(",")
                )
            }
            if (questions.isNotEmpty()) {
                return ImportResult(
                    module = StudyModuleEntity(moduleId, title, inst, subId, vault, questions.size, "qbank"),
                    questions = questions
                )
            }
        }

        // Flashcards (2..4 columns: Front, Back, [Deck/Tags])
        val cards = dataRows.mapIndexedNotNull { idx, parts ->
            if (parts.size < 2) null
            else {
                val front = ImportersAndCrypto.cleanAntiBotText(parts[0])
                val back = ImportersAndCrypto.cleanAntiBotText(parts[1])
                val deck = parts.getOrNull(2)?.let { ImportersAndCrypto.cleanAntiBotText(it) }?.takeIf { it.length in 2..60 } ?: title
                if (front.isBlank()) null
                else FlashcardEntity(
                    id = "${moduleId}_fc_$idx",
                    moduleId = moduleId,
                    deckName = deck,
                    subjectId = ImportersAndCrypto.detectSubjectId(deck, front, subId),
                    institute = inst,
                    front = front,
                    back = back.ifBlank { front }
                )
            }
        }
        return if (cards.isNotEmpty()) {
            ImportResult(
                module = StudyModuleEntity(moduleId, title, inst, subId, vault, cards.size, "flashcards"),
                flashcards = cards
            )
        } else null
    }

    private fun parseRfcDelimited(input: String, delimiter: Char): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var currentRow = mutableListOf<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < input.length) {
            val ch = input[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < input.length && input[i + 1] == '"') {
                        cell.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    cell.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> if (cell.isEmpty()) inQuotes = true else cell.append(ch)
                    delimiter -> {
                        currentRow += cell.toString()
                        cell.setLength(0)
                    }
                    '\r' -> Unit
                    '\n' -> {
                        currentRow += cell.toString()
                        cell.setLength(0)
                        if (currentRow.any { it.isNotBlank() }) rows += currentRow
                        currentRow = mutableListOf()
                    }
                    else -> cell.append(ch)
                }
            }
            i++
        }
        if (cell.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow += cell.toString()
            if (currentRow.any { it.isNotBlank() }) rows += currentRow
        }
        return rows
    }

    // -------------------------------------------------------------------------
    // 3. STATE-MACHINE HEURISTIC PLAINTEXT MCQ PARSER
    //    (Never shatters numbered lists inside explanations!)
    // -------------------------------------------------------------------------
    private enum class ParsePhase { SEEKING, STEM, OPTIONS, EXPLANATION }

    fun parseHeuristicMcqs(
        text: String,
        moduleId: String,
        title: String,
        inst: String,
        subId: String,
        vault: String
    ): List<QuestionEntity> {
        val rawLines = text.lines()
        val blocks = mutableListOf<String>()
        val current = StringBuilder()
        var phase = ParsePhase.SEEKING

        fun flushCurrent() {
            val blk = current.toString().trim()
            if (blk.length >= 20) blocks += blk
            current.setLength(0)
        }

        for (i in rawLines.indices) {
            val line = rawLines[i]
            val trimmed = line.trim()

            if (trimmed == "---" || trimmed == "***" || trimmed == "___") {
                if (phase == ParsePhase.OPTIONS || phase == ParsePhase.EXPLANATION) {
                    flushCurrent()
                    phase = ParsePhase.SEEKING
                    continue
                }
            }

            val isExplicitQ = explicitQuestionStartRegex.containsMatchIn(trimmed)
            val isNumberedQ = !isExplicitQ && numberedQuestionStartRegex.containsMatchIn(trimmed) &&
                looksAheadToOptions(rawLines, i)

            if ((isExplicitQ || isNumberedQ) && current.isNotEmpty() && (phase == ParsePhase.OPTIONS || phase == ParsePhase.EXPLANATION || isExplicitQ)) {
                flushCurrent()
                phase = ParsePhase.STEM
            }

            if (trimmed.isNotEmpty()) {
                when {
                    phase == ParsePhase.SEEKING -> phase = ParsePhase.STEM
                    answerLineRegex.matches(trimmed) || explanationHeaderRegex.matches(trimmed) -> {
                        if (phase == ParsePhase.OPTIONS || phase == ParsePhase.STEM) {
                            phase = ParsePhase.EXPLANATION
                        }
                    }
                    optionLineRegex.matches(trimmed) || hasInlineOptions(trimmed) -> {
                        if (phase == ParsePhase.STEM || phase == ParsePhase.OPTIONS) {
                            phase = ParsePhase.OPTIONS
                        }
                    }
                }
            }

            if (current.isNotEmpty()) current.append('\n')
            current.append(line)
        }
        flushCurrent()

        val result = mutableListOf<QuestionEntity>()
        val chapterId = "${moduleId}_ch_main"

        for (blk in blocks) {
            val parsed = parseSingleBlockMcq(blk) ?: continue
            val buzz = ImportersAndCrypto.extractBuzzwords("${parsed.stem} ${parsed.explanation} ${parsed.pearl}")
            result += QuestionEntity(
                id = "${moduleId}_q_${result.size + 1}",
                moduleId = moduleId,
                chapterId = chapterId,
                chapterTitle = title,
                subjectId = ImportersAndCrypto.detectSubjectId(title, parsed.stem, subId),
                institute = inst,
                vault = vault,
                questionNumber = result.size + 1,
                stem = parsed.stem,
                optionsJson = ImportersAndCrypto.json.encodeToString(parsed.options),
                correctIndex = parsed.correctIndex,
                explanation = parsed.explanation.ifBlank { "Correct option: ${'A' + parsed.correctIndex}. ${parsed.options[parsed.correctIndex]}" },
                clinicalPearl = parsed.pearl,
                imageUrlsJson = ImportersAndCrypto.json.encodeToString(parsed.images),
                buzzwordsCsv = buzz.joinToString(",")
            )
        }
        return result
    }

    /**
     * Lookahead check: confirms a numbered line like `2. A 34-year-old...` actually leads into
     * A) / B) options within the next ~18 lines — preventing numbered lists inside explanations
     * (`1. Hyperkalemia`, `2. Metabolic acidosis`) from splitting a question!
     */
    private fun looksAheadToOptions(lines: List<String>, startIdx: Int): Boolean {
        var optHits = 0
        val limit = (startIdx + 18).coerceAtMost(lines.lastIndex)
        for (j in (startIdx + 1)..limit) {
            val t = lines[j].trim()
            if (t.isEmpty()) continue
            if (explicitQuestionStartRegex.containsMatchIn(t)) break
            if (numberedQuestionStartRegex.containsMatchIn(t)) break
            if (hasInlineOptions(t)) return true
            if (optionLineRegex.matches(t)) {
                optHits++
                if (optHits >= 2) return true
            }
        }
        return false
    }

    private fun hasInlineOptions(line: String): Boolean {
        val hasA = Regex("(?:^|\\s)(?:\\(?A\\)|\\[A\\]|A\\.)\\s+\\S", RegexOption.IGNORE_CASE).containsMatchIn(line)
        val hasB = Regex("\\s(?:\\(?B\\)|\\[B\\]|B\\.)\\s+\\S", RegexOption.IGNORE_CASE).containsMatchIn(line)
        return hasA && hasB
    }

    internal fun parseSingleBlockMcq(block: String): ParsedSingleMcq? {
        // Extract inline [[IMG:...]] markers first
        val images = LinkedHashSet<String>()
        for (m in imgMarkerRegex.findAll(block)) {
            val url = m.groupValues[1].trim()
            if (url.isNotBlank()) images += url
        }
        val cleanBlock = imgMarkerRegex.replace(block, "").trim()
        val lines = cleanBlock.lines()

        val stemLines = mutableListOf<String>()
        val options = mutableListOf<String>()
        val expLines = mutableListOf<String>()
        var explicitAnswerLine = ""
        var markedCorrectIdx = -1

        var state = 0 // 0=stem, 1=options, 2=explanation

        for (rawLine in lines) {
            val trimmed = rawLine.trim()
            if (trimmed.isEmpty()) {
                if (state == 0 && stemLines.isNotEmpty()) stemLines += ""
                else if (state == 2 && expLines.isNotEmpty()) expLines += ""
                continue
            }

            // Detect inline multi-option line: "A) Foo  B) Bar  C) Baz  D) Qux"
            if (state <= 1 && hasInlineOptions(trimmed)) {
                val parts = inlineOptionsSplitRegex.split(trimmed).map { it.trim() }.filter { it.isNotEmpty() }
                var addedInline = 0
                for (part in parts) {
                    val m = optionLineRegex.matchEntire(part)
                    if (m != null) {
                        val (optTxt, isCorr) = stripCorrectMarkers(m.groupValues[3])
                        if (isCorr && markedCorrectIdx < 0) markedCorrectIdx = options.size
                        if (optTxt.isNotBlank()) {
                            options += optTxt
                            addedInline++
                        }
                    } else if (addedInline == 0 && state == 0) {
                        stemLines += part
                    }
                }
                if (addedInline >= 2) {
                    state = 1
                    continue
                }
            }

            // Check explicit Answer line
            val ansMatch = answerLineRegex.matchEntire(trimmed)
            if (ansMatch != null && options.size >= 2) {
                val rest = ansMatch.groupValues[1].trim()
                if (explicitAnswerLine.isBlank()) explicitAnswerLine = trimmed
                // Sometimes explanation starts right after "Answer: B - Amiodarone causes..."
                if (rest.length > 24 && (rest.contains(" - ") || rest.contains(". "))) {
                    val trailing = rest.substringAfter(" - ", rest.substringAfter(". ", ""))
                    if (trailing.length > 15) expLines += trailing.trim()
                }
                state = 2
                continue
            }

            // Check explicit Explanation header
            val expMatch = explanationHeaderRegex.matchEntire(trimmed)
            if (expMatch != null && options.size >= 2) {
                val rest = expMatch.groupValues[1].trim()
                if (rest.isNotBlank()) expLines += rest
                state = 2
                continue
            }

            // Check standard Option line (A) ... / (B) ... / C. ...)
            val optMatch = optionLineRegex.matchEntire(trimmed)
            if (optMatch != null && state <= 1) {
                val letter = (optMatch.groupValues[1].ifBlank { optMatch.groupValues[2] }).uppercase().first()
                // Start options when we see 'A' or already collecting options sequentially
                if (state == 1 || letter == 'A' || (letter == 'B' && options.size == 1)) {
                    val (optTxt, isCorr) = stripCorrectMarkers(optMatch.groupValues[3])
                    if (isCorr && markedCorrectIdx < 0) markedCorrectIdx = options.size
                    if (optTxt.isNotBlank() && options.size < 6) {
                        options += optTxt
                        state = 1
                        continue
                    }
                }
            }

            when (state) {
                0 -> stemLines += trimmed
                1 -> {
                    // Continuation line of previous option OR implicit explanation after 4+ options
                    if (options.size >= 4 && trimmed.length > 75) {
                        state = 2
                        expLines += trimmed
                    } else if (options.isNotEmpty()) {
                        val (contTxt, isCorr) = stripCorrectMarkers(trimmed)
                        if (isCorr && markedCorrectIdx < 0) markedCorrectIdx = options.lastIndex
                        if (contTxt.isNotBlank()) {
                            options[options.lastIndex] = "${options.last()} $contTxt".trim()
                        }
                    }
                }
                else -> expLines += trimmed
            }
        }

        val stem = stemLines.joinToString("\n")
            .replace(correctMarkerRegex, "")
            .replace(leadingQuestionNumRegex, "")
            .trim()
        if (stem.length < 5 || options.size < 2) return null

        var correctIdx = markedCorrectIdx
        if (correctIdx !in options.indices && explicitAnswerLine.isNotBlank()) {
            correctIdx = HtmlQbankParser.resolveAnswerFromText(explicitAnswerLine, options)
        }
        val rawExp = expLines.joinToString("\n").replace(correctMarkerRegex, "").trim()
        if (correctIdx !in options.indices && rawExp.isNotBlank()) {
            correctIdx = HtmlQbankParser.resolveAnswerFromText(rawExp.take(260), options)
        }
        if (correctIdx !in options.indices) correctIdx = 0

        val (expFinal, pearl) = splitInlinePearl(rawExp)

        return ParsedSingleMcq(
            stem = stem,
            options = options,
            correctIndex = correctIdx.coerceIn(0, options.lastIndex),
            explanation = expFinal,
            pearl = pearl,
            images = images.toList()
        )
    }

    private fun stripCorrectMarkers(raw: String): Pair<String, Boolean> {
        var isCorrect = false
        var s = raw
        if (correctMarkerRegex.containsMatchIn(s)) {
            isCorrect = true
            s = correctMarkerRegex.replace(s, "")
        }
        if (checkmarkRegex.containsMatchIn(s)) {
            isCorrect = true
            s = checkmarkRegex.replace(s, "")
        }
        return s.trim() to isCorrect
    }

    internal fun splitInlinePearl(explanation: String): Pair<String, String> {
        if (explanation.isBlank()) return "" to ""
        val m = pearlHeaderRegex.find(explanation) ?: return explanation to ""
        val pearlText = m.groupValues[1].trim()
        val remaining = explanation.removeRange(m.range).replace(Regex("\\n{3,}"), "\n\n").trim()
        return remaining to pearlText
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

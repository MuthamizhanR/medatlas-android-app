package com.medatlas.qbank.data

import kotlinx.serialization.encodeToString
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import java.io.File
import java.util.Base64

/**
 * Full-featured HTML5 DOM QBank parser preserving original MedAtlas DOMParser behavior:
 *  - Tier 1: Embedded JS / JSON payloads inside <script> tags (balanced bracket scanner + atob)
 *  - Tier 2: Semantic QBank card/block DOM extraction (Marrow, PrepLadder, DAMS, Cerebellum,
 *            DBMCI, BTR, Telegram exports, <details> explanations, chapter headings, CSS/attribute/
 *            inline-style/checkmark correct-answer detection, per-question images & pearls)
 *  - Tier 3: Flat-sibling HTML to structured-text conversion preserving [[CORRECT_MARK]] & [[IMG:...]]
 */
internal object HtmlQbankParser {

    private val hiddenInlineStyleRegex = Regex(
        "(?:display\\s*:\\s*none|font-size\\s*:\\s*0(?:px|em|rem|%)?(?:\\s|;|$)|opacity\\s*:\\s*0(?:\\.0+)?(?:\\s|;|$)|visibility\\s*:\\s*hidden)",
        RegexOption.IGNORE_CASE
    )

    private val greenInlineStyleRegex = Regex(
        "(?:#(?:16a34a|22c55e|059669|10b981|28a745|1e8449|15803d|008000|4caf50|2ecc71|198754|0f5132|d4edda|e8f5e9|dcfce7|c8e6c9|d1fae5|a7f3d0|bbf7d0)\\b|\\b(?:green|darkgreen|forestgreen|mediumseagreen|limegreen|lightgreen)\\b|rgb\\s*\\(\\s*(?:0\\s*,\\s*12[0-9]|2[0-9]\\s*,\\s*1[5-9][0-9]|3[0-9]\\s*,\\s*1[6-9][0-9]|4[0-9]\\s*,\\s*1[6-9][0-9]|7[0-9]\\s*,\\s*17[0-9]|2[0-2][0-9]\\s*,\\s*2[3-5][0-9]))",
        RegexOption.IGNORE_CASE
    )

    private val correctClassRegex = Regex(
        "(?:^|[\\s_-])(correct|right|iscorrect|correctoption|correctanswer|anscorrect|answercorrect|optioncorrect|optcorrect|trueoption|success|green|bg-green|text-green|valid)(?:$|[\\s_-])",
        RegexOption.IGNORE_CASE
    )

    private val wrongClassRegex = Regex(
        "(?:^|[\\s_-])(incorrect|wrong|false|error|danger|invalid|not-correct|uncorrect)(?:$|[\\s_-])",
        RegexOption.IGNORE_CASE
    )

    private val checkmarkRegex = Regex("[✓✔☑✅]|\\(\\s*correct\\s*\\)|\\[\\s*correct\\s*\\]", RegexOption.IGNORE_CASE)
    private val leadingOptionPrefixRegex = Regex("^(?:\\(?([A-Ea-e])\\)?|\\[([A-Ea-e])\\]|([1-5]))\\s*[.):\\-]\\s*")
    private val leadingQuestionNumRegex = Regex("^(?:Q(?:uestion)?\\.?\\s*#?\\d+\\s*[.):\\-]|\\d+[.)])\\s*", RegexOption.IGNORE_CASE)

    private val explicitAnswerLetterRegex = Regex(
        "(?:Correct\\s*(?:Answer|Option|Choice)|Right\\s*(?:Answer|Option)|Answer\\s*Key|Answer|Ans\\.?|Key)\\s*(?:is\\s*)?[:\\-.=]?\\s*(?:Option\\s*)?(?:\\(?([A-Ea-e])\\)?|\\[([A-Ea-e])\\]|([1-5]))(?:\\b|[.)\\s]|$)",
        RegexOption.IGNORE_CASE
    )

    private val explicitAnswerTextRegex = Regex(
        "(?:Correct\\s*(?:Answer|Option)|Right\\s*Answer|Answer|Ans\\.?)\\s*(?:is\\s*)?[:\\-.]\\s*(.+)",
        RegexOption.IGNORE_CASE
    )

    private val optionPrefixLineRegex = Regex("^\\s*(?:\\(?([A-Ea-e])\\)?|\\[([A-Ea-e])\\])\\s*[.):\\-]\\s+(.+)$")

    private val scriptAssignRegex = Regex(
        "(?:(?:const|let|var)\\s+[a-zA-Z0-9_\\$]+|window\\.[a-zA-Z0-9_\\$]+|globalThis\\.[a-zA-Z0-9_\\$]+|__INITIAL_STATE__|__NEXT_DATA__|qbankData|quizData|testData|moduleData|questionsData|questions|mcqs|qbank|data|DATA)\\s*=\\s*",
        RegexOption.IGNORE_CASE
    )

    private val atobRegex = Regex("atob\\s*\\(\\s*[\"']([A-Za-z0-9+/=\\s]{40,})[\"']\\s*\\)")

    private const val QUESTION_CARD_SELECTOR =
        ".question-card, .question-block, .question-container, .question-box, .question-item, " +
            ".question-wrapper, .question-wrap, .question-div, .q-card, .q-block, .q-box, " +
            ".q-item, .q-container, .q-wrap, .q-wrapper, .mcq-card, .mcq-block, .mcq-box, " +
            ".mcq-item, .mcq-container, .mcq, .quiz-question, .test-question, .qbank-question, " +
            "[data-question-id], [data-qid], [data-question], article.question, section.question, " +
            "div.question, li.question"

    private const val EXPLANATION_SELECTOR =
        ".explanation, .explanation-box, .explanation-text, .solution, .solution-box, " +
            ".rationale, .ans-desc, .answer-explanation, .answer-description, .exp, .explain, " +
            ".discussion, .q-explanation, .mcq-explanation, .ans-exp, [data-explanation], details"

    private const val PEARL_SELECTOR =
        ".pearl, .clinical-pearl, .high-yield, .key-point, .takeaway, .take-home, " +
            ".remember, .golden-point, .pearl-box, .marrow-pearl, .hy-box, .note-box"

    private const val ANSWER_KEY_SELECTOR =
        ".correct-answer, .correct-ans, .answer-key, .answer-box, .ans-key, " +
            ".correct-opt, .right-answer, .answer-text, .ans, [data-correct-answer], [data-answer-key]"

    private const val OPTION_SELECTOR =
        ".option, .choice, .opt, .answer-option, .mcq-option, .q-option, .option-item, " +
            ".option-row, .option-box, .choice-item, .answer-choice, [data-option], " +
            "[data-option-index], [data-choice], [data-opt]"

    private const val STEM_SELECTOR =
        ".question-text, .q-text, .stem, .question-stem, .q-stem, .question-body, .q-body, " +
            ".question-title, .q-title, .mcq-question, .prompt, .question-statement, .q-statement"

    private const val CHAPTER_HEADING_SELECTOR =
        "h1, h2, h3, .chapter-title, .chapter-header, .module-title, .section-title, .topic-title, .unit-title"

    fun looksLikeHtml(text: String): Boolean {
        val sample = text.take(4000).lowercase()
        return sample.contains("<html") ||
            sample.contains("<!doctype") ||
            sample.contains("<body") ||
            sample.contains("<div") ||
            sample.contains("<p>") ||
            sample.contains("<p ") ||
            sample.contains("<li") ||
            sample.contains("<script") ||
            sample.contains("<table")
    }

    fun parseHtmlDocument(
        rawHtml: String,
        moduleId: String,
        title: String,
        instituteOverride: String,
        subjectOverride: String,
        vaultOverride: String,
        imagesDir: File? = null,
        relativeImageMap: Map<String, String> = emptyMap()
    ): ImportResult? {
        // Strip zero-width characters BEFORE parsing so obfuscated tags/words/URLs are repaired
        val sanitizedHtml = ImportersAndCrypto.stripZeroWidth(rawHtml)
        val doc = Jsoup.parse(sanitizedHtml)

        val htmlTitle = ImportersAndCrypto.cleanAntiBotText(doc.title()).takeIf { it.length in 3..120 }
        val effectiveTitle = if (title.isBlank() || title.equals("Imported Study Module", true)) {
            htmlTitle ?: "Imported Study Module"
        } else {
            title
        }

        // Compute clean body text sample (WITHOUT <style>/<script>) for accurate auto-detection
        val bodySampleDoc = doc.clone()
        stripNonContentElements(bodySampleDoc)
        val cleanSample = ImportersAndCrypto.cleanAntiBotText(bodySampleDoc.body()?.text().orEmpty()).take(3000)

        val inst = ImportersAndCrypto.detectInstitute(effectiveTitle, "$htmlTitle $cleanSample", instituteOverride)
        val subId = ImportersAndCrypto.detectSubjectId(effectiveTitle, "$htmlTitle $cleanSample", subjectOverride)
        val vault = ImportersAndCrypto.detectVault(effectiveTitle, "$htmlTitle $cleanSample", vaultOverride)

        // TIER 1: Extract embedded JSON/JS question arrays from <script> tags before removing scripts
        val embeddedResult = tryExtractEmbeddedJson(
            doc = doc,
            moduleId = moduleId,
            title = effectiveTitle,
            inst = inst,
            subId = subId,
            vault = vault,
            imagesDir = imagesDir,
            relativeImageMap = relativeImageMap
        )
        if (embeddedResult != null && (embeddedResult.questions.isNotEmpty() || embeddedResult.flashcards.isNotEmpty())) {
            return embeddedResult
        }

        // Remove <script>, <style>, <noscript>, hidden anti-bot spans, and watermarks from DOM
        stripNonContentElements(doc)

        // TIER 2: Semantic QBank DOM container parser (Marrow / PrepLadder / DAMS / Cerebellum / Telegram)
        val domQuestions = parseSemanticQuestionCards(
            doc = doc,
            moduleId = moduleId,
            defaultChapterTitle = effectiveTitle,
            inst = inst,
            subId = subId,
            vault = vault,
            imagesDir = imagesDir,
            relativeImageMap = relativeImageMap
        )
        if (domQuestions.isNotEmpty()) {
            return ImportResult(
                module = StudyModuleEntity(moduleId, effectiveTitle, inst, subId, vault, domQuestions.size, "qbank"),
                questions = domQuestions
            )
        }

        // TIER 2B: Table-based QBank / Flashcard HTML (e.g., <table> with Q / Options / Answer or Front / Back)
        val tableResult = parseHtmlTables(
            doc = doc,
            moduleId = moduleId,
            title = effectiveTitle,
            inst = inst,
            subId = subId,
            vault = vault,
            imagesDir = imagesDir,
            relativeImageMap = relativeImageMap
        )
        if (tableResult != null && (tableResult.questions.isNotEmpty() || tableResult.flashcards.isNotEmpty())) {
            return tableResult
        }

        // TIER 3: Flat-sibling HTML -> structured text preserving [[CORRECT_MARK]] & [[IMG:...]]
        val structuredText = convertDomToStructuredText(doc, imagesDir, relativeImageMap)
        val flatQuestions = StructuredParsers.parseHeuristicMcqs(
            text = structuredText,
            moduleId = moduleId,
            title = effectiveTitle,
            inst = inst,
            subId = subId,
            vault = vault
        )
        if (flatQuestions.isNotEmpty()) {
            return ImportResult(
                module = StudyModuleEntity(moduleId, effectiveTitle, inst, subId, vault, flatQuestions.size, "qbank"),
                questions = flatQuestions
            )
        }

        return null
    }

    private fun stripNonContentElements(doc: Document) {
        doc.select("script, style, noscript, svg, template, iframe, nav, footer").remove()
        // Remove hidden anti-bot elements & promo watermarks
        val toRemove = mutableListOf<Element>()
        for (el in doc.allElements) {
            if (el.hasAttr("hidden") || el.attr("aria-hidden").equals("true", true)) {
                if (el.tagName().lowercase() in setOf("span", "div", "p", "a")) {
                    toRemove += el
                    continue
                }
            }
            val style = el.attr("style")
            if (style.isNotBlank() && hiddenInlineStyleRegex.containsMatchIn(style)) {
                toRemove += el
                continue
            }
            val cls = el.className().lowercase()
            if (cls.contains("watermark") || cls.contains("telegram-promo") || cls.contains("bot-promo") || cls.contains("ad-banner")) {
                toRemove += el
            }
        }
        toRemove.forEach { runCatching { it.remove() } }
    }

    // -------------------------------------------------------------------------
    // TIER 1: BALANCED-BRACKET EMBEDDED JS/JSON EXTRACTOR
    // -------------------------------------------------------------------------
    private fun tryExtractEmbeddedJson(
        doc: Document,
        moduleId: String,
        title: String,
        inst: String,
        subId: String,
        vault: String,
        imagesDir: File?,
        relativeImageMap: Map<String, String>
    ): ImportResult? {
        val candidates = mutableListOf<String>()

        for (script in doc.select("script")) {
            val type = script.attr("type").lowercase()
            val id = script.id().lowercase()
            val body = script.data().trim()
            if (body.length < 20) continue

            // Direct JSON script tag (<script type="application/json"> or __NEXT_DATA__)
            if (type.contains("json") || id.contains("data") || id.contains("qbank") || id.contains("question")) {
                if (body.startsWith("[") || body.startsWith("{")) {
                    candidates += body
                }
            }

            // Variable assignments: const questions = [...] / window.__INITIAL_STATE__ = {...}
            for (m in scriptAssignRegex.findAll(body)) {
                val startIdx = m.range.last + 1
                extractBalancedJsonLiteral(body, startIdx)?.let { lit ->
                    if (lit.length >= 25) candidates += lit
                }
            }

            // Base64-encoded JSON via atob("...")
            for (m in atobRegex.findAll(body)) {
                val b64 = m.groupValues[1].replace(Regex("\\s+"), "")
                val decoded = runCatching {
                    String(Base64.getMimeDecoder().decode(b64), Charsets.UTF_8).trim()
                }.getOrNull()
                if (decoded != null && (decoded.startsWith("[") || decoded.startsWith("{"))) {
                    candidates += decoded
                }
            }
        }

        // Try the largest / most promising JSON payloads first
        for (raw in candidates.sortedByDescending { it.length }) {
            val parsed = runCatching {
                StructuredParsers.parseJsonContent(
                    rawJson = raw,
                    moduleId = moduleId,
                    title = title,
                    inst = inst,
                    subId = subId,
                    vault = vault,
                    imagesDir = imagesDir,
                    relativeImageMap = relativeImageMap
                )
            }.getOrNull()
            if (parsed != null && (parsed.questions.isNotEmpty() || parsed.flashcards.isNotEmpty())) {
                return parsed
            }
        }
        return null
    }

    /**
     * Scans forward from [startIndex] to extract a balanced `[...]` or `{...}` literal,
     * properly respecting quoted strings and backslash escapes.
     */
    internal fun extractBalancedJsonLiteral(source: String, startIndex: Int): String? {
        var i = startIndex
        while (i < source.length && source[i].isWhitespace()) i++
        if (i >= source.length) return null
        val openChar = source[i]
        val closeChar = when (openChar) {
            '[' -> ']'
            '{' -> '}'
            else -> return null
        }
        var depth = 0
        var inString = false
        var stringQuote = '"'
        var escaped = false
        val start = i
        while (i < source.length) {
            val ch = source[i]
            if (inString) {
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == stringQuote) {
                    inString = false
                }
            } else {
                when (ch) {
                    '"', '\'' -> {
                        inString = true
                        stringQuote = ch
                    }
                    openChar -> depth++
                    closeChar -> {
                        depth--
                        if (depth == 0) {
                            return source.substring(start, i + 1)
                        }
                    }
                }
            }
            i++
        }
        return null
    }

    // -------------------------------------------------------------------------
    // TIER 2: SEMANTIC QUESTION CARD DOM PARSER
    // -------------------------------------------------------------------------
    private fun parseSemanticQuestionCards(
        doc: Document,
        moduleId: String,
        defaultChapterTitle: String,
        inst: String,
        subId: String,
        vault: String,
        imagesDir: File?,
        relativeImageMap: Map<String, String>
    ): List<QuestionEntity> {
        var cards = doc.select(QUESTION_CARD_SELECTOR).toList()

        // Filter out outer wrapper containers that themselves contain inner question cards
        if (cards.isNotEmpty()) {
            val cardSet = cards.toSet()
            cards = cards.filter { el ->
                el.allElements.none { desc -> desc !== el && desc in cardSet }
            }
        }

        // Generic card fallback if no specific question-card classes exist
        if (cards.isEmpty()) {
            val genericCandidates = doc.select(".card, article, section, .box, .item").toList().filter { el ->
                val textLen = el.text().length
                textLen in 35..12000 && looksLikeQuestionContainer(el)
            }
            val candSet = genericCandidates.toSet()
            cards = genericCandidates.filter { el ->
                el.allElements.none { desc -> desc !== el && desc in candSet }
            }
        }

        if (cards.isEmpty()) return emptyList()

        // Walk document in order to map each question card to its nearest preceding chapter heading
        val chapterForCard = mapChapterHeadingsToCards(doc, cards, defaultChapterTitle)

        val questions = mutableListOf<QuestionEntity>()
        for (card in cards) {
            val chTitle = chapterForCard[card] ?: defaultChapterTitle
            val q = parseSingleQuestionCard(
                card = card,
                moduleId = moduleId,
                chapterTitle = chTitle,
                inst = inst,
                subId = subId,
                vault = vault,
                nextNumber = questions.size + 1,
                imagesDir = imagesDir,
                relativeImageMap = relativeImageMap
            )
            if (q != null) questions += q
        }
        return questions
    }

    private fun looksLikeQuestionContainer(el: Element): Boolean {
        if (el.select(OPTION_SELECTOR).size >= 2) return true
        if (el.select("input[type=radio], input[type=checkbox]").size >= 2) return true
        val optLists = el.select("ul, ol").toList().filter { list ->
            val items = list.select("> li")
            items.size in 2..6 && !isInsideExplanationOrPearl(list, el)
        }
        if (optLists.isNotEmpty()) return true
        val lines = elementToPreservedLines(el).lines()
        val optLineCount = lines.count { optionPrefixLineRegex.containsMatchIn(it) }
        return optLineCount >= 2
    }

    private fun mapChapterHeadingsToCards(
        doc: Document,
        cards: List<Element>,
        defaultTitle: String
    ): Map<Element, String> {
        val cardSet = cards.toSet()
        val headingSet = doc.select(CHAPTER_HEADING_SELECTOR)
            .toList()
            .filter { h ->
                // Ignore headings located INSIDE a question card
                var p: Element? = h
                var insideCard = false
                while (p != null) {
                    if (p in cardSet) {
                        insideCard = true
                        break
                    }
                    p = p.parent()
                }
                !insideCard
            }
            .toSet()

        val result = HashMap<Element, String>()
        var currentChapter = defaultTitle

        fun walk(el: Element) {
            if (el in cardSet) {
                result[el] = currentChapter
                return
            }
            if (el in headingSet) {
                val txt = ImportersAndCrypto.cleanAntiBotText(el.text())
                if (txt.length in 3..110 && !txt.startsWith("Q", ignoreCase = false) && !txt.matches(Regex("^\\d+$"))) {
                    currentChapter = txt
                }
            }
            for (child in el.children()) {
                walk(child)
            }
        }
        doc.body()?.let { walk(it) }
        return result
    }

    private fun parseSingleQuestionCard(
        card: Element,
        moduleId: String,
        chapterTitle: String,
        inst: String,
        subId: String,
        vault: String,
        nextNumber: Int,
        imagesDir: File?,
        relativeImageMap: Map<String, String>
    ): QuestionEntity? {
        // 1. Extract all images inside this question card
        val rawImageUrls = extractImagesFromElement(card)
        val persistedImages = ImportersAndCrypto.persistImagesOffline(rawImageUrls, imagesDir, relativeImageMap)

        // Work on a clone so we can cleanly peel off explanation / pearl / answer-key / options
        val work = card.clone()

        // 2. Extract clinical pearl elements
        val pearlEls = work.select(PEARL_SELECTOR)
        val pearlText = pearlEls.map { ImportersAndCrypto.cleanAntiBotText(elementToPreservedLines(it)) }
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString("\n")
        pearlEls.forEach { it.remove() }

        // 3. Extract explanation elements (BEFORE options so explanation <ul><li> bullets aren't misread as options!)
        val expEls = work.select(EXPLANATION_SELECTOR).toList().filter { el ->
            // Avoid accidentally matching the whole card if the card itself has an explanation class
            el !== work
        }
        val expParts = mutableListOf<String>()
        for (el in expEls) {
            val cloneExp = el.clone()
            cloneExp.select("summary").remove() // Remove "Show Answer / View Explanation" button text
            val txt = ImportersAndCrypto.cleanAntiBotText(elementToPreservedLines(cloneExp))
            if (txt.isNotBlank()) expParts += txt
        }
        var explanationText = expParts.distinct().joinToString("\n\n")
        expEls.forEach { it.remove() }

        // 4. Extract explicit answer-key elements (keep text for correct-index resolution)
        val ansEls = work.select(ANSWER_KEY_SELECTOR).toList().filter { it !== work }
        val explicitAnswerKeyText = ansEls.joinToString(" ") { ImportersAndCrypto.cleanAntiBotText(it.text()) }
        ansEls.forEach { it.remove() }

        // 5. Extract options & detect CSS/attribute/style/checkmark correct answer
        val (options, domCorrectIdx, optionElsToRemove) = extractDomOptions(work)

        var finalOptions = options
        var correctIdx = domCorrectIdx

        if (finalOptions.size >= 2) {
            optionElsToRemove.forEach { runCatching { it.remove() } }
        }

        // 6. Extract stem
        val stemEl = work.select(STEM_SELECTOR).firstOrNull()
        var stemText = if (stemEl != null) {
            ImportersAndCrypto.cleanAntiBotText(elementToPreservedLines(stemEl))
        } else {
            // Strip obvious metadata/action chrome before reading remaining stem text
            work.select("button, .q-meta, .question-meta, .meta, .tags, .badges, .bookmark, .actions, .q-footer").remove()
            ImportersAndCrypto.cleanAntiBotText(elementToPreservedLines(work))
        }

        // Fallback: if no DOM option elements were found, parse options out of the card's text
        if (finalOptions.size < 2) {
            val fullCardText = ImportersAndCrypto.cleanAntiBotText(elementToPreservedLines(work))
            val parsedFallback = StructuredParsers.parseSingleBlockMcq(fullCardText)
            if (parsedFallback != null) {
                stemText = parsedFallback.stem
                finalOptions = parsedFallback.options
                if (correctIdx < 0) correctIdx = parsedFallback.correctIndex
                if (explanationText.isBlank()) explanationText = parsedFallback.explanation
            }
        }

        stemText = stemText.replace(leadingQuestionNumRegex, "").trim()
        if (stemText.length < 5 || finalOptions.size < 2) return null

        // 7. Resolve correctIndex if DOM option attributes/classes didn't identify it
        if (correctIdx !in finalOptions.indices) {
            // Check card attributes: data-answer, data-correct, data-correct-index, data-ans
            val attrAns = listOf("data-correct-index", "data-correct", "data-answer", "data-ans", "data-right")
                .firstNotNullOfOrNull { attr -> card.attr(attr).takeIf { it.isNotBlank() } }
            if (attrAns != null) {
                correctIdx = resolveAnswerStringToIndex(attrAns, finalOptions)
            }
        }
        if (correctIdx !in finalOptions.indices && explicitAnswerKeyText.isNotBlank()) {
            correctIdx = resolveAnswerFromText(explicitAnswerKeyText, finalOptions)
        }
        if (correctIdx !in finalOptions.indices && explanationText.isNotBlank()) {
            // Check first 260 chars of explanation for "Ans: B" / "Correct Answer: (c)" / "Answer: Amiodarone"
            correctIdx = resolveAnswerFromText(explanationText.take(260), finalOptions)
        }
        if (correctIdx !in finalOptions.indices) {
            // Check full card text as last resort
            val cardClean = ImportersAndCrypto.cleanAntiBotText(card.text())
            correctIdx = resolveAnswerFromText(cardClean, finalOptions)
        }
        if (correctIdx !in finalOptions.indices) correctIdx = 0

        // 8. Extract inline Clinical Pearl from explanation if none found in DOM
        var finalPearl = pearlText
        if (finalPearl.isBlank() && explanationText.isNotBlank()) {
            val (expTrimmed, extractedPearl) = StructuredParsers.splitInlinePearl(explanationText)
            explanationText = expTrimmed
            finalPearl = extractedPearl
        }

        val finalExplanation = explanationText.ifBlank {
            "Correct option: ${'A' + correctIdx}. ${finalOptions[correctIdx]}"
        }

        val qSubId = ImportersAndCrypto.detectSubjectId(chapterTitle, "$stemText ${finalExplanation.take(300)}", subId)
        val buzz = ImportersAndCrypto.extractBuzzwords("$stemText $finalExplanation $finalPearl")

        return QuestionEntity(
            id = "${moduleId}_q_$nextNumber",
            moduleId = moduleId,
            chapterId = "${moduleId}_ch_${chapterTitle.lowercase().hashCode()}",
            chapterTitle = chapterTitle,
            subjectId = qSubId,
            institute = inst,
            vault = vault,
            questionNumber = nextNumber,
            stem = stemText,
            optionsJson = ImportersAndCrypto.json.encodeToString(finalOptions.take(6)),
            correctIndex = correctIdx.coerceIn(0, finalOptions.take(6).lastIndex),
            explanation = finalExplanation,
            clinicalPearl = finalPearl,
            imageUrlsJson = ImportersAndCrypto.json.encodeToString(persistedImages),
            buzzwordsCsv = buzz.joinToString(",")
        )
    }

    private data class DomOptionsResult(
        val options: List<String>,
        val correctIndex: Int,
        val elementsToRemove: List<Element>
    )

    private fun extractDomOptions(container: Element): DomOptionsResult {
        // Priority 1: Explicit semantic option elements
        var rawEls: List<Element> = container.select(OPTION_SELECTOR).toList().filter { it !== container }
        if (rawEls.size >= 2) {
            val set = rawEls.toSet()
            rawEls = rawEls.filter { el -> el.allElements.none { d -> d !== el && d in set } }
        }

        // Priority 2: Options wrapper (.options / .choices / .answers) children
        if (rawEls.size < 2) {
            val optGroup = container.select(".options, .choices, .q-options, .mcq-options, .answer-list, .option-list").firstOrNull()
            if (optGroup != null) {
                val kids = optGroup.children().toList().filter { it.text().isNotBlank() }
                if (kids.size in 2..6) rawEls = kids
            }
        }

        // Priority 3: <ol> or <ul> list with 2..6 items
        if (rawEls.size < 2) {
            val listEl = container.select("ol, ul").firstOrNull { list ->
                val items = list.select("> li")
                items.size in 2..6
            }
            if (listEl != null) {
                rawEls = listEl.select("> li").toList()
            }
        }

        // Priority 4: Radio/checkbox labels
        if (rawEls.size < 2) {
            val labels = container.select("label").toList().filter { it.select("input[type=radio], input[type=checkbox]").isNotEmpty() }
            if (labels.size in 2..6) {
                rawEls = labels
            }
        }

        if (rawEls.size < 2) return DomOptionsResult(emptyList(), -1, emptyList())

        val options = mutableListOf<String>()
        var correctIdx = -1
        for (el in rawEls.take(6)) {
            val isMarkedCorrect = isElementMarkedCorrect(el)
            var txt = ImportersAndCrypto.cleanAntiBotText(elementToPreservedLines(el))
            if (checkmarkRegex.containsMatchIn(txt)) {
                if (correctIdx < 0) correctIdx = options.size
                txt = checkmarkRegex.replace(txt, "").trim()
            }
            txt = txt.replace(leadingOptionPrefixRegex, "").trim()
            if (txt.isNotBlank()) {
                if (isMarkedCorrect && correctIdx < 0) {
                    correctIdx = options.size
                }
                options += txt
            }
        }
        return DomOptionsResult(options, correctIdx, rawEls)
    }

    internal fun isElementMarkedCorrect(el: Element): Boolean {
        // Check element + immediate parent/children for class/attribute/inline-style markers
        val nodesToCheck = buildList {
            add(el)
            addAll(el.select("input, span, div, p, b, strong, i, label").take(8))
        }
        for (node in nodesToCheck) {
            val cls = node.className()
            if (cls.isNotBlank() && correctClassRegex.containsMatchIn(cls) && !wrongClassRegex.containsMatchIn(cls)) {
                return true
            }
            val dataCorrect = node.attr("data-correct").ifBlank {
                node.attr("data-is-correct").ifBlank {
                    node.attr("data-answer").ifBlank { node.attr("data-right") }
                }
            }.lowercase().trim()
            if (dataCorrect in setOf("true", "1", "yes", "correct", "right")) {
                return true
            }
            if (node.attr("aria-checked").equals("true", true)) return true
            if (node.tagName().equals("input", true) && node.hasAttr("checked")) return true

            val style = node.attr("style")
            if (style.isNotBlank() && greenInlineStyleRegex.containsMatchIn(style)) {
                return true
            }
        }
        return false
    }

    private fun isInsideExplanationOrPearl(el: Element, boundary: Element): Boolean {
        var cur: Element? = el.parent()
        while (cur != null && cur !== boundary) {
            val cls = cur.className().lowercase()
            if (cls.contains("explanation") || cls.contains("solution") || cls.contains("rationale") ||
                cls.contains("pearl") || cls.contains("ans-desc") || cur.tagName().equals("details", true)
            ) {
                return true
            }
            cur = cur.parent()
        }
        return false
    }

    // -------------------------------------------------------------------------
    // TIER 2B: HTML TABLE PARSER (MCQ tables or Front/Back flashcard tables)
    // -------------------------------------------------------------------------
    private fun parseHtmlTables(
        doc: Document,
        moduleId: String,
        title: String,
        inst: String,
        subId: String,
        vault: String,
        imagesDir: File?,
        relativeImageMap: Map<String, String>
    ): ImportResult? {
        val tables = doc.select("table")
        if (tables.isEmpty()) return null

        val questions = mutableListOf<QuestionEntity>()
        val cards = mutableListOf<FlashcardEntity>()

        for (table in tables) {
            val rows = table.select("tr")
            if (rows.size < 2) continue
            val firstCells = rows.first().select("th, td").map { ImportersAndCrypto.cleanAntiBotText(it.text()).lowercase() }
            val hasHeader = rows.first().select("th").isNotEmpty() ||
                firstCells.any { it.contains("question") || it.contains("front") || it.contains("option") || it.contains("answer") }
            val dataRows = if (hasHeader) rows.drop(1) else rows

            // Detect MCQ table (5+ columns: Q, A, B, C, D, [Answer], [Explanation])
            val isMcqTable = firstCells.size >= 5 && (
                firstCells.any { it.contains("option") || it.contains("choice") || it == "a" || it == "b" } ||
                    firstCells.any { it.contains("question") || it.contains("stem") }
                )

            if (isMcqTable) {
                val qCol = firstCells.indexOfFirst { it.contains("question") || it.contains("stem") }.takeIf { it >= 0 } ?: 0
                val ansCol = firstCells.indexOfFirst { it.contains("answer") || it == "ans" || it == "key" || it.contains("correct") }
                val expCol = firstCells.indexOfFirst { it.contains("exp") || it.contains("rationale") || it.contains("solution") }
                val optCols = firstCells.indices.filter { idx ->
                    idx != qCol && idx != ansCol && idx != expCol &&
                        (firstCells[idx].contains("opt") || firstCells[idx].contains("choice") || firstCells[idx] in setOf("a", "b", "c", "d", "e", "1", "2", "3", "4"))
                }.ifEmpty { listOf(1, 2, 3, 4).filter { it < firstCells.size } }

                for (row in dataRows) {
                    val cells = row.select("td")
                    if (cells.size < 5) continue
                    val stem = ImportersAndCrypto.cleanAntiBotText(cells.getOrNull(qCol)?.text())
                    val opts = optCols.mapNotNull { cIdx ->
                        ImportersAndCrypto.cleanAntiBotText(cells.getOrNull(cIdx)?.text()).takeIf { it.isNotBlank() }
                    }
                    if (stem.length < 5 || opts.size < 2) continue
                    val ansStr = if (ansCol >= 0) ImportersAndCrypto.cleanAntiBotText(cells.getOrNull(ansCol)?.text()) else ""
                    val expStr = if (expCol >= 0) ImportersAndCrypto.cleanAntiBotText(cells.getOrNull(expCol)?.text()) else ""
                    val correctIdx = resolveAnswerStringToIndex(ansStr, opts).coerceIn(0, opts.lastIndex)
                    val imgs = ImportersAndCrypto.persistImagesOffline(extractImagesFromElement(row), imagesDir, relativeImageMap)
                    val buzz = ImportersAndCrypto.extractBuzzwords("$stem $expStr")
                    questions += QuestionEntity(
                        id = "${moduleId}_q_${questions.size + 1}",
                        moduleId = moduleId,
                        chapterId = "${moduleId}_ch_table",
                        chapterTitle = title,
                        subjectId = ImportersAndCrypto.detectSubjectId(title, stem, subId),
                        institute = inst,
                        vault = vault,
                        questionNumber = questions.size + 1,
                        stem = stem,
                        optionsJson = ImportersAndCrypto.json.encodeToString(opts),
                        correctIndex = correctIdx,
                        explanation = expStr.ifBlank { "Correct option: ${'A' + correctIdx}. ${opts[correctIdx]}" },
                        imageUrlsJson = ImportersAndCrypto.json.encodeToString(imgs),
                        buzzwordsCsv = buzz.joinToString(",")
                    )
                }
            } else if (firstCells.size == 2 && (firstCells[0].contains("front") || firstCells[0].contains("term") || firstCells[0].contains("question"))) {
                for (row in dataRows) {
                    val cells = row.select("td")
                    if (cells.size < 2) continue
                    val f = ImportersAndCrypto.cleanAntiBotText(cells[0].text())
                    val b = ImportersAndCrypto.cleanAntiBotText(cells[1].text())
                    if (f.isNotBlank() && b.isNotBlank()) {
                        cards += FlashcardEntity(
                            id = "${moduleId}_fc_${cards.size + 1}",
                            moduleId = moduleId,
                            deckName = title,
                            subjectId = subId,
                            institute = inst,
                            front = f,
                            back = b
                        )
                    }
                }
            }
        }

        return when {
            questions.isNotEmpty() -> ImportResult(
                module = StudyModuleEntity(moduleId, title, inst, subId, vault, questions.size, "qbank"),
                questions = questions
            )
            cards.isNotEmpty() -> ImportResult(
                module = StudyModuleEntity(moduleId, title, inst, subId, vault, cards.size, "flashcards"),
                flashcards = cards
            )
            else -> null
        }
    }

    // -------------------------------------------------------------------------
    // TIER 3: FLAT-SIBLING DOM -> STRUCTURED TEXT WITH INLINE MARKERS
    // -------------------------------------------------------------------------
    private fun convertDomToStructuredText(
        doc: Document,
        imagesDir: File?,
        relativeImageMap: Map<String, String>
    ): String {
        val sb = StringBuilder()
        val blockTags = setOf("p", "div", "li", "h1", "h2", "h3", "h4", "h5", "h6", "tr", "hr", "section", "article", "blockquote", "details")

        fun visit(node: Node, olCounter: IntArray?) {
            when (node) {
                is TextNode -> {
                    val txt = node.text()
                    if (txt.isNotEmpty()) sb.append(txt)
                }
                is Element -> {
                    val tag = node.tagName().lowercase()
                    if (tag == "br") {
                        sb.append('\n')
                        return
                    }
                    if (tag == "img") {
                        val urls = extractImagesFromElement(node)
                        val persisted = ImportersAndCrypto.persistImagesOffline(urls, imagesDir, relativeImageMap)
                        persisted.forEach { u ->
                            sb.append("\n[[IMG:").append(u).append("]]\n")
                        }
                        return
                    }
                    if (tag == "hr") {
                        sb.append("\n---\n")
                        return
                    }

                    val isBlock = tag in blockTags
                    if (isBlock && sb.isNotEmpty() && sb.last() != '\n') sb.append('\n')

                    // If this is a <li> inside an <ol> or <ul> with 2..5 items, prefix A) B) C) D) if not already prefixed
                    if (tag == "li" && olCounter != null) {
                        val rawTxt = node.text().trim()
                        if (!optionPrefixLineRegex.containsMatchIn(rawTxt) && olCounter[0] in 0..4) {
                            sb.append(('A' + olCounter[0])).append(") ")
                        }
                        olCounter[0]++
                    }

                    val childCounter = if (tag == "ol" || tag == "ul") {
                        val liCount = node.select("> li").size
                        if (liCount in 2..5) intArrayOf(0) else null
                    } else null

                    for (child in node.childNodes()) {
                        visit(child, if (tag == "ol" || tag == "ul") childCounter else null)
                    }

                    // Tag CSS/style-highlighted correct options inline so the heuristic parser knows!
                    if ((tag == "li" || tag == "p" || tag == "div" || tag == "label") && isElementMarkedCorrect(node)) {
                        sb.append(" [[CORRECT_MARK]]")
                    }

                    if (isBlock && sb.isNotEmpty() && sb.last() != '\n') sb.append('\n')
                }
            }
        }

        doc.body()?.let { visit(it, null) }
        return ImportersAndCrypto.cleanAntiBotTextPreserveMarkers(sb.toString())
    }

    // -------------------------------------------------------------------------
    // SHARED HELPERS
    // -------------------------------------------------------------------------
    internal fun extractImagesFromElement(el: Element): List<String> {
        val urls = LinkedHashSet<String>()
        val imgs = if (el.tagName().equals("img", true)) listOf(el) else el.select("img")
        for (img in imgs) {
            val raw = listOf("src", "data-src", "data-original", "data-lazy-src", "data-url")
                .firstNotNullOfOrNull { attr -> img.attr(attr).trim().takeIf { it.isNotBlank() } }
                ?: continue
            val cleaned = ImportersAndCrypto.stripZeroWidth(raw)
            val fixed = if (cleaned.startsWith("//")) "https:$cleaned" else cleaned
            // Skip tiny 1x1 tracking pixels / empty svg placeholders
            if (fixed.startsWith("data:image/svg+xml", true) && fixed.length < 220) continue
            urls += fixed
        }
        return urls.toList()
    }

    internal fun elementToPreservedLines(el: Element): String {
        val sb = StringBuilder()
        val blockTags = setOf("p", "div", "li", "tr", "h1", "h2", "h3", "h4", "h5", "h6", "blockquote")
        fun walk(node: Node) {
            when (node) {
                is TextNode -> sb.append(node.text())
                is Element -> {
                    val tag = node.tagName().lowercase()
                    if (tag == "br") {
                        sb.append('\n')
                        return
                    }
                    if (tag == "script" || tag == "style" || tag == "noscript") return
                    val isBlock = tag in blockTags
                    if (isBlock && sb.isNotEmpty() && sb.last() != '\n') sb.append('\n')
                    for (child in node.childNodes()) walk(child)
                    if (isBlock && sb.isNotEmpty() && sb.last() != '\n') sb.append('\n')
                }
            }
        }
        walk(el)
        return sb.toString()
    }

    internal fun resolveAnswerFromText(text: String, options: List<String>): Int {
        if (text.isBlank() || options.isEmpty()) return -1

        // 1. Explicit Answer: A / (B) / Option C / 2
        val m = explicitAnswerLetterRegex.find(text)
        if (m != null) {
            val token = m.groupValues[1].ifBlank { m.groupValues[2].ifBlank { m.groupValues[3] } }
            val idx = resolveAnswerStringToIndex(token, options)
            if (idx in options.indices) return idx
        }

        // 2. Match explicit answer text ("Correct Answer: Amiodarone") against option text
        val textMatch = explicitAnswerTextRegex.find(text)
        if (textMatch != null) {
            val ansPhrase = textMatch.groupValues[1].substringBefore('\n').trim()
            val idx = resolveAnswerStringToIndex(ansPhrase, options)
            if (idx in options.indices) return idx
        }
        return -1
    }

    internal fun resolveAnswerStringToIndex(rawAnswer: String, options: List<String>, preferZeroBased: Boolean = false): Int {
        val cleaned = rawAnswer.trim()
        if (cleaned.isBlank() || options.isEmpty()) return -1

        // Single letter A-E (possibly wrapped like "(B)", "[C]", "B.", "Option B")
        val letterMatch = Regex("^(?:option\\s*)?(?:\\(?([A-Ea-e])\\)?|\\[([A-Ea-e])\\])(?:\\.|\\)|\\s*:|\\s*-|\\s|$)", RegexOption.IGNORE_CASE)
            .find(cleaned)
        if (letterMatch != null) {
            val ch = letterMatch.groupValues[1].ifBlank { letterMatch.groupValues[2] }.uppercase().firstOrNull()
            if (ch != null) {
                val idx = ch - 'A'
                if (idx in options.indices) return idx
            }
        }

        // Pure integer index (0..4 or 1..5)
        cleaned.toIntOrNull()?.let { n ->
            return if (preferZeroBased) {
                when {
                    n in options.indices -> n
                    n in 1..options.size -> n - 1
                    else -> -1
                }
            } else {
                when {
                    n in 1..options.size -> n - 1
                    n in options.indices -> n
                    else -> -1
                }
            }
        }

        // Direct / partial text match against options
        val normAns = cleaned.lowercase().replace(Regex("\\s+"), " ")
        options.forEachIndexed { idx, opt ->
            val normOpt = opt.lowercase().replace(Regex("\\s+"), " ")
            if (normOpt == normAns) return idx
        }
        options.forEachIndexed { idx, opt ->
            val normOpt = opt.lowercase().replace(Regex("\\s+"), " ")
            if (normOpt.length >= 4 && (normAns.contains(normOpt) || normOpt.contains(normAns))) return idx
        }
        return -1
    }
}

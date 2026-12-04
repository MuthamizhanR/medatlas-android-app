package com.medatlas.qbank.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.jsoup.parser.Parser
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.Charset
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

data class ImportResult(
    val module: StudyModuleEntity,
    val questions: List<QuestionEntity> = emptyList(),
    val flashcards: List<FlashcardEntity> = emptyList()
)

data class StreamingImportOutcome(
    val modules: List<StudyModuleEntity>,
    val totalQuestions: Int,
    val totalFlashcards: Int,
    val firstQuestions: List<QuestionEntity>
)

object ImportersAndCrypto {

    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        prettyPrint = false
    }

    private val zeroWidthRegex = Regex("[\u00AD\u034F\u061C\u180E\u200B-\u200F\u202A-\u202E\u2060-\u206F\uFEFF]")
    private val htmlCommentRegex = Regex("<!--[\\s\\S]*?-->")
    private val scriptBlockRegex = Regex("<script\\b[^>]*>[\\s\\S]*?</script>", RegexOption.IGNORE_CASE)
    private val styleBlockRegex = Regex("<style\\b[^>]*>[\\s\\S]*?</style>", RegexOption.IGNORE_CASE)
    private val noscriptBlockRegex = Regex("<noscript\\b[^>]*>[\\s\\S]*?</noscript>", RegexOption.IGNORE_CASE)
    private val svgBlockRegex = Regex("<svg\\b[^>]*>[\\s\\S]*?</svg>", RegexOption.IGNORE_CASE)
    private val hiddenSpanRegex = Regex(
        "<(?:span|div|p|a)\\b[^>]*style\\s*=\\s*[\"'][^\"']*(?:display\\s*:\\s*none|font-size\\s*:\\s*0|opacity\\s*:\\s*0|visibility\\s*:\\s*hidden)[^\"']*[\"'][^>]*>[\\s\\S]*?</(?:span|div|p|a)>",
        RegexOption.IGNORE_CASE
    )
    private val botWatermarkRegex = Regex(
        "(?:(?:join|shared\\s+(?:by|via)|downloaded\\s+from|credit\\s*:?|powered\\s+by|telegram\\s*:?)\\s*)?@[a-z0-9_]{3,}(?:bot|pg|neet|inicet|med|marrow|prep|dams|btr|cerebellum|dbmci|qbank|notes|channel)[a-z0-9_]*\\b|(?:https?://)?(?:t\\.me|telegram\\.me)/[a-z0-9_/+\\-]+",
        RegexOption.IGNORE_CASE
    )
    private val soundTagRegex = Regex("\\[sound:[^\\]]+\\]", RegexOption.IGNORE_CASE)
    private val htmlTagRegex = Regex("<[^>]+>")
    private val imgTagAttrRegex = Regex(
        "<img\\b[^>]*?(?:data-src|data-original|data-lazy-src|src)\\s*=\\s*(?:\"([^\"]+)\"|'([^']+)'|([^\\s>]+))",
        RegexOption.IGNORE_CASE
    )
    private val dataUriRegex = Regex("^data:image/([a-zA-Z0-9.+\\-]+);base64,([\\s\\S]+)$", RegexOption.IGNORE_CASE)

    private val brTagRegex = Regex("<br\\s*/?>", RegexOption.IGNORE_CASE)
    private val blockCloseTagRegex = Regex("</(?:p|div|li|tr|h[1-6]|blockquote|section|article)>", RegexOption.IGNORE_CASE)
    private val hrTagRegex = Regex("<hr\\s*/?>", RegexOption.IGNORE_CASE)
    private val internalMarkerRegex = Regex("\\[\\[(?:CORRECT_MARK|IMG:[^\\]]+)\\]\\]")
    private val multiSpaceRegex = Regex("[ \\t]{2,}")
    private val newlineSpaceRegex = Regex(" *\\n *")
    private val tripleNewlineRegex = Regex("\\n{3,}")

    internal fun stripZeroWidth(raw: String): String = zeroWidthRegex.replace(raw, "")

    fun cleanAntiBotText(raw: String?): String {
        return cleanAntiBotInternal(raw, preserveMarkers = false)
    }

    internal fun cleanAntiBotTextPreserveMarkers(raw: String?): String {
        return cleanAntiBotInternal(raw, preserveMarkers = true)
    }

    private fun cleanAntiBotInternal(raw: String?, preserveMarkers: Boolean): String {
        if (raw.isNullOrBlank()) return ""
        var s = zeroWidthRegex.replace(raw, "")
        // Fast-path: skip expensive HTML tag/block regexes when text has no '<' and no '&'
        val hasAngle = s.indexOf('<') >= 0
        if (hasAngle) {
            if (s.contains("<!--")) s = htmlCommentRegex.replace(s, "")
            if (s.contains("<script", true)) s = scriptBlockRegex.replace(s, "")
            if (s.contains("<style", true)) s = styleBlockRegex.replace(s, "")
            if (s.contains("<noscript", true)) s = noscriptBlockRegex.replace(s, "")
            if (s.contains("<svg", true)) s = svgBlockRegex.replace(s, "")
            if (s.contains("style", true)) s = hiddenSpanRegex.replace(s, "")
            s = brTagRegex.replace(s, "\n")
            s = blockCloseTagRegex.replace(s, "\n")
            s = hrTagRegex.replace(s, "\n---\n")
            s = htmlTagRegex.replace(s, "")
        }
        if (s.indexOf('&') >= 0) {
            s = Parser.unescapeEntities(s, false)
        }
        if (s.indexOf('\u00A0') >= 0) s = s.replace('\u00A0', ' ')
        if (s.indexOf('@') >= 0 || s.contains("t.me", true) || s.contains("telegram", true)) {
            s = botWatermarkRegex.replace(s, "")
        }
        if (s.contains("[sound:", true)) {
            s = soundTagRegex.replace(s, "")
        }
        if (!preserveMarkers && s.contains("[[")) {
            s = internalMarkerRegex.replace(s, "")
        }
        if (s.indexOf('\r') >= 0) s = s.replace("\r\n", "\n").replace('\r', '\n')
        s = multiSpaceRegex.replace(s, " ")
        if (s.indexOf('\n') >= 0) {
            s = newlineSpaceRegex.replace(s, "\n")
            s = tripleNewlineRegex.replace(s, "\n\n")
        }
        return s.trim()
    }

    fun extractImageUrls(vararg htmlSources: String?): List<String> {
        val urls = LinkedHashSet<String>()
        for (src in htmlSources) {
            if (src.isNullOrBlank()) continue
            val cleaned = zeroWidthRegex.replace(src, "")
            for (m in imgTagAttrRegex.findAll(cleaned)) {
                val u = (m.groupValues[1].ifBlank { m.groupValues[2].ifBlank { m.groupValues[3] } }).trim()
                val fixed = if (u.startsWith("//")) "https:$u" else u
                if (fixed.isNotBlank() && !(fixed.startsWith("data:image/svg+xml", true) && fixed.length < 220)) {
                    urls += fixed
                }
            }
            // Also capture plain external image URLs embedded in text/explanations (from medatlas_parser.js)
            for (plainUrl in StreamingHtmlParser.extractPlainImageUrls(cleaned)) {
                urls += plainUrl
            }
        }
        return urls.toList()
    }

    private val driveImgIdRegex = Regex("(?:drive\\.google\\.com/(?:file/d/|open\\?id=|uc\\?(?:.*&)?id=)|/d/)([a-zA-Z0-9_-]{15,})")

    internal fun persistImagesOffline(
        rawUrls: List<String>,
        imagesDir: File?,
        relativeImageMap: Map<String, String> = emptyMap()
    ): List<String> {
        if (rawUrls.isEmpty()) return emptyList()
        val resolved = LinkedHashSet<String>()
        for (raw in rawUrls) {
            val u = raw.trim()
            if (u.isBlank()) continue
            when {
                u.startsWith("file://", true) || u.startsWith("http://", true) || u.startsWith("https://", true) -> {
                    val normalizedUrl = if (u.contains("drive.google.com", ignoreCase = true)) {
                        val m = driveImgIdRegex.find(u)
                        if (m != null) "https://lh3.googleusercontent.com/d/${m.groupValues[1]}" else u
                    } else u
                    resolved += normalizedUrl
                }
                u.startsWith("data:image/", true) -> {
                    if (imagesDir != null) {
                        val saved = saveDataUriToFile(u, imagesDir)
                        if (saved != null) resolved += saved
                    } else {
                        resolved += u
                    }
                }
                else -> {
                    val normalized = u.removePrefix("./").removePrefix("/").substringBefore('?').substringBefore('#')
                    val byPath = relativeImageMap[normalized.lowercase()]
                        ?: relativeImageMap[normalized.substringAfterLast('/').lowercase()]
                    if (byPath != null) {
                        resolved += byPath
                    }
                }
            }
        }
        return resolved.take(12).toList()
    }

    private fun saveDataUriToFile(dataUri: String, imagesDir: File): String? {
        val m = dataUriRegex.matchEntire(dataUri.trim()) ?: return null
        val subtype = m.groupValues[1].lowercase()
        if (subtype.contains("svg")) return null
        val ext = when {
            subtype.contains("png") -> "png"
            subtype.contains("webp") -> "webp"
            subtype.contains("gif") -> "gif"
            else -> "jpg"
        }
        val b64Payload = m.groupValues[2].replace(Regex("\\s+"), "")
        val bytes = runCatching { Base64.getMimeDecoder().decode(b64Payload) }.getOrNull() ?: return null
        if (bytes.size < 32) return null
        return writeHashedImagePublic(bytes, ext, imagesDir)
    }

    internal fun writeHashedImagePublic(bytes: ByteArray, ext: String, imagesDir: File): String? {
        return runCatching {
            if (!imagesDir.exists()) imagesDir.mkdirs()
            val hash = sha256Hex(bytes).take(16)
            val target = File(imagesDir, "img_${hash}.$ext")
            if (!target.exists() || target.length() == 0L) {
                FileOutputStream(target).use { it.write(bytes) }
            }
            "file://${target.absolutePath}"
        }.getOrNull()
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        val sb = StringBuilder(digest.size * 2)
        for (b in digest) {
            sb.append(String.format("%02x", b))
        }
        return sb.toString()
    }

    fun detectInstitute(filename: String, sample: String, override: String): String {
        val cleanSample = if (sample.contains("<style", true) || sample.contains("<script", true)) {
            cleanAntiBotText(sample).take(1200)
        } else {
            sample.take(1200)
        }
        return StreamingHtmlParser.detectInstituteWithPath(filename, emptyList(), cleanSample, override)
    }

    fun detectVault(filename: String, sample: String, override: String): String {
        val cleanSample = if (sample.contains("<style", true) || sample.contains("<script", true)) {
            cleanAntiBotText(sample).take(800)
        } else {
            sample.take(800)
        }
        return StreamingHtmlParser.detectVaultType(filename, emptyList(), cleanSample, override)
    }

    fun detectSubjectId(filename: String, sample: String, override: String): String {
        if (override != "auto" && override.isNotBlank() && CurriculumCatalog.SUBJECT_BY_ID.containsKey(override)) {
            return override
        }
        val cleanSample = if (sample.contains("<style", true) || sample.contains("<script", true)) {
            cleanAntiBotText(sample).take(1200)
        } else {
            sample.take(1200)
        }
        val candidates = buildList {
            if (filename.isNotBlank()) add(filename)
            if (cleanSample.isNotBlank()) add(cleanSample)
        }
        return StreamingHtmlParser.normalizeSubjectId(candidates, filename)
    }

    fun extractBuzzwords(text: String): List<String> {
        val lower = text.lowercase()
        val matched = LinkedHashSet<String>()
        for (concept in CurriculumCatalog.CLINICAL_CONCEPTS) {
            if (lower.contains(concept.label.lowercase()) || lower.contains(concept.key.replace("_", " "))) {
                matched += concept.key
            }
        }
        // Dynamic concept miner from medatlas_parser.js
        val dynamic = StreamingHtmlParser.extractDynamicConceptsFromText(text)
        for ((key, _) in dynamic.concepts) {
            if (matched.size >= 10) break
            matched += key.replace(' ', '_')
        }
        return matched.take(10).toList()
    }

    private fun queryFileSize(context: Context, uri: Uri): Long {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else -1L
            }
        }.getOrNull() ?: -1L
    }

    /**
     * Memory-safe streaming URI importer combining the exact `medatlas_parser.js` engine:
     *  - 400 MB – 2 GB safe random-access `.apkg` / `.zip` via FileChannel
     *  - 100+ MB safe 4 MB-chunked `TESTS_LIST` / `QUIZ_DATA` / `QBANK_DATA` HTML streaming
     *  - Full Jsoup DOMParser + multi-schema JSON + CSV/TSV + plaintext heuristic fallback
     */
    fun importUriStreaming(
        context: Context,
        uri: Uri,
        displayName: String,
        instituteOverride: String,
        subjectOverride: String,
        vaultOverride: String,
        onProgress: ((Float, String) -> Unit)? = null,
        onQuestionBatch: (List<QuestionEntity>) -> Unit,
        onFlashcardBatch: (List<FlashcardEntity>) -> Unit
    ): StreamingImportOutcome {
        val imagesDir = OfflineMediaManager(context).getImagesDir()
        val fileSize = queryFileSize(context, uri)
        val lowerName = displayName.lowercase()

        // Peek magic bytes (PK\x03\x04) to detect ZIP / .apkg even when SAF filename lacks an extension
        val isZipMagic = runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                val header = ByteArray(4)
                val n = input.read(header)
                n >= 4 && header[0] == 0x50.toByte() && header[1] == 0x4B.toByte() &&
                    (header[2] == 0x03.toByte() || header[2] == 0x05.toByte() || header[2] == 0x07.toByte())
            } ?: false
        }.getOrDefault(false)

        if (isZipMagic || lowerName.endsWith(".apkg") || lowerName.endsWith(".zip")) {
            val zipOut = SlicedZipApkgReader.importZipOrApkgStreaming(
                context = context,
                uri = uri,
                displayName = displayName,
                fileSizeBytes = fileSize,
                instituteOverride = instituteOverride,
                subjectOverride = subjectOverride,
                vaultOverride = vaultOverride,
                imagesDir = imagesDir,
                onProgress = onProgress,
                onQuestionBatch = onQuestionBatch,
                onFlashcardBatch = onFlashcardBatch
            )
            return StreamingImportOutcome(
                modules = zipOut.modules,
                totalQuestions = zipOut.totalQuestions,
                totalFlashcards = zipOut.totalFlashcards,
                firstQuestions = zipOut.firstQuestions
            )
        }

        // PASS 1 (medatlas_parser.js): Stream-scan HTML files in 4 MB chunks for TESTS_LIST / QUIZ_DATA / QBANK_DATA
        // Handles 100+ MB Marrow / PrepLadder / DAMS HTMLs without ever loading the whole file into RAM!
        if (lowerName.endsWith(".html") || lowerName.endsWith(".htm") || fileSize > 8L * 1024 * 1024) {
            val moduleId = "mod_${UUID.randomUUID().toString().take(8)}"
            val streamSummary = context.contentResolver.openInputStream(uri)?.use { input ->
                StreamingHtmlParser.streamParseHtml(
                    inputStream = BufferedInputStream(input, 64 * 1024),
                    totalBytes = fileSize,
                    filename = displayName,
                    moduleId = moduleId,
                    instituteOverride = instituteOverride,
                    subjectOverride = subjectOverride,
                    vaultOverride = vaultOverride,
                    imagesDir = imagesDir,
                    onProgress = onProgress,
                    onChapterBatch = onQuestionBatch
                )
            }
            if (streamSummary != null && streamSummary.totalQuestions > 0) {
                val cleanTitle = displayName.substringBeforeLast(".").ifBlank { "Imported QBank" }
                val mod = StudyModuleEntity(
                    id = moduleId,
                    title = cleanTitle,
                    institute = streamSummary.primaryInstitute,
                    subjectId = streamSummary.primarySubjectId,
                    vault = streamSummary.primaryVault,
                    itemCount = streamSummary.totalQuestions,
                    moduleType = "qbank"
                )
                return StreamingImportOutcome(
                    modules = listOf(mod),
                    totalQuestions = streamSummary.totalQuestions,
                    totalFlashcards = 0,
                    firstQuestions = streamSummary.firstChapterQuestions
                )
            }
            if (fileSize > 25L * 1024 * 1024) {
                throw IllegalStateException("Large file (${fileSize / 1_048_576} MB) did not contain a TESTS_LIST/QBANK_DATA block and exceeds 25 MB DOM fallback limit.")
            }
        }

        // PASS 2: Generic HTML DOM / JSON / CSV / TSV / Plaintext parser (< 25 MB)
        onProgress?.invoke(0.45f, "Parsing $displayName…")
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Unable to open file \"$displayName\"")
        val text = decodeTextSmartPublic(bytes)
        if (text.isBlank()) throw IllegalStateException("File \"$displayName\" is empty")

        val res = importFromText(
            title = displayName,
            rawText = text,
            instituteOverride = instituteOverride,
            subjectOverride = subjectOverride,
            vaultOverride = vaultOverride,
            imagesDir = imagesDir
        )
        if (res.questions.isEmpty() && res.flashcards.isEmpty()) {
            return StreamingImportOutcome(emptyList(), 0, 0, emptyList())
        }
        if (res.questions.isNotEmpty()) onQuestionBatch(res.questions)
        if (res.flashcards.isNotEmpty()) onFlashcardBatch(res.flashcards)
        return StreamingImportOutcome(
            modules = listOf(res.module),
            totalQuestions = res.questions.size,
            totalFlashcards = res.flashcards.size,
            firstQuestions = res.questions
        )
    }

    /**
     * Compatibility wrapper returning a single ImportResult.
     */
    fun importFromUri(
        context: Context,
        uri: Uri,
        displayName: String,
        instituteOverride: String,
        subjectOverride: String,
        vaultOverride: String
    ): ImportResult {
        val qs = mutableListOf<QuestionEntity>()
        val fcs = mutableListOf<FlashcardEntity>()
        val out = importUriStreaming(
            context = context,
            uri = uri,
            displayName = displayName,
            instituteOverride = instituteOverride,
            subjectOverride = subjectOverride,
            vaultOverride = vaultOverride,
            onQuestionBatch = { qs += it },
            onFlashcardBatch = { fcs += it }
        )
        val mod = out.modules.firstOrNull()
            ?: throw IllegalStateException("No questions or flashcards detected in $displayName")
        val type = if (qs.isNotEmpty()) "qbank" else "flashcards"
        val count = if (qs.isNotEmpty()) qs.size else fcs.size
        return ImportResult(mod.copy(itemCount = count, moduleType = type), qs, fcs)
    }

    internal fun decodeTextSmartPublic(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()) {
            return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        }
        val utf8 = String(bytes, Charsets.UTF_8)
        val badChars = utf8.take(4000).count { it == '\uFFFD' }
        return if (badChars > 12) String(bytes, Charset.forName("ISO-8859-1")) else utf8
    }

    fun importFromText(
        title: String,
        rawText: String,
        instituteOverride: String = "auto",
        subjectOverride: String = "auto",
        vaultOverride: String = "auto",
        imagesDir: File? = null,
        relativeImageMap: Map<String, String> = emptyMap()
    ): ImportResult {
        val cleanTitle = title.ifBlank { "Imported Study Module" }.substringBeforeLast(".")
        val moduleId = "mod_${UUID.randomUUID().toString().take(8)}"
        val lowerTitle = title.lowercase()
        val trimmed = stripZeroWidth(rawText).trim()

        // 0. Check for TESTS_LIST / QUIZ_DATA / QBANK_DATA / <iframe srcdoc="..."> streaming format inside HTML/JS text
        if (rawText.contains("TESTS_LIST", true) ||
            rawText.contains("QUIZ_DATA", true) ||
            rawText.contains("QBANK_DATA", true) ||
            rawText.contains("srcdoc=", true) ||
            rawText.contains("questions =", true) ||
            rawText.contains("questions=", true)
        ) {
            val collectedQs = mutableListOf<QuestionEntity>()
            val summary = StreamingHtmlParser.streamParseHtml(
                inputStream = ByteArrayInputStream(rawText.toByteArray(Charsets.UTF_8)),
                totalBytes = rawText.length.toLong(),
                filename = title.ifBlank { "study.html" },
                moduleId = moduleId,
                instituteOverride = instituteOverride,
                subjectOverride = subjectOverride,
                vaultOverride = vaultOverride,
                imagesDir = imagesDir,
                relativeImageMap = relativeImageMap,
                onChapterBatch = { collectedQs += it }
            )
            if (collectedQs.isNotEmpty()) {
                return ImportResult(
                    module = StudyModuleEntity(
                        id = moduleId,
                        title = cleanTitle,
                        institute = summary.primaryInstitute,
                        subjectId = summary.primarySubjectId,
                        vault = summary.primaryVault,
                        itemCount = collectedQs.size,
                        moduleType = "qbank"
                    ),
                    questions = collectedQs
                )
            }
        }

        // 1. JSON array/object (All QBank schemas, nested chapters, MedAtlas backups, Flashcards)
        if (trimmed.startsWith("[") || trimmed.startsWith("{")) {
            val inst = detectInstitute(title, trimmed.take(2000), instituteOverride)
            val subId = detectSubjectId(title, trimmed.take(2000), subjectOverride)
            val vault = detectVault(title, trimmed.take(1500), vaultOverride)
            val parsed = runCatching {
                StructuredParsers.parseJsonContent(trimmed, moduleId, cleanTitle, inst, subId, vault, imagesDir, relativeImageMap)
            }.getOrNull()
            if (parsed != null && (parsed.questions.isNotEmpty() || parsed.flashcards.isNotEmpty())) {
                return parsed
            }
        }

        // 2. HTML Document (Jsoup DOMParser + Embedded JS/JSON + Semantic QBank cards + Tables + Flat HTML)
        if (lowerTitle.endsWith(".html") || lowerTitle.endsWith(".htm") || HtmlQbankParser.looksLikeHtml(trimmed)) {
            val htmlParsed = runCatching {
                HtmlQbankParser.parseHtmlDocument(
                    rawHtml = rawText,
                    moduleId = moduleId,
                    title = cleanTitle,
                    instituteOverride = instituteOverride,
                    subjectOverride = subjectOverride,
                    vaultOverride = vaultOverride,
                    imagesDir = imagesDir,
                    relativeImageMap = relativeImageMap
                )
            }.getOrNull()
            if (htmlParsed != null && (htmlParsed.questions.isNotEmpty() || htmlParsed.flashcards.isNotEmpty())) {
                return htmlParsed
            }
        }

        val stripped = cleanAntiBotText(rawText)
        val inst = detectInstitute(title, stripped, instituteOverride)
        val subId = detectSubjectId(title, stripped, subjectOverride)
        val vault = detectVault(title, stripped, vaultOverride)

        // 3. TSV / Tab-separated (MCQs or Flashcards)
        val nonEmptyLines = trimmed.lines().filter { it.isNotBlank() && !it.trimStart().startsWith("#") }
        val tabLines = nonEmptyLines.count { it.contains('\t') }
        if (lowerTitle.endsWith(".tsv") || (tabLines >= 2 && tabLines >= nonEmptyLines.size / 2)) {
            val tsvParsed = StructuredParsers.parseDelimitedContent(trimmed, '\t', moduleId, cleanTitle, inst, subId, vault)
            if (tsvParsed != null && (tsvParsed.questions.isNotEmpty() || tsvParsed.flashcards.isNotEmpty())) {
                return tsvParsed
            }
        }

        // 4. CSV / Comma-separated (MCQs or Flashcards)
        val commaLines = nonEmptyLines.count { it.contains(',') }
        if (lowerTitle.endsWith(".csv") || (commaLines >= 3 && commaLines >= (nonEmptyLines.size * 3) / 4 && !stripped.contains("\nA)") && !stripped.contains("\nA."))) {
            val csvParsed = StructuredParsers.parseDelimitedContent(trimmed, ',', moduleId, cleanTitle, inst, subId, vault)
            if (csvParsed != null && (csvParsed.questions.isNotEmpty() || csvParsed.flashcards.isNotEmpty())) {
                return csvParsed
            }
        }

        // 5. Plaintext Heuristic MCQ Parser (Q1. ... A) ... B) ... Answer: ... Explanation: ...)
        val questions = StructuredParsers.parseHeuristicMcqs(stripped, moduleId, cleanTitle, inst, subId, vault)
        if (questions.isNotEmpty()) {
            return ImportResult(
                module = StudyModuleEntity(moduleId, cleanTitle, inst, subId, vault, questions.size, "qbank"),
                questions = questions
            )
        }

        // 6. Final Fallback: meaningful note paragraphs as Flashcards (plain text only, never raw HTML pages)
        if (!lowerTitle.endsWith(".html") && !lowerTitle.endsWith(".htm") && !HtmlQbankParser.looksLikeHtml(trimmed)) {
            val fallbackCards = stripped.split("\n\n")
                .map { it.trim() }
                .filter { it.length >= 25 }
                .take(80)
                .mapIndexed { idx, block ->
                    val firstLine = block.substringBefore('\n').take(180).trim()
                    val rest = block.substringAfter('\n', block).trim()
                    FlashcardEntity(
                        id = "${moduleId}_fc_$idx",
                        moduleId = moduleId,
                        deckName = cleanTitle,
                        subjectId = subId,
                        institute = inst,
                        front = firstLine,
                        back = rest.ifBlank { firstLine }
                    )
                }
            if (fallbackCards.isNotEmpty()) {
                return ImportResult(
                    module = StudyModuleEntity(moduleId, cleanTitle, inst, subId, vault, fallbackCards.size, "flashcards"),
                    flashcards = fallbackCards
                )
            }
        }
        return ImportResult(
            module = StudyModuleEntity(moduleId, cleanTitle, inst, subId, vault, 0, "qbank"),
            questions = emptyList(),
            flashcards = emptyList()
        )
    }

    // -------------------------------------------------------------------------
    // FSRS-INSPIRED 4-GRADE SCHEDULER (1=Again, 2=Hard, 3=Good, 4=Easy)
    // -------------------------------------------------------------------------
    fun scheduleFsrs(card: FlashcardEntity, grade: Int, nowMs: Long = System.currentTimeMillis()): FlashcardEntity {
        val currentStab = card.stabilityDays.coerceAtLeast(0.5)
        val (nextStab, nextDiff, nextDelayMs, nextState, lapsesDelta) = when (grade) {
            1 -> FsrsStep(0.5, (card.difficulty + 1.2).coerceAtMost(10.0), 60_000L, "learning", 1)
            2 -> FsrsStep((currentStab * 1.2).coerceAtLeast(0.5), (card.difficulty + 0.4).coerceAtMost(10.0), 10 * 60_000L, "learning", 0)
            3 -> {
                val days = if (card.reps == 0) 1.0 else (currentStab * 2.2).coerceAtMost(180.0)
                FsrsStep(days, (card.difficulty - 0.15).coerceAtLeast(1.0), (days * 86_400_000L).toLong(), "review", 0)
            }
            else -> {
                val days = if (card.reps == 0) 4.0 else (currentStab * 3.1).coerceAtMost(365.0)
                FsrsStep(days, (card.difficulty - 0.5).coerceAtLeast(1.0), (days * 86_400_000L).toLong(), "review", 0)
            }
        }
        return card.copy(
            state = nextState,
            stabilityDays = nextStab,
            difficulty = nextDiff,
            reps = card.reps + 1,
            lapses = card.lapses + lapsesDelta,
            dueAt = nowMs + nextDelayMs,
            lastReviewedAt = nowMs
        )
    }

    fun formatIntervalPreview(card: FlashcardEntity, grade: Int): String {
        val next = scheduleFsrs(card, grade, 0L)
        val mins = (next.dueAt / 60_000L).coerceAtLeast(1L)
        return when {
            mins < 60 -> "${mins}m"
            mins < 1440 -> "${mins / 60}h"
            else -> "${mins / 1440}d"
        }
    }

    private data class FsrsStep(
        val stab: Double,
        val diff: Double,
        val delayMs: Long,
        val state: String,
        val lapsesDelta: Int
    )

    // -------------------------------------------------------------------------
    // AES-256-GCM VAULT ENCRYPTION / DECRYPTION (PBKDF2WithHmacSHA256)
    // Supports v5 MEDATLAS_V5_AESGCM and legacy MedAtlas-AES256-Vault JSON
    // -------------------------------------------------------------------------
    fun encryptVault(backup: EncryptedVaultBackup, passphrase: String): String {
        require(passphrase.length >= 4) { "Passphrase must be at least 4 characters" }
        val plaintext = json.encodeToString(backup).toByteArray(Charsets.UTF_8)
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val key = deriveAesKey(passphrase, salt, 65536)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val ciphertext = cipher.doFinal(plaintext)
        val enc = Base64.getEncoder()
        return "MEDATLAS_V5_AESGCM:" +
            enc.encodeToString(salt) + ":" +
            enc.encodeToString(iv) + ":" +
            enc.encodeToString(ciphertext)
    }

    fun decryptVault(payload: String, passphrase: String): EncryptedVaultBackup {
        val trimmed = payload.trim()
        if (trimmed.startsWith("{")) {
            val root = runCatching { json.parseToJsonElement(trimmed) as? kotlinx.serialization.json.JsonObject }.getOrNull()
            val fmt = (root?.get("format") as? kotlinx.serialization.json.JsonPrimitive)?.content
            if (root != null && fmt == "MedAtlas-AES256-Vault") {
                val dec = Base64.getMimeDecoder()
                val salt = dec.decode((root["salt"] as kotlinx.serialization.json.JsonPrimitive).content)
                val iv = dec.decode((root["iv"] as kotlinx.serialization.json.JsonPrimitive).content)
                val ciphertext = dec.decode((root["data"] as kotlinx.serialization.json.JsonPrimitive).content)
                val key = deriveAesKey(passphrase, salt, 100000)
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
                val plaintext = cipher.doFinal(ciphertext)
                return json.decodeFromString(String(plaintext, Charsets.UTF_8))
            }
            return json.decodeFromString(trimmed)
        }
        val parts = trimmed.split(":")
        require(parts.size == 4 && parts[0] == "MEDATLAS_V5_AESGCM") { "Unrecognized MedAtlas vault file format" }
        val dec = Base64.getMimeDecoder()
        val salt = dec.decode(parts[1])
        val iv = dec.decode(parts[2])
        val ciphertext = dec.decode(parts[3])
        val key = deriveAesKey(passphrase, salt, 65536)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        val plaintext = cipher.doFinal(ciphertext)
        return json.decodeFromString(String(plaintext, Charsets.UTF_8))
    }

    private fun deriveAesKey(passphrase: String, salt: ByteArray, iterations: Int = 65536): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, iterations, 256)
        return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
    }
}

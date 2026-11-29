package com.medatlas.qbank.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.jsoup.parser.Parser
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.Charset
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.UUID
import java.util.zip.ZipFile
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
        // Strip comments, <script>, <style>, <noscript>, <svg>, and hidden anti-bot spans FIRST
        s = htmlCommentRegex.replace(s, "")
        s = scriptBlockRegex.replace(s, "")
        s = styleBlockRegex.replace(s, "")
        s = noscriptBlockRegex.replace(s, "")
        s = svgBlockRegex.replace(s, "")
        s = hiddenSpanRegex.replace(s, "")
        // Preserve semantic line breaks before stripping remaining tags
        s = s.replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</(?:p|div|li|tr|h[1-6]|blockquote|section|article)>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<hr\\s*/?>", RegexOption.IGNORE_CASE), "\n---\n")
        s = htmlTagRegex.replace(s, "")
        // Decode ALL HTML entities (&nbsp;, &mdash;, &#8217;, &alpha;, &mu;, etc.)
        s = Parser.unescapeEntities(s, false)
        s = s.replace('\u00A0', ' ')
        s = botWatermarkRegex.replace(s, "")
        s = soundTagRegex.replace(s, "")
        if (!preserveMarkers) {
            s = s.replace(Regex("\\[\\[(?:CORRECT_MARK|IMG:[^\\]]+)\\]\\]"), "")
        }
        s = s.replace("\r\n", "\n").replace('\r', '\n')
        s = s.replace(Regex("[ \\t]{2,}"), " ")
            .replace(Regex(" *\\n *"), "\n")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()
        return s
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
        }
        return urls.toList()
    }

    /**
     * Converts raw image sources (base64 data URIs, relative ZIP paths, or remote URLs)
     * into lightweight local `file://` URIs inside [imagesDir] (avoiding Room CursorWindow 2MB crashes
     * and enabling native Coil offline rendering).
     */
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
                    resolved += u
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
                    // Relative path inside a ZIP pack or HTML folder (e.g. "images/q12.png" or "./q12.png")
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
        return writeHashedImage(bytes, ext, imagesDir)
    }

    private fun writeHashedImage(bytes: ByteArray, ext: String, imagesDir: File): String? {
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
        if (override != "auto" && override.isNotBlank()) return override
        val cleanSample = if (sample.contains("<style", true) || sample.contains("<script", true)) {
            cleanAntiBotText(sample).take(1600)
        } else {
            sample.take(1600)
        }
        val hay = "$filename $cleanSample".lowercase().replace(Regex("[_\\-]+"), " ")
        return when {
            hay.contains("marrow") -> "Marrow"
            hay.contains("prepladder") || hay.contains("prep ladder") -> "PrepLadder"
            hay.contains("dams") || hay.contains("emedicoz") -> "DAMS"
            hay.contains("dbmci") || hay.contains("bhatia") || hay.contains("egurukul") || hay.contains("e gurukul") -> "DBMCI / Bhatia"
            hay.contains("cerebellum") -> "Cerebellum"
            hay.contains("btr") || hay.contains("zainab") -> "BTR"
            hay.contains("first aid") || hay.contains("usmle") -> "First Aid"
            hay.contains("uworld") || hay.contains("amboss") || hay.contains("doctutorials") -> "UWorld / Amboss"
            hay.contains(".apkg") || hay.contains("anki") -> "Anki"
            else -> "Custom"
        }
    }

    fun detectVault(filename: String, sample: String, override: String): String {
        if (override != "auto" && override.isNotBlank()) return override
        val cleanSample = if (sample.contains("<style", true) || sample.contains("<script", true)) {
            cleanAntiBotText(sample).take(1200)
        } else {
            sample.take(1200)
        }
        val hay = "$filename $cleanSample".lowercase().replace(Regex("[_\\-]+"), " ")
        return when {
            hay.contains("pyq") || hay.contains("inicet") || hay.contains("ini cet") ||
                hay.contains("neet pg 20") || hay.contains("neetpg 20") || hay.contains("aiims 20") ||
                hay.contains("fmge 20") || hay.contains("recall") || hay.contains("previous year") -> "pyq"
            hay.contains("grand test") || hay.contains("mock test") || hay.contains("mock exam") ||
                Regex("\\b(?:gt|swt|cbt)\\s*\\d*\\b").containsMatchIn(hay) -> "exam"
            else -> "qbank"
        }
    }

    fun detectSubjectId(filename: String, sample: String, override: String): String {
        if (override != "auto" && override.isNotBlank() && CurriculumCatalog.SUBJECT_BY_ID.containsKey(override)) {
            return override
        }
        val cleanSample = if (sample.contains("<style", true) || sample.contains("<script", true)) {
            cleanAntiBotText(sample).take(1600)
        } else {
            sample.take(1600)
        }
        // Check filename first (strongest signal), then sample text
        val fileHay = filename.lowercase().replace(Regex("[_\\-.]+"), " ")
        for ((alias, subId) in CurriculumCatalog.SUBJECT_ALIASES) {
            if (Regex("\\b${Regex.escape(alias)}\\b").containsMatchIn(fileHay)) {
                return subId
            }
        }
        val sampleHay = cleanSample.lowercase().replace(Regex("[_\\-]+"), " ")
        for ((alias, subId) in CurriculumCatalog.SUBJECT_ALIASES) {
            if (alias.length >= 4 && Regex("\\b${Regex.escape(alias)}\\b").containsMatchIn(sampleHay)) {
                return subId
            }
        }
        return "medicine"
    }

    fun extractBuzzwords(text: String): List<String> {
        val lower = text.lowercase()
        val matched = mutableListOf<String>()
        for (concept in CurriculumCatalog.CLINICAL_CONCEPTS) {
            if (lower.contains(concept.label.lowercase()) || lower.contains(concept.key.replace("_", " "))) {
                matched += concept.key
            }
        }
        return matched.distinct().take(8)
    }

    /**
     * Single-result entrypoint preserved for compatibility.
     */
    fun importFromUri(
        context: Context,
        uri: Uri,
        displayName: String,
        instituteOverride: String,
        subjectOverride: String,
        vaultOverride: String
    ): ImportResult {
        val all = importUriMulti(context, uri, displayName, instituteOverride, subjectOverride, vaultOverride)
        if (all.isEmpty()) {
            throw IllegalStateException("No questions or flashcards detected in $displayName")
        }
        if (all.size == 1) return all.first()
        val first = all.first().module
        val mergedQs = all.flatMap { it.questions }
        val mergedFcs = all.flatMap { it.flashcards }
        val type = if (mergedQs.isNotEmpty()) "qbank" else "flashcards"
        val count = if (mergedQs.isNotEmpty()) mergedQs.size else mergedFcs.size
        return ImportResult(
            module = first.copy(itemCount = count, moduleType = type),
            questions = mergedQs,
            flashcards = mergedFcs
        )
    }

    /**
     * Full multi-result URI importer supporting `.html`, `.htm`, `.json`, `.apkg`, `.zip` (multi-file packs
     * with embedded images), `.csv`, `.tsv`, and `.txt` — with ZIP magic-byte detection & UTF-8 BOM handling.
     */
    fun importUriMulti(
        context: Context,
        uri: Uri,
        displayName: String,
        instituteOverride: String,
        subjectOverride: String,
        vaultOverride: String
    ): List<ImportResult> {
        val imagesDir = OfflineMediaManager(context).getImagesDir()
        val lowerName = displayName.lowercase()

        val rawStream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Unable to open file \"$displayName\"")

        val buffered = BufferedInputStream(rawStream, 16 * 1024)
        buffered.mark(8)
        val header = ByteArray(4)
        val read = buffered.read(header)
        buffered.reset()

        val isZipMagic = read >= 4 &&
            header[0] == 0x50.toByte() && header[1] == 0x4B.toByte() &&
            (header[2] == 0x03.toByte() || header[2] == 0x05.toByte() || header[2] == 0x07.toByte())

        if (isZipMagic || lowerName.endsWith(".apkg") || lowerName.endsWith(".zip")) {
            buffered.use { stream ->
                return importZipOrApkgStream(
                    context = context,
                    stream = stream,
                    displayName = displayName,
                    instituteOverride = instituteOverride,
                    subjectOverride = subjectOverride,
                    vaultOverride = vaultOverride,
                    imagesDir = imagesDir
                )
            }
        }

        val bytes = buffered.use { it.readBytes() }
        val text = decodeTextSmart(bytes)
        if (text.isBlank()) {
            throw IllegalStateException("File \"$displayName\" is empty")
        }
        val res = importFromText(
            title = displayName,
            rawText = text,
            instituteOverride = instituteOverride,
            subjectOverride = subjectOverride,
            vaultOverride = vaultOverride,
            imagesDir = imagesDir
        )
        return if (res.questions.isEmpty() && res.flashcards.isEmpty()) emptyList() else listOf(res)
    }

    private fun decodeTextSmart(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        // Strip UTF-8 BOM
        if (bytes.size >= 3 && bytes[0] == 0xEF.toByte() && bytes[1] == 0xBB.toByte() && bytes[2] == 0xBF.toByte()) {
            return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        }
        // UTF-16 LE / BE BOM
        if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16LE)
        }
        if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
            return String(bytes, 2, bytes.size - 2, Charsets.UTF_16BE)
        }
        val utf8 = String(bytes, Charsets.UTF_8)
        // If decoded UTF-8 contains lots of replacement chars, fall back to Windows-1252 / ISO-8859-1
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

        // Clean text for auto-detection & plaintext / delimited formats
        val stripped = cleanAntiBotText(rawText)
        val inst = detectInstitute(title, stripped, instituteOverride)
        val subId = detectSubjectId(title, stripped, subjectOverride)
        val vault = detectVault(title, stripped, vaultOverride)

        // 3. TSV / Tab-separated (MCQs or Flashcards)
        val nonEmptyLines = trimmed.lines().filter { it.isNotBlank() }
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

        // 6. Final Fallback: save meaningful note paragraphs as Flashcards (never CSS/garbage)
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
        return ImportResult(
            module = StudyModuleEntity(moduleId, cleanTitle, inst, subId, vault, fallbackCards.size, "flashcards"),
            flashcards = fallbackCards
        )
    }

    // -------------------------------------------------------------------------
    // ZIP ARCHIVE & ANKI .APKG IMPORTER
    // -------------------------------------------------------------------------
    private fun importZipOrApkgStream(
        context: Context,
        stream: BufferedInputStream,
        displayName: String,
        instituteOverride: String,
        subjectOverride: String,
        vaultOverride: String,
        imagesDir: File
    ): List<ImportResult> {
        val tempZip = File(context.cacheDir, "medatlas_zip_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.zip")
        try {
            FileOutputStream(tempZip).use { out -> stream.copyTo(out) }
            ZipFile(tempZip).use { zip ->
                val entries = zip.entries().toList().filter { e ->
                    !e.isDirectory &&
                        !e.name.contains("..") &&
                        !e.name.startsWith("/") &&
                        !e.name.startsWith("__MACOSX/") &&
                        !e.name.substringAfterLast('/').startsWith("._")
                }

                // Detect whether this ZIP is an Anki .apkg package
                val anki21 = entries.firstOrNull { it.name.substringAfterLast('/').equals("collection.anki21", true) }
                val anki2 = entries.firstOrNull { it.name.substringAfterLast('/').equals("collection.anki2", true) }
                val anki21b = entries.firstOrNull { it.name.substringAfterLast('/').equals("collection.anki21b", true) }

                if (anki21 != null || anki2 != null || anki21b != null) {
                    val apkgRes = parseAnkiZip(
                        context = context,
                        zip = zip,
                        entries = entries,
                        anki21Entry = anki21,
                        anki2Entry = anki2,
                        hasAnki21b = anki21b != null,
                        displayName = displayName,
                        instituteOverride = instituteOverride,
                        subjectOverride = subjectOverride,
                        imagesDir = imagesDir
                    )
                    return if (apkgRes.flashcards.isNotEmpty()) listOf(apkgRes) else emptyList()
                }

                // Otherwise, treat as a QBank / Study Pack .zip archive!
                // Step 1: Extract embedded images so relative <img src="images/q1.png"> links work offline
                val imageExts = setOf("png", "jpg", "jpeg", "webp", "gif")
                val relativeImageMap = HashMap<String, String>()
                for (e in entries) {
                    val ext = e.name.substringAfterLast('.', "").lowercase()
                    if (ext in imageExts && e.size in 32..12_000_000) {
                        val bytes = zip.getInputStream(e).use { it.readBytes() }
                        val uriStr = writeHashedImage(bytes, if (ext == "jpeg") "jpg" else ext, imagesDir)
                        if (uriStr != null) {
                            val normPath = e.name.removePrefix("./").removePrefix("/").lowercase()
                            relativeImageMap[normPath] = uriStr
                            relativeImageMap[normPath.substringAfterLast('/')] = uriStr
                        }
                    }
                }

                // Step 2: Parse every supported document file inside the ZIP archive
                val docExts = setOf("html", "htm", "json", "tsv", "csv", "txt")
                val results = mutableListOf<ImportResult>()
                val zipBase = displayName.substringBeforeLast(".")

                for (e in entries) {
                    val ext = e.name.substringAfterLast('.', "").lowercase()
                    if (ext !in docExts) continue
                    val entryBytes = zip.getInputStream(e).use { it.readBytes() }
                    val text = decodeTextSmart(entryBytes)
                    if (text.isBlank()) continue

                    val entryName = e.name.substringAfterLast('/')
                    val entryTitle = entryName.ifBlank { zipBase }
                    // Inherit zip filename cues for institute/subject if overrides are "auto"
                    val effInst = if (instituteOverride == "auto") {
                        val fromZip = detectInstitute(zipBase, "", "auto")
                        if (fromZip != "Custom") fromZip else "auto"
                    } else instituteOverride

                    val res = runCatching {
                        importFromText(
                            title = entryTitle,
                            rawText = text,
                            instituteOverride = effInst,
                            subjectOverride = subjectOverride,
                            vaultOverride = vaultOverride,
                            imagesDir = imagesDir,
                            relativeImageMap = relativeImageMap
                        )
                    }.getOrNull()

                    if (res != null && (res.questions.isNotEmpty() || res.flashcards.isNotEmpty())) {
                        results += res
                    }
                }

                if (results.isEmpty()) {
                    throw IllegalStateException("No readable HTML, JSON, CSV, TSV, or TXT study files found inside \"$displayName\"")
                }
                return results
            }
        } finally {
            tempZip.delete()
        }
    }

    private fun parseAnkiZip(
        context: Context,
        zip: ZipFile,
        entries: List<java.util.zip.ZipEntry>,
        anki21Entry: java.util.zip.ZipEntry?,
        anki2Entry: java.util.zip.ZipEntry?,
        hasAnki21b: Boolean,
        displayName: String,
        instituteOverride: String,
        subjectOverride: String,
        imagesDir: File
    ): ImportResult {
        val dbEntry = anki21Entry ?: anki2Entry
            ?: throw IllegalStateException("This .apkg uses Anki 23.10+ zstd format (.anki21b). Re-export in Anki with 'Support older Anki versions' enabled.")

        val fallbackDeckName = displayName.substringBeforeLast(".").ifBlank { "Anki Deck" }
        val moduleId = "apkg_${UUID.randomUUID().toString().take(8)}"
        val inst = if (instituteOverride == "auto") "Anki" else instituteOverride
        val defaultSubId = detectSubjectId(fallbackDeckName, "", subjectOverride)

        // Extract Anki media mapping ("0": "ecg.jpg") to offline cache if small enough
        val mediaEntry = entries.firstOrNull { it.name.substringAfterLast('/').equals("media", true) }
        val mediaMap = HashMap<String, String>()
        if (mediaEntry != null) {
            runCatching {
                val mediaJsonStr = zip.getInputStream(mediaEntry).bufferedReader(Charsets.UTF_8).use { it.readText() }
                if (mediaJsonStr.trim().startsWith("{")) {
                    val obj = json.parseToJsonElement(mediaJsonStr).jsonObject
                    val entryByName = entries.associateBy { it.name.substringAfterLast('/') }
                    var extractedCount = 0
                    for ((numKey, filenameEl) in obj) {
                        if (extractedCount >= 400) break
                        val fname = filenameEl.jsonPrimitive.contentOrNull ?: continue
                        val ext = fname.substringAfterLast('.', "").lowercase()
                        if (ext !in setOf("png", "jpg", "jpeg", "webp", "gif")) continue
                        val zipEntry = entryByName[numKey] ?: continue
                        if (zipEntry.size > 4_000_000) continue
                        val bytes = zip.getInputStream(zipEntry).use { it.readBytes() }
                        val saved = writeHashedImage(bytes, if (ext == "jpeg") "jpg" else ext, imagesDir)
                        if (saved != null) {
                            mediaMap[fname.lowercase()] = saved
                            extractedCount++
                        }
                    }
                }
            }
        }

        val tempDb = File(context.cacheDir, "medatlas_anki_${System.currentTimeMillis()}.sqlite")
        try {
            zip.getInputStream(dbEntry).use { input ->
                FileOutputStream(tempDb).use { out -> input.copyTo(out) }
            }

            val cards = mutableListOf<FlashcardEntity>()
            val db = SQLiteDatabase.openDatabase(tempDb.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
            db.use { sqlite ->
                // 1. Read real deck names from `col.decks` JSON (Anki2/Anki21) or `decks` table
                val deckNames = HashMap<Long, String>()
                runCatching {
                    sqlite.rawQuery("SELECT decks FROM col LIMIT 1", null).use { c ->
                        if (c.moveToFirst()) {
                            val decksJson = c.getString(0) ?: ""
                            if (decksJson.trim().startsWith("{")) {
                                val rootObj = json.parseToJsonElement(decksJson).jsonObject
                                for ((didStr, deckEl) in rootObj) {
                                    val did = didStr.toLongOrNull() ?: continue
                                    val dObj = deckEl as? JsonObject ?: continue
                                    val name = dObj["name"]?.jsonPrimitive?.contentOrNull?.trim()
                                    if (!name.isNullOrBlank() && !name.equals("Default", true)) {
                                        deckNames[did] = name
                                    }
                                }
                            }
                        }
                    }
                }
                if (deckNames.isEmpty()) {
                    runCatching {
                        sqlite.rawQuery("SELECT id, name FROM decks", null).use { c ->
                            while (c.moveToNext()) {
                                val did = c.getLong(0)
                                val name = c.getString(1)?.replace('\u001f', ':')?.trim()
                                if (!name.isNullOrBlank() && !name.equals("Default", true)) {
                                    deckNames[did] = name
                                }
                            }
                        }
                    }
                }

                // 2. Read notes joined with cards so each note gets its true sub-deck name
                val query = """
                    SELECT n.id, n.flds, COALESCE(MIN(c.did), 1)
                    FROM notes n
                    LEFT JOIN cards c ON c.nid = n.id
                    GROUP BY n.id
                    LIMIT 30000
                """.trimIndent()

                var sawAnki21bStub = false
                sqlite.rawQuery(query, null).use { cursor ->
                    var count = 0
                    while (cursor.moveToNext()) {
                        val flds = cursor.getString(1) ?: continue
                        val did = cursor.getLong(2)
                        val parts = flds.split('\u001f')
                        val front = cleanAntiBotText(parts.getOrNull(0))
                        val back = cleanAntiBotText(parts.drop(1).filter { it.isNotBlank() }.joinToString("\n\n"))

                        if (front.contains("Please update to the latest Anki version", ignoreCase = true)) {
                            sawAnki21bStub = true
                            continue
                        }
                        if (front.isBlank()) continue

                        val resolvedDeck = deckNames[did]?.ifBlank { fallbackDeckName } ?: fallbackDeckName
                        val cardSub = detectSubjectId(resolvedDeck, front.take(200), subjectOverride.ifBlank { defaultSubId })
                        count++
                        cards += FlashcardEntity(
                            id = "${moduleId}_c_$count",
                            moduleId = moduleId,
                            deckName = resolvedDeck,
                            subjectId = cardSub,
                            institute = inst,
                            front = front,
                            back = back.ifBlank { front }
                        )
                    }
                }

                if (cards.isEmpty() && (hasAnki21b || sawAnki21bStub)) {
                    throw IllegalStateException(
                        "This .apkg uses Anki 23.10+ zstd format (.anki21b). Re-export in Anki with 'Support older Anki versions' checked."
                    )
                }
            }

            return ImportResult(
                module = StudyModuleEntity(moduleId, fallbackDeckName, inst, defaultSubId, "qbank", cards.size, "flashcards"),
                flashcards = cards
            )
        } finally {
            tempDb.delete()
        }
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
    // -------------------------------------------------------------------------
    fun encryptVault(backup: EncryptedVaultBackup, passphrase: String): String {
        require(passphrase.length >= 4) { "Passphrase must be at least 4 characters" }
        val plaintext = json.encodeToString(backup).toByteArray(Charsets.UTF_8)
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val key = deriveAesKey(passphrase, salt)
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
            return json.decodeFromString(trimmed)
        }
        val parts = trimmed.split(":")
        require(parts.size == 4 && parts[0] == "MEDATLAS_V5_AESGCM") { "Unrecognized MedAtlas vault file format" }
        val dec = Base64.getMimeDecoder()
        val salt = dec.decode(parts[1])
        val iv = dec.decode(parts[2])
        val ciphertext = dec.decode(parts[3])
        val key = deriveAesKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        val plaintext = cipher.doFinal(ciphertext)
        return json.decodeFromString(String(plaintext, Charsets.UTF_8))
    }

    private fun deriveAesKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, 65536, 256)
        return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
    }
}

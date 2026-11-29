package com.medatlas.qbank.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import android.util.Base64
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.io.FileOutputStream
import java.security.SecureRandom
import java.util.UUID
import java.util.zip.ZipInputStream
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
    private val hiddenSpanRegex = Regex(
        "<span[^>]*style\\s*=\\s*[\"'][^\"']*(?:display\\s*:\\s*none|font-size\\s*:\\s*0|opacity\\s*:\\s*0|visibility\\s*:\\s*hidden)[^\"']*[\"'][^>]*>[\\s\\S]*?</span>",
        RegexOption.IGNORE_CASE
    )
    private val botWatermarkRegex = Regex(
        "(?:join\\s+|shared\\s+(?:by|via)\\s+|downloaded\\s+from\\s+|telegram\\s*:?\\s*)?@[a-z0-9_]{3,}(?:bot|pg|neet|inicet|med|marrow|prep|dams|btr)[a-z0-9_]*\\b|(?:https?://)?t\\.me/[a-z0-9_/+-]+",
        RegexOption.IGNORE_CASE
    )
    private val soundTagRegex = Regex("\\[sound:[^\\]]+\\]", RegexOption.IGNORE_CASE)
    private val htmlTagRegex = Regex("<[^>]+>")
    private val imgSrcRegex = Regex("<img[^>]+src\\s*=\\s*(?:\"([^\"]+)\"|'([^']+)'|([^\\s>]+))", RegexOption.IGNORE_CASE)

    fun cleanAntiBotText(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        var s = hiddenSpanRegex.replace(raw, "")
        s = zeroWidthRegex.replace(s, "")
        s = s.replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</p>|</div>|</li>", RegexOption.IGNORE_CASE), "\n")
        s = htmlTagRegex.replace(s, "")
        s = s.replace("&nbsp;", " ", ignoreCase = true)
            .replace("&amp;", "&", ignoreCase = true)
            .replace("&lt;", "<", ignoreCase = true)
            .replace("&gt;", ">", ignoreCase = true)
            .replace("&quot;", "\"", ignoreCase = true)
            .replace("&#39;", "'", ignoreCase = true)
        s = botWatermarkRegex.replace(s, "")
        s = soundTagRegex.replace(s, "")
        s = s.replace(Regex("[ \\t]{2,}"), " ")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()
        return s
    }

    fun extractImageUrls(vararg htmlSources: String?): List<String> {
        val urls = LinkedHashSet<String>()
        for (src in htmlSources) {
            if (src.isNullOrBlank()) continue
            val cleaned = zeroWidthRegex.replace(src, "")
            for (m in imgSrcRegex.findAll(cleaned)) {
                val u = (m.groupValues[1].ifBlank { m.groupValues[2].ifBlank { m.groupValues[3] } }).trim()
                val fixed = if (u.startsWith("//")) "https:$u" else u
                if (fixed.startsWith("http://", true) || fixed.startsWith("https://", true) || fixed.startsWith("data:image/", true)) {
                    urls += fixed
                }
            }
        }
        return urls.toList()
    }

    fun detectInstitute(filename: String, sample: String, override: String): String {
        if (override != "auto" && override.isNotBlank()) return override
        val hay = "$filename ${sample.take(800)}".lowercase().replace(Regex("[_-]+"), " ")
        return when {
            hay.contains("marrow") -> "Marrow"
            hay.contains("prepladder") || hay.contains("prep ladder") -> "PrepLadder"
            hay.contains("dams") -> "DAMS"
            hay.contains("dbmci") || hay.contains("bhatia") -> "DBMCI / Bhatia"
            hay.contains("cerebellum") -> "Cerebellum"
            hay.contains("btr") -> "BTR"
            hay.contains("first aid") || hay.contains("usmle") -> "First Aid"
            hay.contains("uworld") || hay.contains("amboss") -> "UWorld / Amboss"
            hay.contains(".apkg") || hay.contains("anki") -> "Anki"
            else -> "Custom"
        }
    }

    fun detectVault(filename: String, sample: String, override: String): String {
        if (override != "auto" && override.isNotBlank()) return override
        val hay = "$filename ${sample.take(600)}".lowercase()
        return when {
            hay.contains("pyq") || hay.contains("inicet") || hay.contains("ini-cet") || hay.contains("neet pg 20") -> "pyq"
            hay.contains("grand test") || hay.contains("gt ") || hay.contains("swt") || hay.contains("mock") -> "exam"
            else -> "qbank"
        }
    }

    fun detectSubjectId(filename: String, sample: String, override: String): String {
        if (override != "auto" && override.isNotBlank() && CurriculumCatalog.SUBJECT_BY_ID.containsKey(override)) {
            return override
        }
        val hay = "$filename ${sample.take(800)}".lowercase()
        for ((alias, subId) in CurriculumCatalog.SUBJECT_ALIASES) {
            if (Regex("\\b${Regex.escape(alias)}\\b").containsMatchIn(hay)) {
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

    fun importFromUri(
        context: Context,
        uri: Uri,
        displayName: String,
        instituteOverride: String,
        subjectOverride: String,
        vaultOverride: String
    ): ImportResult {
        val lowerName = displayName.lowercase()
        if (lowerName.endsWith(".apkg") || lowerName.endsWith(".zip")) {
            return importApkgUri(context, uri, displayName, instituteOverride, subjectOverride)
        }
        val text = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            ?: throw IllegalStateException("Unable to read file")
        return importFromText(displayName, text, instituteOverride, subjectOverride, vaultOverride)
    }

    fun importFromText(
        title: String,
        rawText: String,
        instituteOverride: String = "auto",
        subjectOverride: String = "auto",
        vaultOverride: String = "auto"
    ): ImportResult {
        val cleanTitle = title.ifBlank { "Imported Study Module" }.substringBeforeLast(".")
        val moduleId = "mod_${UUID.randomUUID().toString().take(8)}"
        val inst = detectInstitute(title, rawText, instituteOverride)
        val subId = detectSubjectId(title, rawText, subjectOverride)
        val vault = detectVault(title, rawText, vaultOverride)
        val trimmed = rawText.trim()

        // 1. JSON array/object (Questions or Flashcards)
        if (trimmed.startsWith("[") || trimmed.startsWith("{")) {
            val parsed = runCatching { parseJsonContent(trimmed, moduleId, cleanTitle, inst, subId, vault) }.getOrNull()
            if (parsed != null && (parsed.questions.isNotEmpty() || parsed.flashcards.isNotEmpty())) {
                return parsed
            }
        }

        // 2. HTML with embedded JSON QBank data (common Marrow / PrepLadder / DAMS exports)
        val embeddedJsonMatch = Regex("(?:const|let|var)\\s+(?:questions|mcqs|qbank|data|DATA)\\s*=\\s*(\\[[\\s\\S]*?\\]);", RegexOption.IGNORE_CASE).find(rawText)
        if (embeddedJsonMatch != null) {
            val parsed = runCatching {
                parseJsonContent(embeddedJsonMatch.groupValues[1], moduleId, cleanTitle, inst, subId, vault)
            }.getOrNull()
            if (parsed != null && parsed.questions.isNotEmpty()) return parsed
        }

        // 3. TSV / Tab-separated Flashcards
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val tabLines = lines.filter { it.contains('\t') }
        if (tabLines.size >= 2 && tabLines.size >= lines.size / 2) {
            val cards = tabLines.mapIndexedNotNull { idx, line ->
                val parts = line.split('\t')
                if (parts.size < 2) null
                else FlashcardEntity(
                    id = "${moduleId}_fc_$idx",
                    moduleId = moduleId,
                    deckName = cleanTitle,
                    subjectId = subId,
                    institute = inst,
                    front = cleanAntiBotText(parts[0]),
                    back = cleanAntiBotText(parts.drop(1).joinToString("\n"))
                )
            }.filter { it.front.isNotBlank() }
            if (cards.isNotEmpty()) {
                return ImportResult(
                    module = StudyModuleEntity(moduleId, cleanTitle, inst, subId, vault, cards.size, "flashcards"),
                    flashcards = cards
                )
            }
        }

        // 4. Plaintext / HTML QBank heuristic parser (Q1. ... A) ... B) ... Answer: ...)
        val stripped = cleanAntiBotText(rawText)
        val imgs = extractImageUrls(rawText)
        val questions = parseHeuristicMcqs(stripped, moduleId, cleanTitle, inst, subId, vault, imgs)
        if (questions.isNotEmpty()) {
            return ImportResult(
                module = StudyModuleEntity(moduleId, cleanTitle, inst, subId, vault, questions.size, "qbank"),
                questions = questions
            )
        }

        // Fallback: save paragraphs as Flashcards if non-empty
        val fallbackCards = stripped.split("\n\n").filter { it.length > 20 }.take(60).mapIndexed { idx, block ->
            val firstLine = block.substringBefore('\n').take(160)
            val rest = block.substringAfter('\n', block)
            FlashcardEntity(
                id = "${moduleId}_fc_$idx",
                moduleId = moduleId,
                deckName = cleanTitle,
                subjectId = subId,
                institute = inst,
                front = firstLine,
                back = rest
            )
        }
        return ImportResult(
            module = StudyModuleEntity(moduleId, cleanTitle, inst, subId, vault, fallbackCards.size, "flashcards"),
            flashcards = fallbackCards
        )
    }

    private fun parseJsonContent(
        rawJson: String,
        moduleId: String,
        title: String,
        inst: String,
        subId: String,
        vault: String
    ): ImportResult {
        val root = json.parseToJsonElement(rawJson)
        val arr: JsonArray = when (root) {
            is JsonArray -> root
            is JsonObject -> {
                (root["questions"] ?: root["mcqs"] ?: root["cards"] ?: root["items"])?.jsonArray ?: JsonArray(emptyList())
            }
            else -> JsonArray(emptyList())
        }
        val questions = mutableListOf<QuestionEntity>()
        val cards = mutableListOf<FlashcardEntity>()
        val chapterId = "${moduleId}_ch_1"

        arr.forEachIndexed { idx, el ->
            val obj = el as? JsonObject ?: return@forEachIndexed
            val front = obj.str("front", "question_front", "cloze")
            val back = obj.str("back", "extra")
            val optsEl = obj["options"] ?: obj["choices"]

            if (optsEl != null) {
                val stemRaw = obj.str("stem", "question", "q", "text", "title")
                val expRaw = obj.str("explanation", "exp", "rationale", "solution", "ans_desc")
                val pearlRaw = obj.str("pearl", "clinicalPearl", "high_yield", "key_point")
                val chTitle = obj.str("chapter", "chapterTitle", "topic").ifBlank { title }
                val qSubId = detectSubjectId(chTitle, stemRaw, obj.str("subject", "subjectId").ifBlank { subId })
                val options = extractOptions(optsEl)
                val correctIdx = parseCorrectIndex(obj, options.size)
                val stemClean = cleanAntiBotText(stemRaw)
                val expClean = cleanAntiBotText(expRaw)
                val imgs = extractImageUrls(stemRaw, expRaw, obj.str("image", "img", "imageUrl"))
                if (stemClean.isNotBlank() && options.size >= 2) {
                    val buzz = extractBuzzwords("$stemClean $expClean")
                    questions += QuestionEntity(
                        id = "${moduleId}_q_${idx + 1}",
                        moduleId = moduleId,
                        chapterId = "${moduleId}_${chTitle.hashCode()}",
                        chapterTitle = chTitle,
                        subjectId = qSubId,
                        institute = inst,
                        vault = vault,
                        questionNumber = idx + 1,
                        stem = stemClean,
                        optionsJson = json.encodeToString(options),
                        correctIndex = correctIdx,
                        explanation = expClean,
                        clinicalPearl = cleanAntiBotText(pearlRaw),
                        imageUrlsJson = json.encodeToString(imgs),
                        buzzwordsCsv = buzz.joinToString(",")
                    )
                }
            } else if (front.isNotBlank()) {
                cards += FlashcardEntity(
                    id = "${moduleId}_fc_${idx + 1}",
                    moduleId = moduleId,
                    deckName = obj.str("deck", "deckName").ifBlank { title },
                    subjectId = detectSubjectId(title, front, obj.str("subjectId", "subject").ifBlank { subId }),
                    institute = inst,
                    front = cleanAntiBotText(front),
                    back = cleanAntiBotText(back)
                )
            }
        }

        return if (questions.isNotEmpty()) {
            ImportResult(
                module = StudyModuleEntity(moduleId, title, inst, subId, vault, questions.size, "qbank"),
                questions = questions
            )
        } else {
            ImportResult(
                module = StudyModuleEntity(moduleId, title, inst, subId, vault, cards.size, "flashcards"),
                flashcards = cards
            )
        }
    }

    private fun extractOptions(el: JsonElement): List<String> {
        return when (el) {
            is JsonArray -> el.mapNotNull { item ->
                when (item) {
                    is JsonObject -> cleanAntiBotText(item.str("text", "label", "option", "value"))
                    else -> cleanAntiBotText(item.jsonPrimitive.contentOrNull)
                }.takeIf { it.isNotBlank() }
            }
            is JsonObject -> el.entries.sortedBy { it.key }.map { cleanAntiBotText(it.value.jsonPrimitive.contentOrNull) }
            else -> emptyList()
        }
    }

    private fun parseCorrectIndex(obj: JsonObject, optCount: Int): Int {
        val raw = obj["correctIndex"] ?: obj["correct"] ?: obj["answer"] ?: obj["ans"]
        val prim = raw?.jsonPrimitive ?: return 0
        prim.intOrNull?.let { n ->
            return when {
                n in 0 until optCount -> n
                n in 1..optCount -> n - 1
                else -> 0
            }
        }
        val letter = prim.contentOrNull?.trim()?.uppercase()?.firstOrNull() ?: return 0
        val idx = letter - 'A'
        return if (idx in 0 until optCount) idx else 0
    }

    private fun JsonObject.str(vararg keys: String): String {
        for (k in keys) {
            val v = this[k]?.jsonPrimitive?.contentOrNull
            if (!v.isNullOrBlank()) return v
        }
        return ""
    }

    private fun parseHeuristicMcqs(
        text: String,
        moduleId: String,
        title: String,
        inst: String,
        subId: String,
        vault: String,
        allImages: List<String>
    ): List<QuestionEntity> {
        val blocks = text.split(Regex("(?=^|\\n)(?:Q\\.?\\s*\\d+[.):]|\\d+[.)]\\s+)", RegexOption.MULTILINE))
            .map { it.trim() }
            .filter { it.length > 25 }
        val result = mutableListOf<QuestionEntity>()
        val chapterId = "${moduleId}_ch_main"
        val optRegex = Regex("(?m)^(?:\\(?([A-Ea-e])[).:]\\s+)(.+)$")
        val ansRegex = Regex("(?:Correct\\s*Answer|Answer|Ans)\\s*[:\\-]\\s*\\(?([A-Ea-e])\\)?", RegexOption.IGNORE_CASE)

        blocks.forEachIndexed { idx, blk ->
            val optMatches = optRegex.findAll(blk).toList()
            if (optMatches.size >= 2) {
                val firstOptStart = optMatches.first().range.first
                val stem = blk.substring(0, firstOptStart).replace(Regex("^(?:Q\\.?\\s*\\d+[.):]|\\d+[.)])\\s*"), "").trim()
                val options = optMatches.take(5).map { it.groupValues[2].trim() }
                val afterLastOpt = blk.substring(optMatches.last().range.last + 1).trim()
                val ansMatch = ansRegex.find(blk)
                val correctIdx = ansMatch?.groupValues?.get(1)?.uppercase()?.firstOrNull()?.let { it - 'A' }?.coerceIn(0, options.lastIndex) ?: 0
                val explanation = ansRegex.replace(afterLastOpt, "").replace(Regex("^Explanation\\s*[:\\-]\\s*", RegexOption.IGNORE_CASE), "").trim()
                if (stem.length >= 10) {
                    val buzz = extractBuzzwords("$stem $explanation")
                    result += QuestionEntity(
                        id = "${moduleId}_q_${result.size + 1}",
                        moduleId = moduleId,
                        chapterId = chapterId,
                        chapterTitle = title,
                        subjectId = subId,
                        institute = inst,
                        vault = vault,
                        questionNumber = result.size + 1,
                        stem = stem,
                        optionsJson = json.encodeToString(options),
                        correctIndex = correctIdx,
                        explanation = explanation.ifBlank { "Correct option: ${'A' + correctIdx}. ${options[correctIdx]}" },
                        imageUrlsJson = if (idx == 0 && allImages.isNotEmpty()) json.encodeToString(allImages.take(3)) else "[]",
                        buzzwordsCsv = buzz.joinToString(",")
                    )
                }
            }
        }
        return result
    }

    private fun importApkgUri(
        context: Context,
        uri: Uri,
        displayName: String,
        instituteOverride: String,
        subjectOverride: String
    ): ImportResult {
        val deckName = displayName.substringBeforeLast(".").ifBlank { "Anki Deck" }
        val moduleId = "apkg_${UUID.randomUUID().toString().take(8)}"
        val inst = if (instituteOverride == "auto") "Anki" else instituteOverride
        val subId = detectSubjectId(deckName, "", subjectOverride)

        val tempDb = File(context.cacheDir, "medatlas_import_${System.currentTimeMillis()}.sqlite")
        var extracted = false
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(input).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        val name = entry.name.lowercase()
                        if (name == "collection.anki21" || name == "collection.anki2") {
                            FileOutputStream(tempDb).use { out -> zis.copyTo(out) }
                            extracted = true
                            if (name == "collection.anki21") break
                        }
                        entry = zis.nextEntry
                    }
                }
            }
            if (!extracted || !tempDb.exists()) {
                throw IllegalStateException("No Anki SQLite collection found inside .apkg")
            }

            val cards = mutableListOf<FlashcardEntity>()
            val db = SQLiteDatabase.openDatabase(tempDb.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
            db.use { sqlite ->
                sqlite.rawQuery("SELECT id, flds FROM notes LIMIT 25000", null).use { cursor ->
                    var count = 0
                    while (cursor.moveToNext()) {
                        val flds = cursor.getString(1) ?: continue
                        val parts = flds.split('\u001f')
                        val front = cleanAntiBotText(parts.getOrNull(0))
                        val back = cleanAntiBotText(parts.drop(1).filter { it.isNotBlank() }.joinToString("\n\n"))
                        if (front.isNotBlank()) {
                            count++
                            cards += FlashcardEntity(
                                id = "${moduleId}_c_$count",
                                moduleId = moduleId,
                                deckName = deckName,
                                subjectId = subId,
                                institute = inst,
                                front = front,
                                back = back.ifBlank { front }
                            )
                        }
                    }
                }
            }
            return ImportResult(
                module = StudyModuleEntity(moduleId, deckName, inst, subId, "qbank", cards.size, "flashcards"),
                flashcards = cards
            )
        } finally {
            tempDb.delete()
        }
    }

    // FSRS-inspired 4-grade scheduler (1=Again, 2=Hard, 3=Good, 4=Easy)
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

    // AES-256-GCM Vault Encryption / Decryption (PBKDF2WithHmacSHA256)
    fun encryptVault(backup: EncryptedVaultBackup, passphrase: String): String {
        require(passphrase.length >= 4) { "Passphrase must be at least 4 characters" }
        val plaintext = json.encodeToString(backup).toByteArray(Charsets.UTF_8)
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
        val key = deriveAesKey(passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val ciphertext = cipher.doFinal(plaintext)
        return "MEDATLAS_V5_AESGCM:" +
            Base64.encodeToString(salt, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(iv, Base64.NO_WRAP) + ":" +
            Base64.encodeToString(ciphertext, Base64.NO_WRAP)
    }

    fun decryptVault(payload: String, passphrase: String): EncryptedVaultBackup {
        val trimmed = payload.trim()
        if (trimmed.startsWith("{")) {
            return json.decodeFromString(trimmed)
        }
        val parts = trimmed.split(":")
        require(parts.size == 4 && parts[0] == "MEDATLAS_V5_AESGCM") { "Unrecognized MedAtlas vault file format" }
        val salt = Base64.decode(parts[1], Base64.DEFAULT)
        val iv = Base64.decode(parts[2], Base64.DEFAULT)
        val ciphertext = Base64.decode(parts[3], Base64.DEFAULT)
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

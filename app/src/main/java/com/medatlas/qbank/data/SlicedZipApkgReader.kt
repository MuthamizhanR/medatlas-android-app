package com.medatlas.qbank.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.Closeable
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.channels.FileChannel
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.zip.Inflater
import java.util.zip.InflaterInputStream

internal data class ZipEntryMeta(
    val name: String,
    val method: Int,
    val compSize: Long,
    val uncompSize: Long,
    val localOffset: Long
)

/**
 * 400 MB – 2 GB RAM-safe random-access ZIP/APKG reader (direct port of `openSlicedZipArchive`
 * + `parseApkgFile` from medatlas_parser.js).
 *
 * Uses Android `FileChannel` directly over `ContentResolver.openFileDescriptor(uri, "r")` so
 * huge .apkg decks are parsed by reading ONLY EOCD + Central Directory + `collection.anki21`
 * (< 20 MB RAM, zero full-file copy). Falls back gracefully to a temp file for non-seekable streams.
 */
internal object SlicedZipApkgReader {

    private class RandomAccessZip(
        private val channel: FileChannel,
        private val closeables: List<Closeable>,
        val entries: Map<String, ZipEntryMeta>
    ) : Closeable {

        fun openEntryStream(meta: ZipEntryMeta): InputStream {
            val hdr = ByteBuffer.allocate(30).order(ByteOrder.LITTLE_ENDIAN)
            readFully(channel, hdr, meta.localOffset)
            val lNameLen = hdr.getShort(26).toInt() and 0xFFFF
            val lExtraLen = hdr.getShort(28).toInt() and 0xFFFF
            val dataStart = meta.localOffset + 30L + lNameLen + lExtraLen
            val rawStream = BoundedChannelInputStream(channel, dataStart, meta.compSize)
            return when (meta.method) {
                0 -> rawStream
                8 -> InflaterInputStream(rawStream, Inflater(true), 32 * 1024)
                else -> throw IllegalStateException("Unsupported ZIP compression method: ${meta.method}")
            }
        }

        fun copyEntryTo(meta: ZipEntryMeta, out: OutputStream) {
            openEntryStream(meta).use { it.copyTo(out, 64 * 1024) }
        }

        fun readEntryBytes(meta: ZipEntryMeta): ByteArray {
            return openEntryStream(meta).use { it.readBytes() }
        }

        override fun close() {
            closeables.forEach { runCatching { it.close() } }
        }
    }

    private class BoundedChannelInputStream(
        private val ch: FileChannel,
        startPos: Long,
        private val length: Long
    ) : InputStream() {
        private var pos = startPos
        private var remaining = length
        private val single = ByteArray(1)

        override fun read(): Int {
            val n = read(single, 0, 1)
            return if (n <= 0) -1 else (single[0].toInt() and 0xFF)
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (remaining <= 0L) return -1
            val toRead = minOf(len.toLong(), remaining).toInt()
            val bb = ByteBuffer.wrap(b, off, toRead)
            val n = ch.read(bb, pos)
            if (n <= 0) return -1
            pos += n
            remaining -= n
            return n
        }
    }

    private fun readFully(ch: FileChannel, buf: ByteBuffer, offset: Long) {
        buf.clear()
        var pos = offset
        while (buf.hasRemaining()) {
            val n = ch.read(buf, pos)
            if (n <= 0) break
            pos += n
        }
        buf.flip()
    }

    private fun parseCentralDirectory(ch: FileChannel, fileSize: Long): Map<String, ZipEntryMeta> {
        val tailLen = minOf(fileSize, 65557L).toInt()
        if (tailLen < 22) throw IllegalStateException("Not a valid ZIP / .apkg archive")
        val tail = ByteBuffer.allocate(tailLen).order(ByteOrder.LITTLE_ENDIAN)
        readFully(ch, tail, fileSize - tailLen)

        var eocdPos = -1
        for (i in (tailLen - 22) downTo 0) {
            if (tail.getInt(i) == 0x06054b50) {
                eocdPos = i
                break
            }
        }
        if (eocdPos < 0) throw IllegalStateException("Not a valid ZIP / .apkg archive (missing EOCD)")

        var cdCount = (tail.getShort(eocdPos + 10).toInt() and 0xFFFF).toLong()
        var cdSize = tail.getInt(eocdPos + 12).toLong() and 0xFFFFFFFFL
        var cdOffset = tail.getInt(eocdPos + 16).toLong() and 0xFFFFFFFFL

        // ZIP64 fallback for massive archives
        if (cdOffset == 0xFFFFFFFFL || cdCount == 0xFFFFL) {
            val locPos = eocdPos - 20
            if (locPos >= 0 && tail.getInt(locPos) == 0x07064b50) {
                val z64Off = tail.getLong(locPos + 8)
                val z64 = ByteBuffer.allocate(56).order(ByteOrder.LITTLE_ENDIAN)
                readFully(ch, z64, z64Off)
                if (z64.getInt(0) == 0x06064b50) {
                    cdCount = z64.getLong(32)
                    cdSize = z64.getLong(40)
                    cdOffset = z64.getLong(48)
                }
            }
        }

        if (cdSize <= 0L || cdSize > 64L * 1024 * 1024) {
            throw IllegalStateException("ZIP Central Directory size is invalid ($cdSize bytes)")
        }

        val cdBuf = ByteBuffer.allocate(cdSize.toInt()).order(ByteOrder.LITTLE_ENDIAN)
        readFully(ch, cdBuf, cdOffset)
        val cdArr = cdBuf.array()

        val entries = LinkedHashMap<String, ZipEntryMeta>()
        var ptr = 0
        var i = 0L
        while (i < cdCount && ptr + 46 <= cdArr.size) {
            if (cdBuf.getInt(ptr) != 0x02014b50) break
            val method = cdBuf.getShort(ptr + 10).toInt() and 0xFFFF
            var compSize = cdBuf.getInt(ptr + 20).toLong() and 0xFFFFFFFFL
            var uncompSize = cdBuf.getInt(ptr + 24).toLong() and 0xFFFFFFFFL
            val nameLen = cdBuf.getShort(ptr + 28).toInt() and 0xFFFF
            val extraLen = cdBuf.getShort(ptr + 30).toInt() and 0xFFFF
            val commentLen = cdBuf.getShort(ptr + 32).toInt() and 0xFFFF
            var localOffset = cdBuf.getInt(ptr + 42).toLong() and 0xFFFFFFFFL
            val name = String(cdArr, ptr + 46, nameLen, StandardCharsets.UTF_8)

            // ZIP64 extra field
            if (compSize == 0xFFFFFFFFL || uncompSize == 0xFFFFFFFFL || localOffset == 0xFFFFFFFFL) {
                var exPtr = ptr + 46 + nameLen
                val exEnd = exPtr + extraLen
                while (exPtr + 4 <= exEnd) {
                    val hdrId = cdBuf.getShort(exPtr).toInt() and 0xFFFF
                    val hdrSz = cdBuf.getShort(exPtr + 2).toInt() and 0xFFFF
                    if (hdrId == 0x0001) {
                        var zp = exPtr + 4
                        if (uncompSize == 0xFFFFFFFFL && zp + 8 <= exEnd) {
                            uncompSize = cdBuf.getLong(zp); zp += 8
                        }
                        if (compSize == 0xFFFFFFFFL && zp + 8 <= exEnd) {
                            compSize = cdBuf.getLong(zp); zp += 8
                        }
                        if (localOffset == 0xFFFFFFFFL && zp + 8 <= exEnd) {
                            localOffset = cdBuf.getLong(zp)
                        }
                        break
                    }
                    exPtr += 4 + hdrSz
                }
            }

            ptr += 46 + nameLen + extraLen + commentLen
            i++

            // Zip Slip & macOS resource fork guard
            if (!name.endsWith("/") &&
                !name.contains("..") &&
                !name.startsWith("/") &&
                !name.startsWith("__MACOSX/") &&
                !name.substringAfterLast('/').startsWith("._")
            ) {
                entries[name] = ZipEntryMeta(name, method, compSize, uncompSize, localOffset)
            }
        }
        return entries
    }

    private fun openRandomAccessZip(context: Context, uri: Uri): Pair<RandomAccessZip, File?> {
        // Prefer direct zero-copy ParcelFileDescriptor FileChannel for 400 MB – 2 GB .apkg files
        val directPfd = runCatching { context.contentResolver.openFileDescriptor(uri, "r") }.getOrNull()
        if (directPfd != null) {
            val fis = FileInputStream(directPfd.fileDescriptor)
            val ch = fis.channel
            val size = runCatching { ch.size() }.getOrDefault(-1L)
            if (size >= 22L) {
                val parsed = runCatching { parseCentralDirectory(ch, size) }.getOrNull()
                if (parsed != null && parsed.isNotEmpty()) {
                    return RandomAccessZip(ch, listOf(ch, fis, directPfd), parsed) to null
                }
            }
            runCatching { fis.close() }
            runCatching { directPfd.close() }
        }

        // Fallback for non-seekable SAF providers: stream to temp file, then open via FileChannel
        val tempZip = File(context.cacheDir, "medatlas_zip_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.zip")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(tempZip).use { out -> input.copyTo(out, 64 * 1024) }
        } ?: throw IllegalStateException("Unable to read archive stream")

        val fis = FileInputStream(tempZip)
        val ch = fis.channel
        val entries = parseCentralDirectory(ch, tempZip.length())
        return RandomAccessZip(ch, listOf(ch, fis), entries) to tempZip
    }

    data class ZipImportSummary(
        val modules: List<StudyModuleEntity>,
        val totalQuestions: Int,
        val totalFlashcards: Int,
        val firstQuestions: List<QuestionEntity>
    )

    fun importZipOrApkgStreaming(
        context: Context,
        uri: Uri,
        displayName: String,
        fileSizeBytes: Long,
        instituteOverride: String,
        subjectOverride: String,
        vaultOverride: String,
        imagesDir: File,
        onProgress: ((Float, String) -> Unit)? = null,
        onQuestionBatch: (List<QuestionEntity>) -> Unit,
        onFlashcardBatch: (List<FlashcardEntity>) -> Unit
    ): ZipImportSummary {
        val sizeMb = ((fileSizeBytes.coerceAtLeast(0L)) / 1_048_576L).toInt()
        onProgress?.invoke(0.08f, if (sizeMb > 0) "Opening $sizeMb MB archive via low-RAM stream…" else "Opening archive…")

        val (raZip, tempZipToDelete) = openRandomAccessZip(context, uri)
        try {
            raZip.use { zip ->
                val allEntries = zip.entries.values.toList()
                val anki21 = allEntries.firstOrNull { it.name.substringAfterLast('/').equals("collection.anki21", true) }
                val anki2 = allEntries.firstOrNull { it.name.substringAfterLast('/').equals("collection.anki2", true) }
                val anki21b = allEntries.firstOrNull { it.name.substringAfterLast('/').equals("collection.anki21b", true) }

                // CASE A: Anki .apkg package
                if (anki21 != null || anki2 != null || anki21b != null) {
                    val (mod, cardCount) = parseAnkiStreaming(
                        context = context,
                        zip = zip,
                        anki21 = anki21,
                        anki2 = anki2,
                        hasAnki21b = anki21b != null,
                        displayName = displayName,
                        fileSizeBytes = fileSizeBytes,
                        instituteOverride = instituteOverride,
                        subjectOverride = subjectOverride,
                        imagesDir = imagesDir,
                        onProgress = onProgress,
                        onFlashcardBatch = onFlashcardBatch
                    )
                    return ZipImportSummary(
                        modules = if (cardCount > 0) listOf(mod) else emptyList(),
                        totalQuestions = 0,
                        totalFlashcards = cardCount,
                        firstQuestions = emptyList()
                    )
                }

                // CASE B: QBank / Study Pack .zip archive
                val imageExts = setOf("png", "jpg", "jpeg", "webp", "gif")
                val relativeImageMap = HashMap<String, String>()
                onProgress?.invoke(0.18f, "Caching embedded archive images…")
                for (meta in allEntries) {
                    val ext = meta.name.substringAfterLast('.', "").lowercase()
                    if (ext in imageExts && meta.uncompSize in 32..12_000_000) {
                        val bytes = runCatching { zip.readEntryBytes(meta) }.getOrNull() ?: continue
                        val saved = ImportersAndCrypto.writeHashedImagePublic(bytes, if (ext == "jpeg") "jpg" else ext, imagesDir)
                        if (saved != null) {
                            val normPath = meta.name.removePrefix("./").removePrefix("/").lowercase()
                            relativeImageMap[normPath] = saved
                            relativeImageMap[normPath.substringAfterLast('/')] = saved
                        }
                    }
                }

                val docExts = setOf("html", "htm", "json", "tsv", "csv", "txt")
                val docEntries = allEntries.filter { it.name.substringAfterLast('.', "").lowercase() in docExts }
                if (docEntries.isEmpty()) {
                    throw IllegalStateException("No readable HTML, JSON, CSV, TSV, or TXT files found inside \"$displayName\"")
                }

                val modules = mutableListOf<StudyModuleEntity>()
                var totalQs = 0
                var totalFcs = 0
                var firstQs: List<QuestionEntity> = emptyList()
                val zipBase = displayName.substringBeforeLast(".")

                docEntries.forEachIndexed { idx, meta ->
                    val entryName = meta.name.substringAfterLast('/').ifBlank { zipBase }
                    val basePct = 0.25f + (idx.toFloat() / docEntries.size.toFloat()) * 0.70f
                    onProgress?.invoke(basePct, "Parsing ${idx + 1}/${docEntries.size}: $entryName")

                    val effInst = if (instituteOverride == "auto") {
                        val fromZip = StreamingHtmlParser.detectInstituteWithPath(zipBase, emptyList(), "", "auto")
                        if (fromZip != "Custom") fromZip else "auto"
                    } else instituteOverride

                    val ext = entryName.substringAfterLast('.', "").lowercase()
                    val moduleId = "mod_${UUID.randomUUID().toString().take(8)}"

                    // For HTML entries, try 4 MB streaming TESTS_LIST parser FIRST (memory safe!)
                    var handledByStream = false
                    if (ext == "html" || ext == "htm") {
                        val streamSummary = zip.openEntryStream(meta).use { entryStream ->
                            StreamingHtmlParser.streamParseHtml(
                                inputStream = entryStream,
                                totalBytes = meta.uncompSize,
                                filename = entryName,
                                moduleId = moduleId,
                                instituteOverride = effInst,
                                subjectOverride = subjectOverride,
                                vaultOverride = vaultOverride,
                                imagesDir = imagesDir,
                                relativeImageMap = relativeImageMap,
                                onProgress = { _, msg -> onProgress?.invoke(basePct, "$entryName: $msg") },
                                onChapterBatch = { batch -> onQuestionBatch(batch) }
                            )
                        }
                        if (streamSummary.totalQuestions > 0) {
                            handledByStream = true
                            totalQs += streamSummary.totalQuestions
                            if (firstQs.isEmpty()) firstQs = streamSummary.firstChapterQuestions
                            modules += StudyModuleEntity(
                                id = moduleId,
                                title = entryName.substringBeforeLast("."),
                                institute = streamSummary.primaryInstitute,
                                subjectId = streamSummary.primarySubjectId,
                                vault = streamSummary.primaryVault,
                                itemCount = streamSummary.totalQuestions,
                                moduleType = "qbank"
                            )
                        }
                    }

                    if (!handledByStream && meta.uncompSize < 25L * 1024 * 1024) {
                        val bytes = zip.readEntryBytes(meta)
                        val text = ImportersAndCrypto.decodeTextSmartPublic(bytes)
                        if (text.isNotBlank()) {
                            val res = runCatching {
                                ImportersAndCrypto.importFromText(
                                    title = entryName,
                                    rawText = text,
                                    instituteOverride = effInst,
                                    subjectOverride = subjectOverride,
                                    vaultOverride = vaultOverride,
                                    imagesDir = imagesDir,
                                    relativeImageMap = relativeImageMap
                                )
                            }.getOrNull()
                            if (res != null && (res.questions.isNotEmpty() || res.flashcards.isNotEmpty())) {
                                modules += res.module
                                if (res.questions.isNotEmpty()) {
                                    onQuestionBatch(res.questions)
                                    totalQs += res.questions.size
                                    if (firstQs.isEmpty()) firstQs = res.questions
                                }
                                if (res.flashcards.isNotEmpty()) {
                                    onFlashcardBatch(res.flashcards)
                                    totalFcs += res.flashcards.size
                                }
                            }
                        }
                    }
                }

                if (totalQs == 0 && totalFcs == 0) {
                    throw IllegalStateException("No valid questions or flashcards detected inside \"$displayName\"")
                }

                return ZipImportSummary(modules, totalQs, totalFcs, firstQs)
            }
        } finally {
            tempZipToDelete?.delete()
        }
    }

    private fun parseAnkiStreaming(
        context: Context,
        zip: RandomAccessZip,
        anki21: ZipEntryMeta?,
        anki2: ZipEntryMeta?,
        hasAnki21b: Boolean,
        displayName: String,
        fileSizeBytes: Long,
        instituteOverride: String,
        subjectOverride: String,
        imagesDir: File,
        onProgress: ((Float, String) -> Unit)?,
        onFlashcardBatch: (List<FlashcardEntity>) -> Unit
    ): Pair<StudyModuleEntity, Int> {
        val dbEntry = anki21 ?: anki2
            ?: throw IllegalStateException(
                "This .apkg uses Zstd (.anki21b). In Anki, export again with \"Support older Anki versions\" checked."
            )

        val fallbackDeck = displayName.substringBeforeLast(".").ifBlank { "Anki Deck" }
        val moduleId = "apkg_${UUID.randomUUID().toString().take(8)}"
        val inst = if (instituteOverride == "auto") "Anki" else instituteOverride
        val defaultSubId = if (subjectOverride != "auto" && CurriculumCatalog.SUBJECT_BY_ID.containsKey(subjectOverride)) {
            subjectOverride
        } else {
            StreamingHtmlParser.normalizeSubjectId(listOf(fallbackDeck), displayName)
        }

        // Read optional Anki media index {"0": "image.jpg", ...} with RAM-safe cap from medatlas_parser.js
        val isLargeApkg = fileSizeBytes > 25L * 1024 * 1024
        val maxMediaFiles = if (isLargeApkg) 120 else 600
        val maxMediaBytes = if (isLargeApkg) 180_000L else 1_200_000L
        val mediaEntry = zip.entries.values.firstOrNull { it.name.substringAfterLast('/').equals("media", true) }
        val mediaFileToMeta = HashMap<String, ZipEntryMeta>()
        if (mediaEntry != null && mediaEntry.uncompSize < 16L * 1024 * 1024) {
            runCatching {
                val mediaStr = String(zip.readEntryBytes(mediaEntry), StandardCharsets.UTF_8)
                if (mediaStr.trim().startsWith("{")) {
                    val obj = ImportersAndCrypto.json.parseToJsonElement(mediaStr).jsonObject
                    val byShortName = zip.entries.values.associateBy { it.name.substringAfterLast('/') }
                    var cachedCount = 0
                    for ((numKey, fnameEl) in obj) {
                        if (cachedCount >= maxMediaFiles) break
                        val fname = fnameEl.jsonPrimitive.contentOrNull ?: continue
                        val ext = fname.substringAfterLast('.', "").lowercase()
                        if (ext !in setOf("png", "jpg", "jpeg", "webp", "gif")) continue
                        val targetMeta = byShortName[numKey] ?: continue
                        if (targetMeta.uncompSize in 32..maxMediaBytes) {
                            mediaFileToMeta[fname.lowercase()] = targetMeta
                            cachedCount++
                        }
                    }
                }
            }
        }

        onProgress?.invoke(0.35f, "Extracting SQLite3 collection…")
        val tempDb = File(context.cacheDir, "medatlas_anki_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(5)}.sqlite")
        try {
            FileOutputStream(tempDb).use { out -> zip.copyEntryTo(dbEntry, out) }

            onProgress?.invoke(0.55f, "Reading SQLite3 notes, decks & tags…")
            var totalCards = 0
            val batch = ArrayList<FlashcardEntity>(500)

            val db = SQLiteDatabase.openDatabase(tempDb.absolutePath, null, SQLiteDatabase.OPEN_READONLY)
            db.use { sqlite ->
                // 1. Read deck map from `col.decks` JSON (or normalized `decks` table)
                val decksMap = HashMap<Long, String>()
                runCatching {
                    sqlite.rawQuery("SELECT decks FROM col LIMIT 1", null).use { c ->
                        if (c.moveToFirst()) {
                            val decksJson = c.getString(0) ?: ""
                            if (decksJson.trim().startsWith("{")) {
                                val rootObj = ImportersAndCrypto.json.parseToJsonElement(decksJson).jsonObject
                                for ((didStr, deckEl) in rootObj) {
                                    val did = didStr.toLongOrNull() ?: continue
                                    val dObj = deckEl as? JsonObject ?: continue
                                    val name = dObj["name"]?.jsonPrimitive?.contentOrNull?.trim()
                                    if (!name.isNullOrBlank() && !name.equals("Default", true)) {
                                        decksMap[did] = name
                                    }
                                }
                            }
                        }
                    }
                }
                if (decksMap.isEmpty()) {
                    runCatching {
                        sqlite.rawQuery("SELECT id, name FROM decks", null).use { c ->
                            while (c.moveToNext()) {
                                val did = c.getLong(0)
                                val name = c.getString(1)?.replace("\u001f", "::")?.trim()
                                if (!name.isNullOrBlank() && !name.equals("Default", true)) {
                                    decksMap[did] = name
                                }
                            }
                        }
                    }
                }

                fun cleanApkgDeckPath(raw: String?): String {
                    val cleaned = ImportersAndCrypto.cleanAntiBotText(raw)
                        .replace("\u001f", "::")
                        .split("::")
                        .map { seg ->
                            seg.trim()
                                .replace(Regex("^[#!~^]+"), "")
                                .replace(Regex("^\\d+[._\\-\\s]+(?=[A-Za-z])"), "")
                                .replace("_", " ")
                                .replace(Regex("\\s+"), " ")
                                .trim()
                        }
                        .filter { it.isNotBlank() && !it.equals("Default", true) }
                        .joinToString("::")
                    return cleaned.ifBlank { fallbackDeck }
                }

                // Count notes for accurate progress bar
                val totalNotes = runCatching {
                    sqlite.rawQuery("SELECT COUNT(*) FROM notes", null).use { c ->
                        if (c.moveToFirst()) c.getInt(0) else 0
                    }
                }.getOrDefault(0).coerceAtLeast(1)

                // 2. Stream notes joined with cards so every note gets its deckName + tags
                val query = """
                    SELECT n.id, n.tags, n.flds, COALESCE(MIN(c.did), 1)
                    FROM notes n
                    LEFT JOIN cards c ON c.nid = n.id
                    GROUP BY n.id
                """.trimIndent()

                var sawAnki21bStub = false
                var processed = 0
                val clozeMarkerRegex = Regex("\\{\\{c\\d+::", RegexOption.IGNORE_CASE)
                val ankiSoundRegex = Regex("\\[sound:[^\\]]+\\]", RegexOption.IGNORE_CASE)

                sqlite.rawQuery(query, null).use { cursor ->
                    while (cursor.moveToNext()) {
                        processed++
                        val tagsRaw = ImportersAndCrypto.cleanAntiBotText(cursor.getString(1))
                        val flds = cursor.getString(2) ?: continue
                        val did = cursor.getLong(3)

                        val parts = flds.split('\u001f')
                        val rawFront = parts.getOrNull(0).orEmpty()
                        val front = ImportersAndCrypto.cleanAntiBotText(rawFront).replace(ankiSoundRegex, "").trim()
                        val backParts = parts.drop(1)
                            .map { ImportersAndCrypto.cleanAntiBotText(it).replace(ankiSoundRegex, "").trim() }
                            .filter { it.isNotBlank() }
                        val back = backParts.joinToString("\n\n").ifBlank {
                            if (clozeMarkerRegex.containsMatchIn(front)) "Tap Cloze blanks above to reveal." else ""
                        }

                        if (front.contains("Please update to the latest Anki version", ignoreCase = true)) {
                            sawAnki21bStub = true
                            continue
                        }

                        val hasFrontImage = rawFront.contains("<img", ignoreCase = true)
                        if (front.isBlank() && !hasFrontImage) continue

                        val deckName = cleanApkgDeckPath(decksMap[did])
                        val cardSub = if (subjectOverride != "auto" && CurriculumCatalog.SUBJECT_BY_ID.containsKey(subjectOverride)) {
                            subjectOverride
                        } else {
                            StreamingHtmlParser.normalizeSubjectId(listOf("$deckName $tagsRaw"), displayName)
                        }

                        totalCards++
                        batch += FlashcardEntity(
                            id = "${moduleId}_c_$totalCards",
                            moduleId = moduleId,
                            deckName = deckName,
                            subjectId = cardSub,
                            institute = inst,
                            front = front.ifBlank { "[Image Card]" },
                            back = back.ifBlank { front.ifBlank { "[Image Card]" } }
                        )

                        if (batch.size >= 500) {
                            onFlashcardBatch(batch.toList())
                            batch.clear()
                            val pct = 0.60f + (processed.toFloat() / totalNotes.toFloat()).coerceIn(0f, 1f) * 0.36f
                            onProgress?.invoke(pct, "Indexed $totalCards / $totalNotes cards…")
                        }
                    }
                }

                if (batch.isNotEmpty()) {
                    onFlashcardBatch(batch.toList())
                    batch.clear()
                }

                if (totalCards == 0 && (hasAnki21b || sawAnki21bStub)) {
                    throw IllegalStateException(
                        "This .apkg uses Zstd (.anki21b). In Anki, export again with \"Support older Anki versions\" checked."
                    )
                }
            }

            // Cache media images in background for any referenced Anki images (bounded by maxMediaFiles)
            for ((fname, meta) in mediaFileToMeta) {
                runCatching {
                    val ext = fname.substringAfterLast('.', "png")
                    val bytes = zip.readEntryBytes(meta)
                    ImportersAndCrypto.writeHashedImagePublic(bytes, if (ext == "jpeg") "jpg" else ext, imagesDir)
                }
            }

            onProgress?.invoke(0.98f, "Extracted $totalCards flashcards.")
            val module = StudyModuleEntity(moduleId, fallbackDeck, inst, defaultSubId, "qbank", totalCards, "flashcards")
            return module to totalCards
        } finally {
            tempDb.delete()
        }
    }
}

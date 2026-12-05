package com.medatlas.qbank.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

data class SubjectAggregateRow(
    val subjectId: String,
    val institute: String,
    val vault: String,
    val questionCount: Int,
    val chapterCount: Int
)

data class SubjectProgressRow(
    val subjectId: String,
    val institute: String,
    val vault: String,
    val attemptedCount: Int,
    val correctCount: Int
)

data class ChapterSummaryRow(
    val chapterId: String,
    val chapterTitle: String,
    val subjectId: String,
    val institute: String,
    val vault: String,
    val questionCount: Int,
    val attemptedCount: Int,
    val correctCount: Int
)

data class QuestionStemProjection(
    val id: String,
    val stem: String
)

data class QuestionBuzzwordProjection(
    val id: String,
    val subjectId: String,
    val chapter: String = "",
    val buzzwordsCsv: String = ""
)

data class SubjectCardCountRow(
    val subjectId: String,
    val count: Int
)

data class DeckSummaryRow(
    val deckName: String,
    val totalCards: Int,
    val dueCards: Int
)

data class ErrorTagAutopsyRow(
    val errorTag: String,
    val errorCount: Int,
    val avgTimeSpentMs: Double
)

data class GlobalProgressSummaryRow(
    val attemptedCount: Int = 0,
    val correctCount: Int = 0,
    val bookmarkedCount: Int = 0,
    val avgTimeMs: Double = 0.0
)

@Dao
interface MedAtlasDao {

    // Modules
    @Query("SELECT * FROM study_modules ORDER BY importedAt DESC")
    fun observeModules(): Flow<List<StudyModuleEntity>>

    @Query("SELECT * FROM study_modules")
    suspend fun getAllModules(): List<StudyModuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertModule(module: StudyModuleEntity)

    @Query("UPDATE study_modules SET title = :title, institute = :institute, subjectId = :subjectId, vault = :vault WHERE id = :moduleId")
    suspend fun updateModuleMeta(moduleId: String, title: String, institute: String, subjectId: String, vault: String)

    @Query("UPDATE questions SET institute = :institute, subjectId = :subjectId, vault = :vault WHERE moduleId = :moduleId")
    suspend fun updateQuestionsMetaForModule(moduleId: String, institute: String, subjectId: String, vault: String)

    @Query("DELETE FROM study_modules WHERE id = :moduleId")
    suspend fun deleteModule(moduleId: String)

    @Query("DELETE FROM questions WHERE moduleId = :moduleId")
    suspend fun deleteQuestionsByModule(moduleId: String)

    @Query("DELETE FROM flashcards WHERE moduleId = :moduleId")
    suspend fun deleteFlashcardsByModule(moduleId: String)

    // Questions — Lightweight Aggregates & Targeted Queries (150k+ MCQ OOM-safe!)
    @Query("SELECT COUNT(*) FROM questions")
    fun observeTotalQuestionCount(): Flow<Int>

    @Query(
        "SELECT subjectId, institute, vault, COUNT(*) AS questionCount, COUNT(DISTINCT chapterId) AS chapterCount " +
            "FROM questions GROUP BY subjectId, institute, vault"
    )
    fun observeSubjectAggregates(): Flow<List<SubjectAggregateRow>>

    @Query(
        "SELECT q.subjectId AS subjectId, q.institute AS institute, q.vault AS vault, " +
            "COUNT(*) AS attemptedCount, " +
            "SUM(CASE WHEN p.isCorrect = 1 THEN 1 ELSE 0 END) AS correctCount " +
            "FROM question_progress p INNER JOIN questions q ON q.id = p.questionId " +
            "WHERE p.selectedIndex >= 0 " +
            "GROUP BY q.subjectId, q.institute, q.vault"
    )
    fun observeSubjectProgressAggregates(): Flow<List<SubjectProgressRow>>

    @Query(
        "SELECT q.chapterId AS chapterId, MIN(q.chapterTitle) AS chapterTitle, " +
            "q.subjectId AS subjectId, MIN(q.institute) AS institute, MIN(q.vault) AS vault, " +
            "COUNT(*) AS questionCount, " +
            "SUM(CASE WHEN p.selectedIndex >= 0 THEN 1 ELSE 0 END) AS attemptedCount, " +
            "SUM(CASE WHEN p.isCorrect = 1 THEN 1 ELSE 0 END) AS correctCount " +
            "FROM questions q LEFT JOIN question_progress p ON q.id = p.questionId " +
            "WHERE q.subjectId = :subjectId " +
            "GROUP BY q.chapterId ORDER BY chapterTitle ASC"
    )
    fun observeChaptersForSubject(subjectId: String): Flow<List<ChapterSummaryRow>>

    @Query("SELECT id FROM questions WHERE chapterId = :chapterId ORDER BY questionNumber ASC")
    suspend fun getQuestionIdsByChapter(chapterId: String): List<String>

    @Query("SELECT * FROM questions WHERE chapterId = :chapterId ORDER BY questionNumber ASC")
    suspend fun getQuestionsByChapter(chapterId: String): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE id IN (:ids)")
    suspend fun getQuestionsByIds(ids: List<String>): List<QuestionEntity>

    @Query("SELECT * FROM questions WHERE subjectId = :subjectId ORDER BY chapterId ASC, questionNumber ASC LIMIT 1")
    suspend fun getFirstQuestionForSubject(subjectId: String): QuestionEntity?

    @Query("SELECT subjectId FROM questions WHERE id = :id LIMIT 1")
    suspend fun getSubjectIdForQuestion(id: String): String?

    @Query(
        "SELECT * FROM questions WHERE stem LIKE :pattern OR explanation LIKE :pattern " +
            "OR chapterTitle LIKE :pattern OR buzzwordsCsv LIKE :pattern LIMIT :limit"
    )
    suspend fun searchQuestions(pattern: String, limit: Int = 40): List<QuestionEntity>

    @Query(
        "SELECT id FROM questions WHERE buzzwordsCsv LIKE :keyPattern OR stem LIKE :labelPattern " +
            "OR explanation LIKE :labelPattern LIMIT :limit"
    )
    suspend fun findQuestionIdsByConcept(keyPattern: String, labelPattern: String, limit: Int = 80): List<String>

    @Query(
        "SELECT COUNT(*) FROM questions WHERE buzzwordsCsv LIKE :keyPattern OR stem LIKE :labelPattern " +
            "OR explanation LIKE :labelPattern"
    )
    suspend fun countQuestionsByConcept(keyPattern: String, labelPattern: String): Int

    @Query("SELECT id, subjectId, chapterTitle AS chapter, buzzwordsCsv FROM questions LIMIT :limit")
    suspend fun getBuzzwordProjections(limit: Int = 5000): List<QuestionBuzzwordProjection>

    @Query("SELECT id, stem FROM questions")
    suspend fun getAllQuestionStems(): List<QuestionStemProjection>

    @Query(
        "SELECT q.id FROM questions q LEFT JOIN question_progress p ON q.id = p.questionId " +
            "WHERE (:subjectFilter = 'all' OR q.subjectId = :subjectFilter) " +
            "AND (:instituteFilter = 'all' OR q.institute = :instituteFilter) " +
            "AND (:vaultFilter = 'all' OR q.vault = :vaultFilter) " +
            "AND (" +
            "  :statusFilter = 'all' OR " +
            "  (:statusFilter = 'unseen' AND (p.selectedIndex IS NULL OR p.selectedIndex < 0)) OR " +
            "  (:statusFilter = 'incorrect' AND p.selectedIndex >= 0 AND p.isCorrect = 0) OR " +
            "  (:statusFilter = 'bookmarked' AND p.bookmarked = 1) OR " +
            "  (:statusFilter = 'due' AND p.dueAt > 0 AND p.dueAt <= :nowMs)" +
            ") LIMIT :limit"
    )
    suspend fun queryCustomBlockIds(
        subjectFilter: String,
        instituteFilter: String,
        vaultFilter: String,
        statusFilter: String,
        nowMs: Long,
        limit: Int
    ): List<String>

    @Query(
        "SELECT COUNT(*) FROM questions q LEFT JOIN question_progress p ON q.id = p.questionId " +
            "WHERE (:subjectFilter = 'all' OR q.subjectId = :subjectFilter) " +
            "AND (:instituteFilter = 'all' OR q.institute = :instituteFilter) " +
            "AND (:vaultFilter = 'all' OR q.vault = :vaultFilter) " +
            "AND (" +
            "  :statusFilter = 'all' OR " +
            "  (:statusFilter = 'unseen' AND (p.selectedIndex IS NULL OR p.selectedIndex < 0)) OR " +
            "  (:statusFilter = 'incorrect' AND p.selectedIndex >= 0 AND p.isCorrect = 0) OR " +
            "  (:statusFilter = 'bookmarked' AND p.bookmarked = 1) OR " +
            "  (:statusFilter = 'due' AND p.dueAt > 0 AND p.dueAt <= :nowMs)" +
            ")"
    )
    suspend fun countCustomBlockMatches(
        subjectFilter: String,
        instituteFilter: String,
        vaultFilter: String,
        statusFilter: String,
        nowMs: Long
    ): Int

    @Query(
        "SELECT q.id FROM questions q INNER JOIN question_progress p ON q.id = p.questionId " +
            "WHERE q.subjectId = :subjectId AND (p.selectedIndex < 0 OR p.isCorrect = 0) LIMIT :limit"
    )
    suspend fun getWeakQuestionIdsForSubject(subjectId: String, limit: Int = 40): List<String>

    @Query(
        "SELECT p.questionId FROM question_progress p WHERE p.selectedIndex >= 0 AND p.isCorrect = 0 LIMIT :limit"
    )
    suspend fun getIncorrectQuestionIds(limit: Int = 40): List<String>

    @Query(
        "SELECT q.id FROM questions q LEFT JOIN question_progress p ON q.id = p.questionId " +
            "ORDER BY " +
            "CASE " +
            "  WHEN p.selectedIndex >= 0 AND p.isCorrect = 0 THEN 0 " +
            "  WHEN p.dueAt > 0 AND p.dueAt <= :nowMs THEN 1 " +
            "  WHEN p.selectedIndex IS NULL OR p.selectedIndex < 0 THEN 2 " +
            "  ELSE 3 " +
            "END ASC, " +
            "COALESCE(p.lastAttemptAt, 0) ASC " +
            "LIMIT :limit"
    )
    suspend fun getAdaptiveDailyQueueIds(nowMs: Long, limit: Int = 30): List<String>

    @Query("SELECT * FROM questions")
    suspend fun getAllQuestions(): List<QuestionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuestions(questions: List<QuestionEntity>)

    @Query("DELETE FROM questions WHERE id IN (:ids)")
    suspend fun deleteQuestionsByIds(ids: List<String>)

    // Question Progress
    @Query("SELECT * FROM question_progress")
    fun observeProgress(): Flow<List<QuestionProgressEntity>>

    @Query("SELECT * FROM question_progress WHERE questionId = :questionId LIMIT 1")
    suspend fun getProgressForQuestion(questionId: String): QuestionProgressEntity?

    @Query("SELECT * FROM question_progress WHERE questionId IN (:ids)")
    fun observeProgressForIds(ids: List<String>): Flow<List<QuestionProgressEntity>>

    @Query(
        "SELECT " +
            "COUNT(CASE WHEN selectedIndex >= 0 THEN 1 END) AS attemptedCount, " +
            "COUNT(CASE WHEN selectedIndex >= 0 AND isCorrect = 1 THEN 1 END) AS correctCount, " +
            "COUNT(CASE WHEN bookmarked = 1 THEN 1 END) AS bookmarkedCount, " +
            "COALESCE(AVG(CASE WHEN selectedIndex >= 0 THEN timeSpentMs END), 0.0) AS avgTimeMs " +
            "FROM question_progress"
    )
    fun observeGlobalProgressSummary(): Flow<GlobalProgressSummaryRow>

    @Query(
        "SELECT errorTag, COUNT(*) AS errorCount, AVG(timeSpentMs) AS avgTimeSpentMs " +
            "FROM question_progress WHERE selectedIndex >= 0 AND isCorrect = 0 AND errorTag != '' " +
            "GROUP BY errorTag ORDER BY errorCount DESC"
    )
    fun observeErrorTagAutopsy(): Flow<List<ErrorTagAutopsyRow>>

    @Query(
        "SELECT questionId FROM question_progress " +
            "WHERE selectedIndex >= 0 AND isCorrect = 0 AND errorTag = :errorTag " +
            "ORDER BY lastAttemptAt DESC LIMIT :limit"
    )
    suspend fun getQuestionIdsByErrorTag(errorTag: String, limit: Int = 40): List<String>

    @Query("SELECT * FROM question_progress")
    suspend fun getAllProgress(): List<QuestionProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: QuestionProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgressList(list: List<QuestionProgressEntity>)

    @Query("DELETE FROM question_progress")
    suspend fun clearAllProgress()

    // Flashcards (OOM-safe Aggregates + Paginated FSRS Queue for 50k+ Anki decks!)
    @Query("SELECT * FROM flashcards ORDER BY dueAt ASC")
    fun observeFlashcards(): Flow<List<FlashcardEntity>>

    @Query("SELECT COUNT(*) FROM flashcards")
    fun observeFlashcardTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM flashcards WHERE dueAt <= :nowMs")
    fun observeDueFlashcardCount(nowMs: Long): Flow<Int>

    @Query("SELECT subjectId, COUNT(*) AS count FROM flashcards GROUP BY subjectId")
    fun observeFlashcardCountsBySubject(): Flow<List<SubjectCardCountRow>>

    @Query(
        "SELECT deckName, COUNT(*) AS totalCards, " +
            "SUM(CASE WHEN dueAt <= :nowMs THEN 1 ELSE 0 END) AS dueCards " +
            "FROM flashcards GROUP BY deckName ORDER BY totalCards DESC, deckName ASC"
    )
    fun observeDeckSummaries(nowMs: Long): Flow<List<DeckSummaryRow>>

    @Query(
        "SELECT * FROM flashcards " +
            "WHERE (:deck = 'all' OR deckName = :deck) " +
            "AND (" +
            "  :status = 'all' OR " +
            "  (:status = 'due' AND dueAt <= :nowMs) OR " +
            "  (:status = 'new' AND state = 'new') OR " +
            "  (:status = 'review' AND state != 'new')" +
            ") " +
            "AND (:pattern = '' OR front LIKE :pattern OR back LIKE :pattern) " +
            "ORDER BY dueAt ASC LIMIT :limit"
    )
    fun observeFlashcardQueue(
        deck: String,
        status: String,
        pattern: String,
        nowMs: Long,
        limit: Int = 250
    ): Flow<List<FlashcardEntity>>

    @Query("SELECT COUNT(*) FROM flashcards")
    suspend fun getFlashcardCount(): Int

    @Query("SELECT * FROM flashcards WHERE front LIKE :pattern OR back LIKE :pattern OR deckName LIKE :pattern LIMIT :limit")
    suspend fun searchFlashcards(pattern: String, limit: Int = 30): List<FlashcardEntity>

    @Query("SELECT * FROM flashcards WHERE id IN (:ids)")
    suspend fun getFlashcardsByIds(ids: List<String>): List<FlashcardEntity>

    @Query("SELECT COUNT(*) FROM flashcards WHERE front LIKE :pattern OR back LIKE :pattern")
    suspend fun countFlashcardsMatching(pattern: String): Int

    @Query("SELECT * FROM flashcards")
    suspend fun getAllFlashcards(): List<FlashcardEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFlashcard(card: FlashcardEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFlashcards(cards: List<FlashcardEntity>)

    @Query("DELETE FROM flashcards WHERE id = :id")
    suspend fun deleteFlashcard(id: String)

    @Query("UPDATE flashcards SET state = 'new', dueAt = 0, reps = 0, lapses = 0, stabilityDays = 1.0 WHERE (:deck = 'all' OR deckName = :deck)")
    suspend fun resetDeckProgress(deck: String)

    // Articles
    @Query("SELECT * FROM saved_articles ORDER BY pinned DESC, createdAt DESC")
    fun observeArticles(): Flow<List<SavedArticleEntity>>

    @Query("SELECT * FROM saved_articles")
    suspend fun getAllArticles(): List<SavedArticleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertArticle(article: SavedArticleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertArticles(articles: List<SavedArticleEntity>)

    @Query("DELETE FROM saved_articles WHERE id = :id")
    suspend fun deleteArticle(id: String)

    // PDF Annotations & Local PDFs
    @Query("SELECT * FROM pdf_annotations WHERE pdfId = :pdfId AND pageIndex = :pageIndex LIMIT 1")
    suspend fun getPdfAnnotation(pdfId: String, pageIndex: Int): PdfAnnotationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPdfAnnotation(annotation: PdfAnnotationEntity)

    @Query("SELECT * FROM local_pdfs ORDER BY addedAt DESC")
    fun observeLocalPdfs(): Flow<List<LocalPdfEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLocalPdf(pdf: LocalPdfEntity)

    // Videos
    @Query("SELECT * FROM video_notes")
    fun observeVideoNotes(): Flow<List<VideoNoteEntity>>

    @Query("SELECT * FROM video_notes")
    suspend fun getAllVideoNotes(): List<VideoNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVideoNote(note: VideoNoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVideoNotes(notes: List<VideoNoteEntity>)

    @Query("SELECT * FROM custom_videos ORDER BY addedAt DESC")
    fun observeCustomVideos(): Flow<List<CustomVideoEntity>>

    @Query("SELECT * FROM custom_videos")
    suspend fun getAllCustomVideos(): List<CustomVideoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomVideo(video: CustomVideoEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomVideos(videos: List<CustomVideoEntity>)

    @Query("DELETE FROM custom_videos WHERE id = :id")
    suspend fun deleteCustomVideo(id: String)

    // Focus Forest
    @Query("SELECT * FROM focus_sessions ORDER BY completedAt DESC")
    fun observeFocusSessions(): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions")
    suspend fun getAllFocusSessions(): List<FocusSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusSession(session: FocusSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFocusSessions(sessions: List<FocusSessionEntity>)

    // Wipe All Imported Data
    @Query("DELETE FROM study_modules")
    suspend fun clearModules()

    @Query("DELETE FROM questions")
    suspend fun clearQuestions()

    @Query("DELETE FROM flashcards")
    suspend fun clearFlashcards()
}

@Database(
    entities = [
        StudyModuleEntity::class,
        QuestionEntity::class,
        QuestionProgressEntity::class,
        FlashcardEntity::class,
        SavedArticleEntity::class,
        PdfAnnotationEntity::class,
        LocalPdfEntity::class,
        VideoNoteEntity::class,
        CustomVideoEntity::class,
        FocusSessionEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class MedAtlasDatabase : RoomDatabase() {
    abstract fun dao(): MedAtlasDao

    companion object {
        @Volatile
        private var INSTANCE: MedAtlasDatabase? = null

        val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE questions ADD COLUMN explanationImagesJson TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE questions ADD COLUMN videoUrlsJson TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE questions ADD COLUMN audioUrlsJson TEXT NOT NULL DEFAULT '[]'")
            }
        }

        val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS index_question_progress_errorTag ON question_progress(errorTag)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_question_progress_dueAt ON question_progress(dueAt)")
            }
        }

        fun getInstance(context: Context): MedAtlasDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MedAtlasDatabase::class.java,
                    "medatlas_native_v5.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .setJournalMode(JournalMode.WRITE_AHEAD_LOGGING)
                    .addCallback(object : Callback() {
                        override fun onOpen(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                            super.onOpen(db)
                            db.query("PRAGMA synchronous = NORMAL").close()
                            db.query("PRAGMA temp_store = MEMORY").close()
                            db.query("PRAGMA cache_size = -16000").close()
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

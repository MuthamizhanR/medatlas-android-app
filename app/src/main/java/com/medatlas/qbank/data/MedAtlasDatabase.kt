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

    // Questions
    @Query("SELECT * FROM questions ORDER BY chapterId ASC, questionNumber ASC")
    fun observeAllQuestions(): Flow<List<QuestionEntity>>

    @Query("SELECT * FROM questions")
    suspend fun getAllQuestions(): List<QuestionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuestions(questions: List<QuestionEntity>)

    @Query("DELETE FROM questions WHERE id IN (:ids)")
    suspend fun deleteQuestionsByIds(ids: List<String>)

    // Question Progress
    @Query("SELECT * FROM question_progress")
    fun observeProgress(): Flow<List<QuestionProgressEntity>>

    @Query("SELECT * FROM question_progress")
    suspend fun getAllProgress(): List<QuestionProgressEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: QuestionProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgressList(list: List<QuestionProgressEntity>)

    @Query("DELETE FROM question_progress")
    suspend fun clearAllProgress()

    // Flashcards
    @Query("SELECT * FROM flashcards ORDER BY dueAt ASC")
    fun observeFlashcards(): Flow<List<FlashcardEntity>>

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
    version = 1,
    exportSchema = false
)
abstract class MedAtlasDatabase : RoomDatabase() {
    abstract fun dao(): MedAtlasDao

    companion object {
        @Volatile
        private var INSTANCE: MedAtlasDatabase? = null

        fun getInstance(context: Context): MedAtlasDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MedAtlasDatabase::class.java,
                    "medatlas_native_v5.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

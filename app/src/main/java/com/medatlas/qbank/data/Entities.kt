package com.medatlas.qbank.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "study_modules")
data class StudyModuleEntity(
    @PrimaryKey val id: String,
    val title: String,
    val institute: String,
    val subjectId: String,
    val vault: String, // "qbank", "pyq", "exam"
    val itemCount: Int,
    val moduleType: String, // "qbank" or "flashcards"
    val importedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "questions",
    indices = [
        Index("moduleId"),
        Index("subjectId"),
        Index("chapterId")
    ]
)
data class QuestionEntity(
    @PrimaryKey val id: String,
    val moduleId: String,
    val chapterId: String,
    val chapterTitle: String,
    val subjectId: String,
    val institute: String,
    val vault: String,
    val questionNumber: Int,
    val stem: String,
    val optionsJson: String, // JSON List<String>
    val correctIndex: Int,
    val explanation: String,
    val clinicalPearl: String = "",
    val imageUrlsJson: String = "[]", // Question & option images ONLY (never leaks explanation images!)
    val explanationImagesJson: String = "[]", // Explanation images (shown ONLY after answer reveal / rapid mode)
    val videoUrlsJson: String = "[]", // Video explanation URLs
    val audioUrlsJson: String = "[]", // Audio explanation URLs
    val buzzwordsCsv: String = ""
)

@Serializable
@Entity(
    tableName = "question_progress",
    indices = [Index("errorTag"), Index("dueAt")]
)
data class QuestionProgressEntity(
    @PrimaryKey val questionId: String,
    val selectedIndex: Int = -1,
    val isCorrect: Boolean = false,
    val bookmarked: Boolean = false,
    val errorTag: String = "", // "", "err_silly", "err_memory", "err_concept", "err_misread"
    val timeSpentMs: Long = 0L,
    val attempts: Int = 0,
    val lastAttemptAt: Long = 0L,
    val dueAt: Long = 0L
)

@Serializable
@Entity(
    tableName = "flashcards",
    indices = [Index("deckName"), Index("subjectId"), Index("dueAt")]
)
data class FlashcardEntity(
    @PrimaryKey val id: String,
    val moduleId: String = "builtin",
    val deckName: String,
    val subjectId: String,
    val institute: String = "Anki",
    val front: String,
    val back: String,
    val state: String = "new", // "new", "learning", "review"
    val stabilityDays: Double = 1.0,
    val difficulty: Double = 5.0,
    val reps: Int = 0,
    val lapses: Int = 0,
    val dueAt: Long = 0L,
    val lastReviewedAt: Long = 0L
)

@Serializable
@Entity(tableName = "saved_articles")
data class SavedArticleEntity(
    @PrimaryKey val id: String,
    val title: String,
    val sourceUrl: String,
    val bodyText: String,
    val pinned: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "pdf_annotations", primaryKeys = ["pdfId", "pageIndex"])
data class PdfAnnotationEntity(
    val pdfId: String,
    val pageIndex: Int,
    val strokesJson: String = "[]",
    val notesJson: String = "[]",
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "local_pdfs")
data class LocalPdfEntity(
    @PrimaryKey val id: String,
    val title: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "video_notes")
data class VideoNoteEntity(
    @PrimaryKey val videoId: String,
    val notesText: String = "",
    val bookmarksJson: String = "[]",
    val updatedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "custom_videos")
data class CustomVideoEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subject: String,
    val url: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "focus_sessions")
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val dateKey: String,
    val speciesId: String,
    val durationMins: Int,
    val completedAt: Long = System.currentTimeMillis()
)

// Serialized annotation payloads for PDF Studio
@Serializable
data class InkPoint(val x: Float, val y: Float, val p: Float = 0.7f)

@Serializable
data class PdfStroke(
    val id: String,
    val tool: String, // "fountain", "ballpoint", "highlighter", "arrow", "rect"
    val colorArgb: Long,
    val widthDp: Float,
    val points: List<InkPoint>
)

@Serializable
data class PdfPageNote(
    val id: String,
    val type: String, // "sticky" or "text"
    val xNorm: Float,
    val yNorm: Float,
    val content: String
)

@Serializable
data class VideoBookmark(
    val label: String,
    val timestampText: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
data class EncryptedVaultBackup(
    val version: Int = 1,
    val exportedAt: Long,
    val modules: List<StudyModuleEntity>,
    val questions: List<QuestionEntity>,
    val progress: List<QuestionProgressEntity>,
    val flashcards: List<FlashcardEntity>,
    val articles: List<SavedArticleEntity>,
    val videoNotes: List<VideoNoteEntity>,
    val customVideos: List<CustomVideoEntity>,
    val focusSessions: List<FocusSessionEntity>
)

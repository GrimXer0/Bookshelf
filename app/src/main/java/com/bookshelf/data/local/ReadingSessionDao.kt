package com.bookshelf.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import com.bookshelf.domain.model.ReadingSession
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "reading_sessions",
    indices = [
        Index(value = ["bookId"]),
        Index(value = ["endedAt"]),
    ],
)
data class ReadingSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val bookId: Long,
    val bookTitle: String,
    val startedAt: Long,
    val endedAt: Long,
    val durationSeconds: Long,
    val startPage: Int = 0,
    val endPage: Int = 0,
)

fun ReadingSessionEntity.toDomain(): ReadingSession = ReadingSession(
    id = id,
    bookId = bookId,
    bookTitle = bookTitle,
    startedAt = startedAt,
    endedAt = endedAt,
    durationSeconds = durationSeconds,
    startPage = startPage,
    endPage = endPage,
)

fun ReadingSession.toEntity(): ReadingSessionEntity = ReadingSessionEntity(
    id = id,
    bookId = bookId,
    bookTitle = bookTitle,
    startedAt = startedAt,
    endedAt = endedAt,
    durationSeconds = durationSeconds,
    startPage = startPage,
    endPage = endPage,
)

@Dao
interface ReadingSessionDao {

    @Query("SELECT * FROM reading_sessions ORDER BY endedAt DESC")
    fun observeAll(): Flow<List<ReadingSessionEntity>>

    @Query("SELECT * FROM reading_sessions WHERE bookId = :bookId ORDER BY endedAt DESC")
    fun observeForBook(bookId: Long): Flow<List<ReadingSessionEntity>>

    @Insert
    suspend fun insert(session: ReadingSessionEntity): Long

    @Delete
    suspend fun delete(session: ReadingSessionEntity)
}

package com.bookshelf.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.bookshelf.domain.model.Book
import com.bookshelf.domain.model.ReadingStatus

/**
 * Room entity for the `books` table. One shelf entry per ISBN (unique index);
 * SQLite treats NULL ISBNs as distinct, so ISBN-less books are unlimited.
 */
@Entity(
    tableName = "books",
    indices = [
        Index(value = ["isbn"], unique = true),
        Index(value = ["status"]),
        Index(value = ["addedAt"]),
    ],
)
data class BookEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val authors: String? = null,
    /** Normalized ISBN-13, digits only. */
    val isbn: String? = null,
    val coverId: Long? = null,
    val coverUrl: String? = null,
    val spineUrl: String? = null,
    val publisher: String? = null,
    val year: Int? = null,
    val pages: Int? = null,
    val heightCm: Float? = null,
    val thicknessCm: Float? = null,
    val status: ReadingStatus = ReadingStatus.TO_READ,
    val notes: String? = null,
    val isPlaceholder: Boolean = false,
    /** Global shelf order; shared with decorations. */
    @ColumnInfo(defaultValue = "0")
    val position: Int = 0,
    /** Which shelf row (0 = top, 1 = middle, 2 = bottom, …) this book sits on. */
    @ColumnInfo(defaultValue = "0")
    val shelfIndex: Int = 0,
    /** Exact horizontal placement in dp from the left edge of the shelf (-1f = auto-layout). */
    @ColumnInfo(defaultValue = "-1")
    val offsetXdp: Float = -1f,
    /** True when the book faces forward showing its cover. */
    @ColumnInfo(defaultValue = "0")
    val faceForward: Boolean = false,
    /** True when the user has favourited this book. */
    @ColumnInfo(defaultValue = "0")
    val isFavorite: Boolean = false,
    /** Pages read so far. */
    @ColumnInfo(defaultValue = "0")
    val currentPage: Int = 0,
    /** Total minutes spent reading this book. */
    @ColumnInfo(defaultValue = "0")
    val readingMinutes: Int = 0,
    @ColumnInfo(defaultValue = "0")
    val addedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "0")
    val updatedAt: Long = System.currentTimeMillis(),
)

/** Map Room entity → domain model. */
fun BookEntity.toDomain(): Book = Book(
    id = id,
    title = title,
    authors = authors,
    isbn = isbn,
    coverId = coverId,
    coverUrl = coverUrl,
    spineUrl = spineUrl,
    publisher = publisher,
    year = year,
    pages = pages,
    heightCm = heightCm,
    thicknessCm = thicknessCm,
    status = status,
    notes = notes,
    isPlaceholder = isPlaceholder,
    position = position,
    shelfIndex = shelfIndex,
    offsetXdp = offsetXdp,
    faceForward = faceForward,
    isFavorite = isFavorite,
    currentPage = currentPage,
    readingMinutes = readingMinutes,
    addedAt = addedAt,
    updatedAt = updatedAt,
)

/**
 * Map domain model → entity. Preserves [Book.addedAt] when already set (updates/undo)
 * and stamps it (plus [Book.updatedAt]) for brand-new rows.
 */
fun Book.toEntity(): BookEntity = BookEntity(
    id = id,
    title = title,
    authors = authors,
    isbn = isbn,
    coverId = coverId,
    coverUrl = coverUrl,
    spineUrl = spineUrl,
    publisher = publisher,
    year = year,
    pages = pages,
    heightCm = heightCm,
    thicknessCm = thicknessCm,
    status = status,
    notes = notes,
    isPlaceholder = isPlaceholder,
    position = position,
    shelfIndex = shelfIndex,
    offsetXdp = offsetXdp,
    faceForward = faceForward,
    isFavorite = isFavorite,
    currentPage = currentPage,
    readingMinutes = readingMinutes,
    addedAt = if (addedAt > 0L) addedAt else System.currentTimeMillis(),
    updatedAt = System.currentTimeMillis(),
)
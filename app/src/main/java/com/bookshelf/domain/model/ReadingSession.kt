package com.bookshelf.domain.model

/**
 * A single logged reading session for a book.
 */
data class ReadingSession(
    val id: Long = 0L,
    val bookId: Long,
    val bookTitle: String,
    val startedAt: Long,
    val endedAt: Long,
    val durationSeconds: Long,
    val startPage: Int = 0,
    val endPage: Int = 0,
) {
    val pagesRead: Int
        get() = (endPage - startPage).coerceAtLeast(0)
}

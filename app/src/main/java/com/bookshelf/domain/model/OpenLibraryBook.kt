package com.bookshelf.domain.model

/**
 * A book as returned by an Open Library lookup — already mapped from the API DTOs.
 * Pure domain model; the repository fills in what the API could provide.
 */
data class OpenLibraryBook(
    val title: String,
    val authors: List<String> = emptyList(),
    /** Normalized ISBN-13, digits only. */
    val isbn: String? = null,
    val coverId: Long? = null,
    val publisher: String? = null,
    val year: Int? = null,
    val pages: Int? = null,
    val heightCm: Float? = null,
    val thicknessCm: Float? = null,
)

/** Result of an Open Library lookup, with all failure modes mapped. UI never sees HTTP errors. */
sealed interface LookupOutcome {
    data class Found(val book: OpenLibraryBook) : LookupOutcome
    /** The ISBN is valid but Open Library has no record (yet). */
    data object NotFound : LookupOutcome
    /** Network/HTTP/mapping failure. [message] is user-presentable. */
    data class Failed(val message: String, val cause: Throwable? = null) : LookupOutcome
}

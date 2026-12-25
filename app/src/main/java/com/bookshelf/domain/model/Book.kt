package com.bookshelf.domain.model

/**
 * Domain model of a single book on the shelf. Pure Kotlin — no Room/Android types.
 * The data layer maps to/from the Room [com.bookshelf.data.local.BookEntity].
 */
data class Book(
    val id: Long = 0L,
    val title: String,
    val authors: String? = null,
    /** Normalized ISBN-13, digits only. Null for books added without an ISBN. */
    val isbn: String? = null,
    /** Open Library cover id; the UI derives the image URL from it. */
    val coverId: Long? = null,
    /** Custom cover image URL or local file path chosen by the user. */
    val coverUrl: String? = null,
    /** Custom spine photo URL or local file path chosen by the user. */
    val spineUrl: String? = null,
    val publisher: String? = null,
    val year: Int? = null,
    val pages: Int? = null,
    /** Physical book height in centimeters (e.g. 21.0 cm). */
    val heightCm: Float? = null,
    /** Physical spine thickness in centimeters (e.g. 2.8 cm). */
    val thicknessCm: Float? = null,
    val status: ReadingStatus = ReadingStatus.TO_READ,
    val notes: String? = null,
    /** True when created from a failed/unknown lookup; drives the retry flow. */
    val isPlaceholder: Boolean = false,
    /** Global shelf order — shared position space with decorations. */
    val position: Int = 0,
    /** Which shelf row (0 = top shelf, 1 = second shelf, 2 = third shelf, …) this book sits on. */
    val shelfIndex: Int = 0,
    /** Exact horizontal placement in dp from the left edge of the shelf (-1f = auto-layout). */
    val offsetXdp: Float = -1f,
    /** True when the book should face forward showing its cover. */
    val faceForward: Boolean = false,
    /** True when the user has favourited this book. */
    val isFavorite: Boolean = false,
    /** Pages read so far; drives the progress UI and the widgets. */
    val currentPage: Int = 0,
    /** Total minutes spent reading this book across all sessions. */
    val readingMinutes: Int = 0,
    val addedAt: Long = 0L,
    val updatedAt: Long = 0L,
) {
    /** Author list split for display, or empty. */
    val authorList: List<String>
        get() = authors?.split(",")?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()

    /** Best available cover image source: custom cover URL/file first, else Open Library cover id. */
    val effectiveCoverUrl: String?
        get() = coverUrl?.takeIf { it.isNotBlank() }
            ?: coverId?.let { "https://covers.openlibrary.org/b/id/$it-L.jpg" }
}
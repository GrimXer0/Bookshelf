package com.bookshelf.domain.model

/**
 * Reading state of a book on the shelf. Drives the shelf filter chips and the
 * detail-screen segmented control.
 */
enum class ReadingStatus {
    TO_READ,
    READING,
    READ,
    WISHLIST,
    ;

    val label: String
        get() = when (this) {
            TO_READ -> "To Read"
            READING -> "Reading"
            READ -> "Read"
            WISHLIST -> "Wishlist"
        }
}
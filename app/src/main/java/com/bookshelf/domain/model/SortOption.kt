package com.bookshelf.domain.model

/** Sort options offered on the shelf. */
enum class SortOption {
    RECENTLY_ADDED,
    TITLE,
    AUTHOR,
    ;

    val label: String
        get() = when (this) {
            RECENTLY_ADDED -> "Recently added"
            TITLE -> "Title A–Z"
            AUTHOR -> "Author A–Z"
        }
}
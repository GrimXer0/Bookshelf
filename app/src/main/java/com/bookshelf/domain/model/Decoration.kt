package com.bookshelf.domain.model

/** A decoration the user places on the shelf (drawn as vector art, not emoji). */
enum class DecorationKind(val label: String) {
    PLANT("Plant"),
    SUCCULENT("Succulent"),
    MONSTERA("Monstera"),
    CANDLE("Candle"),
    VASE("Flowers"),
    BOOKS("Book stack"),
    FRAME("Picture"),
    STRING_LIGHTS("String lights"),
    ;

    companion object {
        fun fromName(name: String): DecorationKind =
            entries.firstOrNull { it.name == name } ?: PLANT
    }
}

data class Decoration(
    val id: Long = 0L,
    val kind: DecorationKind = DecorationKind.PLANT,
    /** Which shelf tab this decoration belongs to (e.g. "TO_READ", "READING", "READ", "WISHLIST", "FAVOURITES"). */
    val shelfTab: String = "TO_READ",
    /** Global shelf order — shared position space with books. */
    val position: Int = 0,
    /** Which shelf row (0 = top, 1 = middle, 2 = bottom, …) this decoration sits on. */
    val shelfIndex: Int = 0,
    /** Exact horizontal placement in dp from the left edge of the shelf (-1f = auto-layout). */
    val offsetXdp: Float = -1f,
    val createdAt: Long = 0L,
)

/** Identifies either a book or a decoration for reorder operations. */
sealed interface ShelfItemId {
    data class Book(val id: Long) : ShelfItemId
    data class Decoration(val id: Long) : ShelfItemId
}
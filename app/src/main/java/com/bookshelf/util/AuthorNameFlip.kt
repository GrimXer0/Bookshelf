package com.bookshelf.util

/**
 * Flip Open Library "Last, First" author strings into "First Last".
 *
 * Only flips when there is a comma separator and a non-empty given name; anything
 * that already looks like a single token (or a corporate author without a comma)
 * is returned unchanged.
 */
object AuthorNameFlip {

    fun flip(raw: String): String {
        val name = raw.trim()
        val comma = name.indexOf(", ")
        if (comma <= 0) return name
        val last = name.substring(0, comma).trim()
        val given = name.substring(comma + 2).trim()
        if (last.isEmpty() || given.isEmpty()) return name
        return "$given $last"
    }
}

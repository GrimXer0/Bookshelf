package com.bookshelf.share

import com.bookshelf.domain.isbn.Isbn

/**
 * Turns text shared from other apps (browsers, TikTok, Instagram, Goodreads,
 * …) into something addable to the shelf.
 *
 * Priority: an ISBN anywhere in the text wins (exact Open Library match);
 * otherwise the first meaningful line is treated as a title, with common
 * "Title by Author" / "Title – Author" / "Title | Author" patterns split.
 */
object ShareTextParser {

    sealed interface Result {
        data class Isbn(val isbn: String) : Result
        data class Title(val title: String, val authors: String? = null) : Result
    }

    /** Long digit/hyphen runs that could be an ISBN (10+ digits, X allowed). */
    private val ISBN_CANDIDATE = Regex("[\\dXx][\\d\\- ]{9,}[\\dXx]")

    private val URL = Regex("https?://\\S+")

    fun parse(text: String): Result? {
        // 1) ISBN somewhere in the shared text wins.
        for (match in ISBN_CANDIDATE.findAll(text)) {
            val candidate = match.value
            if (candidate.count { it.isDigit() } < 10) continue
            Isbn.toCanonicalIsbn13(candidate)?.let { return Result.Isbn(it) }
        }

        // 2) First non-URL, non-empty line as the title.
        val line = text.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() && !it.startsWith("http") }
            ?: return null

        // Strip any leftover URLs and bracketed site suffixes like [Goodreads].
        val cleaned = URL.replace(line, " ")
            .replace(Regex("\\[[^]]*]"), " ")
            .replace(Regex("\\s{2,}"), " ")
            .trim()
            .trimEnd('-', '–', '—', '|', ':')
            .trim()
        if (cleaned.isBlank()) return null

        // "Title by Author" (case-insensitive " by ").
        val byMatch = Regex("\\s+by\\s+", RegexOption.IGNORE_CASE).find(cleaned)
        if (byMatch != null && byMatch.range.first > 0) {
            val title = cleaned.take(byMatch.range.first).trim()
            val authors = cleaned.substring(byMatch.range.last + 1).trim()
            if (title.isNotBlank() && authors.isNotBlank()) {
                return Result.Title(title, authors)
            }
        }

        // "Title – Author", "Title — Author", "Title | Author".
        val split = Regex("\\s+[–—|]\\s+").split(cleaned, limit = 2)
        if (split.size == 2 && split[0].isNotBlank() && split[1].isNotBlank()) {
            return Result.Title(split[0].trim(), split[1].trim())
        }

        // Cap obviously-long shares (whole paragraphs) to a sane title.
        return Result.Title(cleaned.take(160).trim())
    }
}
package com.bookshelf.data.io

import com.bookshelf.domain.isbn.Isbn
import com.bookshelf.domain.model.Book
import com.bookshelf.domain.model.ReadingStatus

/**
 * Goodreads-compatible CSV import/export.
 *
 * Import accepts a real Goodreads export (columns like `Title`, `Author l-f`,
 * `ISBN13`, `Bookshelves`, `Page Count`) as well as this app's own export.
 * Export writes the same header row back so files round-trip.
 */
object GoodreadsCsv {

    private val HEADERS = listOf(
        "Title",
        "Author",
        "ISBN",
        "ISBN13",
        "Bookshelves",
        "Page Count",
        "Current Page",
        "Reading Minutes",
        "Year Published",
    )

    // ── Import ──────────────────────────────────────────────────────────

    /** Maps Goodreads shelf names onto the app's reading statuses. */
    private fun statusFromShelves(shelvesRaw: String?): ReadingStatus {
        val shelves = shelvesRaw.orEmpty()
            .split(',', ';')
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
        return when {
            shelves.any { it == "currently-reading" || it == "currently reading" } ->
                ReadingStatus.READING
            shelves.contains("read") -> ReadingStatus.READ
            else -> ReadingStatus.TO_READ
        }
    }

    private fun String?.toIntOrZero(): Int =
        this?.trim()?.toIntOrNull() ?: 0

    /** Parses CSV rows into books; rows without a title are skipped. */
    fun toBooks(rows: List<Map<String, String>>): List<Book> =
        rows.mapNotNull { row ->
            val title = row["title"]?.trim().orEmpty()
            if (title.isEmpty()) return@mapNotNull null

            val isbn = Isbn.toCanonicalIsbn13(row["isbn13"].orEmpty())
                ?: Isbn.toCanonicalIsbn13(row["isbn"].orEmpty())
            val pages = row["page count"]?.trim()?.toIntOrNull()
            val now = System.currentTimeMillis()

            Book(
                title = title,
                authors = row["author l-f"]?.trim()?.ifBlank { null }
                    ?: row["author"]?.trim()?.ifBlank { null },
                isbn = isbn,
                pages = pages,
                status = statusFromShelves(row["bookshelves"]),
                currentPage = row["current page"].toIntOrZero()
                    .let { current -> if (pages != null) current.coerceIn(0, pages) else current.coerceAtLeast(0) },
                readingMinutes = row["reading minutes"].toIntOrZero().coerceAtLeast(0),
                year = row["year published"]?.trim()?.toIntOrNull(),
                addedAt = now,
                updatedAt = now,
            )
        }

    /** Minimal RFC 4180 parser: quoted fields, "" escapes, embedded newlines. */
    fun parseCsv(text: String): List<Map<String, String>> {
        val cleaned = text.removePrefix("\uFEFF")
        val rows = mutableListOf<List<String>>()
        var field = StringBuilder()
        var record = mutableListOf<String>()
        var inQuotes = false
        var i = 0
        while (i < cleaned.length) {
            val c = cleaned[i]
            when {
                inQuotes && c == '"' && i + 1 < cleaned.length && cleaned[i + 1] == '"' -> {
                    field.append('"')
                    i++
                }
                c == '"' -> inQuotes = !inQuotes
                !inQuotes && c == ',' -> {
                    record.add(field.toString())
                    field = StringBuilder()
                }
                !inQuotes && c == '\n' -> {
                    record.add(field.toString())
                    field = StringBuilder()
                    rows.add(record)
                    record = mutableListOf()
                }
                !inQuotes && c == '\r' -> Unit // handled together with '\n'
                else -> field.append(c)
            }
            i++
        }
        if (field.isNotEmpty() || record.isNotEmpty()) {
            record.add(field.toString())
            rows.add(record)
        }
        if (rows.size < 2) return emptyList()

        val header = rows.first().map { it.trim().lowercase() }
        return rows.drop(1).mapNotNull { cols ->
            if (cols.all { it.isBlank() }) null
            else header.zip(cols).toMap()
        }
    }

    /** Full import pipeline: CSV text → shelf books. */
    fun import(text: String): List<Book> = toBooks(parseCsv(text))

    // ── Export ───────────────────────────────────────────────────────────

    private fun escape(value: String): String =
        if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }

    /** ISBN-13 → ISBN-10 with recomputed mod-11 check digit, or null. */
    private fun isbn13ToIsbn10(isbn13: String): String? {
        if (isbn13.length != 13 || !isbn13.startsWith("978") || !isbn13.all { it.isDigit() }) {
            return null
        }
        val body = isbn13.substring(3, 12)
        var sum = 0
        for (i in 0 until 9) sum += (body[i] - '0') * (10 - i)
        val check = (11 - sum % 11) % 11
        return body + (if (check == 10) "X" else check.toString())
    }

    /** Serializes books back to a Goodreads-style CSV. */
    fun exportCsv(books: List<Book>): String {
        val sb = StringBuilder()
        sb.append(HEADERS.joinToString(",") { escape(it) }).append('\n')
        books.forEach { book ->
            val shelves = when (book.status) {
                ReadingStatus.READ -> "read"
                ReadingStatus.READING -> "currently-reading"
                ReadingStatus.TO_READ -> "to-read"
                ReadingStatus.WISHLIST -> "wishlist"
            }
            sb.append(
                listOf(
                    escape(book.title),
                    escape(book.authors.orEmpty()),
                    escape(book.isbn?.let { isbn13ToIsbn10(it) }.orEmpty()),
                    escape(book.isbn.orEmpty()),
                    escape(shelves),
                    escape(book.pages?.toString().orEmpty()),
                    escape(book.currentPage.toString()),
                    escape(book.readingMinutes.toString()),
                    escape(book.year?.toString().orEmpty()),
                ).joinToString(","),
            ).append('\n')
        }
        return sb.toString()
    }
}
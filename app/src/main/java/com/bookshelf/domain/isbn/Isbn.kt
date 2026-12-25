package com.bookshelf.domain.isbn

/**
 * Pure-Kotlin ISBN helpers: normalization, validation (mod-10 / mod-11 check digits),
 * ISBN-10 → ISBN-13 conversion, Bookland detection and display formatting.
 *
 * Stored/canonical form is always ISBN-13, digits only (no hyphens).
 */
object Isbn {

    /** Strip everything except digits and a trailing 'X' check character; uppercase. */
    fun normalize(raw: String): String =
        raw.uppercase().filter { it.isDigit() || it == 'X' }

    private fun digitsOnly(raw: String): String = raw.filter { it.isDigit() }

    /** True when [normalized] is a well-formed ISBN-13 (Bookland prefix + valid check digit). */
    fun isValidIsbn13(normalized: String): Boolean {
        if (normalized.length != 13 || !normalized.all { it.isDigit() }) return false
        if (!normalized.startsWith("978") && !normalized.startsWith("979")) return false
        return checkDigitIsbn13(normalized)
    }

    /** True when [normalized] is a well-formed ISBN-10 (9 digits + optional X, valid mod-11 check). */
    fun isValidIsbn10(normalized: String): Boolean {
        if (normalized.length != 10) return false
        if (!normalized.substring(0, 9).all { it.isDigit() }) return false
        val last = normalized[9]
        if (last != 'X' && !last.isDigit()) return false
        var sum = 0
        for (i in 0 until 9) {
            sum += (normalized[i] - '0') * (10 - i)
        }
        val checkValue = if (last == 'X') 10 else last - '0'
        sum += checkValue * 1
        return sum % 11 == 0
    }

    private fun checkDigitIsbn13(isbn13: String): Boolean {
        var sum = 0
        for (i in 0 until 12) {
            val weight = if (i % 2 == 0) 1 else 3
            sum += (isbn13[i] - '0') * weight
        }
        val expected = (10 - sum % 10) % 10
        return expected == isbn13[12] - '0'
    }

    /** Convert a valid ISBN-10 to its ISBN-13 equivalent (prefix 978 + recomputed check). */
    fun isbn10ToIsbn13(isbn10: String): String? {
        if (!isValidIsbn10(isbn10)) return null
        val body = "978" + isbn10.substring(0, 9)
        var sum = 0
        for (i in 0 until 12) {
            val weight = if (i % 2 == 0) 1 else 3
            sum += (body[i] - '0') * weight
        }
        val check = (10 - sum % 10) % 10
        return "$body$check"
    }

    /**
     * Classify a raw scanned/typed value.
     * Returns the canonical ISBN-13 when the value is a book ISBN, else null.
     *
     * A 13-digit Bookland EAN (978/979) is accepted even if the check digit is off
     * (misread-tolerant — the lookup will confirm it). An ISBN-10 must pass mod-11.
     */
    fun toCanonicalIsbn13(raw: String): String? {
        val normalized = normalize(raw)
        return when {
            isValidIsbn13(normalized) -> normalized
            normalized.length == 13 &&
                (normalized.startsWith("978") || normalized.startsWith("979")) &&
                normalized.all { it.isDigit() } -> normalized // bad check digit: still try
            isValidIsbn10(normalized) -> isbn10ToIsbn13(normalized)
            else -> null
        }
    }

    /** True when [raw] looks like a book ISBN (any accepted form). */
    fun isBookIsbn(raw: String): Boolean = toCanonicalIsbn13(raw) != null

    /** Human-friendly hyphenated display, e.g. 978-0-262-03384-8. Best-effort, not authoritative. */
    fun formatted(isbn13: String): String {
        val d = digitsOnly(isbn13)
        if (d.length != 13) return isbn13
        // Common ISBN-13 grouping for the 978/979 prefix is registration-group dependent;
        // fall back to a readable 3-1-4-4-1 split which is correct for region 0/1 (US/UK).
        return if (d.startsWith("978") || d.startsWith("979")) {
            "${d.substring(0, 3)}-${d.substring(3, 4)}-${d.substring(4, 8)}-${d.substring(8, 12)}-${d.substring(12)}"
        } else {
            d
        }
    }
}
package com.bookshelf.domain.isbn

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IsbnTest {

    // A real, check-digit-valid ISBN-13 (Introduction to Algorithms, MIT Press).
    private val validIsbn13 = "9780262033848"

    @Test
    fun `normalize strips hyphens and spaces`() {
        assertEquals(validIsbn13, Isbn.normalize("978-0-262-03384-8"))
        assertEquals(validIsbn13, Isbn.normalize(" 978 0 262 03384 8 "))
    }

    @Test
    fun `valid isbn13 passes validation`() {
        assertTrue(Isbn.isValidIsbn13(validIsbn13))
    }

    @Test
    fun `non-bookland prefix fails isbn13 validation`() {
        // 13 digits but not 978/979 — a random EAN, not a book.
        assertFalse(Isbn.isValidIsbn13("4006381333931"))
    }

    @Test
    fun `bad check digit on bookland ean is still accepted for lookup`() {
        // Last digit deliberately wrong: misread-tolerant per DESIGN.md §7.4.
        val badCheck = "9780262033847"
        assertFalse(Isbn.isValidIsbn13(badCheck))
        assertEquals(badCheck, Isbn.toCanonicalIsbn13(badCheck))
    }

    @Test
    fun `valid isbn10 converts to isbn13`() {
        val isbn10 = "0306406152" // check-digit valid (mod-11)
        assertTrue(Isbn.isValidIsbn10(isbn10))
        assertEquals("9780306406157", Isbn.isbn10ToIsbn13(isbn10))
        assertEquals("9780306406157", Isbn.toCanonicalIsbn13(isbn10))
    }

    @Test
    fun `isbn10 with X check character is valid`() {
        val isbn10 = "080442957X"
        assertTrue(Isbn.isValidIsbn10(isbn10))
        assertNotNull13(Isbn.toCanonicalIsbn13(isbn10))
    }

    @Test
    fun `invalid isbn10 check digit is rejected`() {
        assertFalse(Isbn.isValidIsbn10("0306406153"))
        assertNull(Isbn.toCanonicalIsbn13("0306406153"))
    }

    @Test
    fun `non-book barcodes return null`() {
        assertNull(Isbn.toCanonicalIsbn13("1234567890123")) // EAN without Bookland prefix
        assertNull(Isbn.toCanonicalIsbn13("ABC-123")) // library spine label (Code 39)
        assertNull(Isbn.toCanonicalIsbn13("12345"))
        assertNull(Isbn.toCanonicalIsbn13(""))
    }

    @Test
    fun `formatted produces hyphenated display`() {
        assertEquals("978-0-262-03384-8", Isbn.formatted(validIsbn13))
    }

    private fun assertNotNull13(value: String?) {
        assertTrue(value != null && value.length == 13)
    }
}

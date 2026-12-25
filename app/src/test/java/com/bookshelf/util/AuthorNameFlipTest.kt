package com.bookshelf.util

import org.junit.Assert.assertEquals
import org.junit.Test

class AuthorNameFlipTest {

    @Test
    fun `flips last-comma-first to first last`() {
        assertEquals("Thomas H. Cormen", AuthorNameFlip.flip("Cormen, Thomas H."))
        assertEquals("J. R. R. Tolkien", AuthorNameFlip.flip("Tolkien, J. R. R."))
    }

    @Test
    fun `single token names pass through unchanged`() {
        assertEquals("Ursula", AuthorNameFlip.flip("Ursula"))
        assertEquals("Octavia E. Butler", AuthorNameFlip.flip("Octavia E. Butler"))
    }

    @Test
    fun `corporate authors without comma pass through`() {
        assertEquals("The New York Times", AuthorNameFlip.flip("The New York Times"))
    }

    @Test
    fun `degenerate commas are left alone`() {
        assertEquals(", Missing", AuthorNameFlip.flip(", Missing"))
        assertEquals("Last, ", AuthorNameFlip.flip("Last, "))
    }

    @Test
    fun `whitespace is trimmed`() {
        assertEquals("Ada Lovelace", AuthorNameFlip.flip("  Lovelace, Ada  "))
    }
}

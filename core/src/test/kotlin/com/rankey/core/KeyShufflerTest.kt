package com.rankey.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyShufflerTest {
    private val shuffler = KeyShuffler()
    private fun String.sorted() = toList().sorted()

    @Test fun everyLayoutHasEachKeyExactlyOnce() = repeat(500) {
        for (mix in listOf(false, true)) {
            val layout = shuffler.next(mix)
            assertEquals((KeyShuffler.DIGITS + KeyShuffler.LETTERS).sorted(), layout.letters.sorted())
            assertEquals(KeyShuffler.SYMBOLS.sorted(), layout.symbols.sorted())
            assertEquals(KeyShuffler.DIGITS.sorted(), layout.pin.sorted())
        }
    }

    @Test fun everyPrintableAsciiCharacterCanBeTyped() {
        val typable = KeyShuffler.DIGITS + KeyShuffler.LETTERS + KeyShuffler.LETTERS.uppercase() + KeyShuffler.SYMBOLS + " "
        assertEquals(emptyList<Char>(), (' '..'~').filter { it !in typable })
        assertEquals(36, KeyShuffler.SYMBOLS.toSet().size)
    }

    @Test fun numbersStayInTheTopRowUnlessMixed() {
        repeat(200) { assertTrue(shuffler.next(false).letters.take(10).all(Char::isDigit)) }
        assertTrue((1..50).any { shuffler.next(true).letters.take(10).any(Char::isLetter) })
    }

    @Test fun layoutsDoNotRepeat() {
        assertEquals(2_000, (1..2_000).map { shuffler.next(false).letters }.toSet().size)
    }

    /** Each digit should land in each PIN position about 1 time in 10. */
    @Test fun shuffleIsUniform() {
        val rounds = 100_000
        val counts = Array(10) { IntArray(10) }
        repeat(rounds) { shuffler.next(false).pin.forEachIndexed { at, c -> counts[c - '0'][at]++ } }
        // Standard deviation is about 95, so 600 is more than six of them.
        for (row in counts) for (n in row) assertEquals(rounds / 10.0, n.toDouble(), 600.0)
    }
}

package com.rankey.core

import java.security.SecureRandom
import java.util.Random

/**
 * Where every character sits. Index = position on the keyboard, read left to right, top to bottom.
 * [letters] and [symbols] fill rows of 10, 10, 9 and 7 keys. [pin] fills a number pad.
 */
class KeyLayout(val letters: String, val symbols: String, val pin: String)

/** Builds key layouts with an unbiased Fisher-Yates shuffle. */
class KeyShuffler(private val random: Random = SecureRandom()) {

    /** With [mixNumbers] off, numbers stay in the top row so keys are easier to find. */
    fun next(mixNumbers: Boolean): KeyLayout = KeyLayout(
        letters = if (mixNumbers) shuffle(DIGITS + LETTERS) else shuffle(DIGITS) + shuffle(LETTERS),
        symbols = shuffle(SYMBOLS),
        pin = shuffle(DIGITS),
    )

    private fun shuffle(source: String): String {
        val keys = source.toCharArray()
        for (i in keys.lastIndex downTo 1) {
            val j = random.nextInt(i + 1)
            val moved = keys[i]
            keys[i] = keys[j]
            keys[j] = moved
        }
        return String(keys)
    }

    companion object {
        const val DIGITS = "1234567890"
        const val LETTERS = "qwertyuiopasdfghjklzxcvbnm"

        /** All 32 ASCII symbols, plus four currency signs to fill the page. */
        const val SYMBOLS = "!\"#\$%&'()*+,-./:;<=>?@[\\]^_`{|}~€£¥₹"
    }
}

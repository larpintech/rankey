package com.rankey.core

enum class FieldKind { PASSWORD, PIN }

data class ShuffleOptions(val afterEveryTap: Boolean = false, val mixNumbers: Boolean = false)

data class KeyboardState(
    val kind: FieldKind,
    val layout: KeyLayout,
    val showSymbols: Boolean = false,
    val shifted: Boolean = false,
) {
    /** Characters in on-screen order for the page being shown. */
    val keys: String
        get() = when {
            kind == FieldKind.PIN -> layout.pin
            showSymbols -> layout.symbols
            shifted -> layout.letters.uppercase()
            else -> layout.letters
        }
}

/**
 * The keyboard's rules, free of Android code. It only ever holds the layout: typed characters are
 * handed back to the caller and never kept.
 */
class KeyboardSession(private val shuffler: KeyShuffler = KeyShuffler()) {
    private var options = ShuffleOptions()
    private var stale = false

    var state = KeyboardState(FieldKind.PASSWORD, shuffler.next(false))
        private set

    /**
     * Call when a field opens. [continuing] means the app refreshed the field being typed in, so the
     * keys must not move under the user's fingers unless the entry was already finished.
     */
    fun open(kind: FieldKind, continuing: Boolean) {
        if (continuing && !stale && kind == state.kind) return
        state = KeyboardState(kind, shuffler.next(options.mixNumbers))
        stale = false
    }

    /** Call when an entry is submitted or the keyboard closes, so the layout is never reused. */
    fun finish() {
        stale = true
    }

    fun setOptions(new: ShuffleOptions) {
        val relayout = new.mixNumbers != options.mixNumbers
        options = new
        if (relayout) reshuffle()
    }

    fun reshuffle() {
        state = state.copy(layout = shuffler.next(options.mixNumbers))
    }

    /** Returns the character at [index] and applies what a tap does to the keyboard. */
    fun tap(index: Int): Char {
        val typed = state.keys[index]
        state = state.copy(shifted = false)
        afterTap()
        return typed
    }

    /** Space has a fixed position, but still counts as a tap. */
    fun space(): Char {
        afterTap()
        return ' '
    }

    fun toggleShift() {
        if (!state.showSymbols) state = state.copy(shifted = !state.shifted)
    }

    fun toggleSymbols() {
        state = state.copy(showSymbols = !state.showSymbols, shifted = false)
    }

    private fun afterTap() {
        if (options.afterEveryTap) reshuffle()
    }
}

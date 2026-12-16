package com.rankey.keyboard

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.rankey.core.FieldKind
import com.rankey.core.KeyboardSession
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class KeyboardPanelTest {
    @get:Rule val compose = createComposeRule()
    private val session = KeyboardSession()
    private val typed = StringBuilder()
    private val events = mutableListOf<KeyEvent>()
    private var state by mutableStateOf(session.state)

    private fun show(kind: FieldKind) {
        session.open(kind, continuing = false)
        state = session.state
        compose.setContent {
            KeyboardPanel(state, Settings(), "Done", {
                events += it
                when (it) {
                    is KeyEvent.Character -> typed.append(session.tap(it.index))
                    KeyEvent.Shift -> session.toggleShift()
                    KeyEvent.Symbols -> session.toggleSymbols()
                    else -> Unit
                }
                state = session.state
            })
        }
    }

    private fun tap(label: String) = compose.onNodeWithText(label).performClick()

    @Test fun everyKeyTypesTheCharacterItShows() {
        show(FieldKind.PASSWORD)
        val letters = state.keys
        letters.forEach { tap(it.toString()) }
        tap("#+=")
        val symbols = state.keys
        symbols.forEach { tap(it.toString()) }
        assertEquals(letters + symbols, typed.toString())
    }

    @Test fun shiftTypesOneCapital() {
        show(FieldKind.PASSWORD)
        compose.onNodeWithContentDescription("Shift").performClick()
        tap("R")
        tap("k")
        assertEquals("Rk", typed.toString())
    }

    @Test fun pinPadShowsAllDigits() {
        show(FieldKind.PIN)
        "0123456789".forEach { compose.onNodeWithText(it.toString()).assertIsDisplayed() }
        "4071".forEach { tap(it.toString()) }
        assertEquals("4071", typed.toString())
    }

    @Test fun holdingDeleteRepeats() {
        show(FieldKind.PASSWORD)
        compose.onNodeWithContentDescription("Delete").performTouchInput {
            down(center)
            advanceEventTime(1_000)
            up()
        }
        assert(events.count { it == KeyEvent.Delete } >= 5) { "Deleted ${events.size} times" }
    }
}

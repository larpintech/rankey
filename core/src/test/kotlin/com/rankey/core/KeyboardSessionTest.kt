package com.rankey.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardSessionTest {
    private val session = KeyboardSession().apply { open(FieldKind.PASSWORD, continuing = false) }
    private val letters get() = session.state.layout.letters

    @Test fun openingAFieldAlwaysGivesANewLayout() {
        val first = letters
        session.open(FieldKind.PASSWORD, continuing = false)
        assertNotEquals(first, letters)
    }

    @Test fun keysStayPutWhileTyping() {
        val first = letters
        repeat(8) { assertEquals(first[it], session.tap(it)) }
        session.open(FieldKind.PASSWORD, continuing = true)
        assertEquals(first, letters)
    }

    @Test fun aFinishedLayoutIsNeverReused() {
        val first = letters
        session.finish()
        session.open(FieldKind.PASSWORD, continuing = true)
        assertNotEquals(first, letters)
    }

    @Test fun reshufflesAfterEveryTapWhenAsked() {
        session.setOptions(ShuffleOptions(afterEveryTap = true))
        val first = letters
        assertEquals(first[4], session.tap(4))
        assertNotEquals(first, letters)
    }

    @Test fun shiftAppliesToOneCharacter() {
        session.toggleShift()
        assertTrue(session.tap(letters.indexOf('q')) == 'Q')
        assertEquals('q', session.tap(letters.indexOf('q')))
    }

    @Test fun symbolsPageTypesSymbolsAndIgnoresShift() {
        session.toggleSymbols()
        session.toggleShift()
        assertEquals(session.state.layout.symbols[0], session.tap(0))
        assertTrue(session.state.showSymbols)
    }

    @Test fun pinFieldsUseTheNumberPad() {
        session.open(FieldKind.PIN, continuing = true)
        assertEquals(10, session.state.keys.length)
    }

    @Test fun turningOnMixingChangesTheLayoutAtOnce() {
        val first = letters
        session.setOptions(ShuffleOptions(mixNumbers = true))
        assertNotEquals(first, letters)
    }
}

package com.rankey.keyboard

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class IntroTest {
    @get:Rule val compose = createComposeRule()
    private var done = 0

    @Test fun finishesByItself() {
        compose.mainClock.autoAdvance = false
        compose.setContent { Intro { done++ } }
        compose.mainClock.advanceTimeBy(3_000)
        assertEquals(0, done)
        compose.mainClock.advanceTimeBy(1_000)
        assertEquals(1, done)
    }

    @Test fun tapSkips() {
        compose.mainClock.autoAdvance = false
        compose.setContent { Intro { done++ } }
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithContentDescription("Rankey").performClick()
        compose.mainClock.advanceTimeByFrame()
        assertEquals(1, done)
    }
}

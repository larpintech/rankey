@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.rankey.keyboard

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

val NearBlack = Color(0xFF1C1B18)
val Cream = Color(0xFFF3F0E6)
val Blue = Color(0xFF0CA5FF)
val Muted = Color(0xFF8C877A)

/** Muted blended into Near Black, for the dark keys. */
val DarkKey = Color(0xFF3E3B35)
val DarkAltKey = Color(0xFF5B5850)

private fun weight(w: Int) = Font(
    R.font.atkinson_next,
    FontWeight(w),
    variationSettings = FontVariation.Settings(FontVariation.weight(w)),
)

val Atkinson = FontFamily(weight(400), weight(600), weight(700), weight(800))

@Composable
fun Label(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    size: TextUnit = 16.sp,
    weight: Int = 400,
    tight: Boolean = false,
    maxLines: Int = Int.MAX_VALUE,
) = BasicText(
    text = text,
    modifier = modifier,
    maxLines = maxLines,
    style = TextStyle(
        color = color,
        fontFamily = Atkinson,
        fontSize = size,
        fontWeight = FontWeight(weight),
        lineHeight = if (tight) 1.05.em else 1.35.em,
        letterSpacing = if (tight) (-0.02).em else 0.em,
    ),
)

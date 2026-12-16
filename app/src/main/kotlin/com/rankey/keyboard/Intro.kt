package com.rankey.keyboard

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos

// The logo, in the same 108-unit space as ic_launcher_foreground.xml. Keep the two in step.
private val KeySize = Size(13f, 18f)
private val KeySpots = listOf(33f, 57f).flatMap { y -> listOf(29.5f, 47.5f, 65.5f).map { x -> Offset(x, y) } }
private val LogoColors = listOf(Cream, DarkAltKey, DarkAltKey, Cream, Blue, Cream)
private const val KEY_SHAPE =
    "M54,59.1a3.4,3.4 0 1 1 0,6.8a3.4,3.4 0 1 1 0,-6.8zM54,61a1.5,1.5 0 1 0 0,3a1.5,1.5 0 1 0 0,-3z"
private const val KEY_STEM = "M53,65.4h2v2.5h2.4v1.7h-2.4v1.1h2.4v1.7h-4.4z"

// The timeline, in milliseconds.
private const val SHUFFLES = 5
private const val FIRST_SHUFFLE = 500f
private const val SHUFFLE_EVERY = 400f
private const val LINKS = 2_500f
private const val KEY = 2_780f
private const val LENGTH = 3_700

private val Overshoot = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)

private fun part(time: Float, start: Float, length: Float) = ((time - start) / length).coerceIn(0f, 1f)

/** First launch only: six keys shuffle, then settle into the logo. A tap skips it. */
@Composable
fun Intro(onDone: () -> Unit) {
    val done by rememberUpdatedState(onDone)
    val clock = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        // Go straight to the app when the user has turned animations off.
        if (ValueAnimator.areAnimatorsEnabled()) {
            clock.animateTo(LENGTH.toFloat(), tween(LENGTH, easing = LinearEasing))
        }
        done()
    }

    // The last face is the logo itself: its own colours, and no characters.
    val colors = remember { List(SHUFFLES) { LogoColors.shuffled() } + listOf(LogoColors) }
    val measurer = rememberTextMeasurer(cacheSize = SHUFFLES * 6)
    val fontSize = with(LocalDensity.current) { 30.dp.toSp() }
    val letters = remember(measurer, fontSize) {
        val style = TextStyle(fontFamily = Atkinson, fontSize = fontSize, fontWeight = FontWeight(700))
        List(SHUFFLES) { HERO_POOL.toList().shuffled().take(6).map { measurer.measure(it.toString(), style) } }
    }
    val keyShape = remember {
        listOf(KEY_SHAPE, KEY_STEM).map { data ->
            PathParser().parsePathString(data).toPath().apply { fillType = PathFillType.EvenOdd }
        }
    }

    Box(
        Modifier.fillMaxSize().background(NearBlack)
            .clickable(interactionSource = null, indication = null, onClickLabel = "Skip") { done() }
            .semantics { contentDescription = "Rankey" },
        Alignment.Center,
    ) {
        Canvas(Modifier.size(260.dp)) {
            val time = clock.value
            val unit = size.width / 72f
            fun x(value: Float) = (value - 18f) * unit
            fun y(value: Float) = (value - 18f) * unit

            // Links grow out from the top of the L to its end.
            fun link(order: Int) = FastOutSlowInEasing.transform(part(time, LINKS + order * 110f, 160f))
            drawRect(Cream, Offset(x(33.5f), y(50f)), Size(5f * unit, 8f * link(0) * unit))
            drawRect(Cream, Offset(x(41.5f), y(63.5f)), Size(7f * link(1) * unit, 5f * unit))
            drawRect(Cream, Offset(x(59.5f), y(63.5f)), Size(7f * link(2) * unit, 5f * unit))

            KeySpots.forEachIndexed { index, spot ->
                val flips = (0 until SHUFFLES).sumOf {
                    FastOutSlowInEasing.transform(
                        part(time, FIRST_SHUFFLE + it * SHUFFLE_EVERY + index * 35f, 280f),
                    ).toDouble()
                }.toFloat()
                val face = (flips + 0.5f).toInt()
                val entrance = Overshoot.transform(part(time, index * 45f, 260f))
                val topLeft = Offset(x(spot.x), y(spot.y))
                val keySize = KeySize * unit
                val center = topLeft + Offset(keySize.width / 2, keySize.height / 2)
                scale(entrance, entrance * abs(cos(flips * PI.toFloat())), center) {
                    drawRoundRect(colors[face][index], topLeft, keySize, CornerRadius(5.5f * unit))
                    letters.getOrNull(face)?.get(index)?.let { text ->
                        val ink = if (colors[face][index] == DarkAltKey) Cream else NearBlack
                        drawText(text, ink, center - Offset(text.size.width / 2f, text.size.height / 2f))
                    }
                }
            }

            val key = Overshoot.transform(part(time, KEY, 340f))
            if (key > 0f) withTransform({
                scale(unit, unit, Offset.Zero)
                translate(-18f, -18f)
                rotate((1f - key) * -90f, Offset(54f, 66f))
                scale(key, key, Offset(54f, 66f))
            }) { keyShape.forEach { drawPath(it, NearBlack) } }
        }
    }
}

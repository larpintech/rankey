package com.rankey.keyboard

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventTimeoutCancellationException
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.rankey.core.FieldKind
import com.rankey.core.KeyboardState

sealed interface KeyEvent {
    data class Character(val index: Int) : KeyEvent
    data object Space : KeyEvent
    data object Delete : KeyEvent
    data object Shift : KeyEvent
    data object Symbols : KeyEvent
    data object Shuffle : KeyEvent
    data object Done : KeyEvent
    data object OpenSettings : KeyEvent
    data object SwitchKeyboard : KeyEvent
}

private const val REVEAL_MS = 280

private val Gap = 5.dp
private val RowGap = 7.dp

@Composable
fun KeyboardPanel(
    state: KeyboardState,
    settings: Settings,
    doneLabel: String,
    onEvent: (KeyEvent) -> Unit,
    modifier: Modifier = Modifier,
    shuffles: Int = 0,
) {
    // Only the labels animate, and only while drawing. Every key can be tapped from the first frame.
    val reveal = remember(shuffles) { Animatable(0f) }
    LaunchedEffect(reveal) { reveal.animateTo(1f, tween(REVEAL_MS, easing = LinearEasing)) }
    val spin by animateFloatAsState(shuffles * 180f, tween(350), label = "shuffle")
    val config = LocalConfiguration.current
    val short = config.screenHeightDp < 480
    val keyHeight = when {
        short -> 34.dp
        settings[Setting.TALL_KEYS] -> 54.dp
        else -> 46.dp
    }
    val colors = if (settings[Setting.DARK_KEYS]) KeyColors(DarkKey, DarkAltKey, Cream) else KeyColors(Cream, Muted, NearBlack)

    Column(
        modifier.fillMaxWidth().background(NearBlack),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.widthIn(max = 720.dp).padding(horizontal = 6.dp)) {
            Row(Modifier.height(if (short) 44.dp else 50.dp), verticalAlignment = Alignment.CenterVertically) {
                Label("Rankey", Cream, Modifier.weight(1f).padding(start = 8.dp), 15.sp, 700)
                BarButton("Shuffle", R.drawable.ic_shuffle, iconFirst = true, rotation = { spin }) { onEvent(KeyEvent.Shuffle) }
                BarButton(null, R.drawable.ic_settings, "Rankey settings") { onEvent(KeyEvent.OpenSettings) }
            }
            if (state.kind == FieldKind.PIN) {
                PinPad(state, settings, colors, if (short) 40.dp else 58.dp, doneLabel, reveal::value, onEvent)
            } else {
                Letters(state, settings, colors, keyHeight, doneLabel, reveal::value, onEvent)
            }
            Row(Modifier.fillMaxWidth().height(48.dp), Arrangement.End, Alignment.CenterVertically) {
                BarButton("Switch keyboard", R.drawable.ic_keyboard) { onEvent(KeyEvent.SwitchKeyboard) }
            }
        }
    }
}

/** Turns overall [progress] into one key's progress, with [order] running from 0 (first) to 1 (last). */
private fun staggered(progress: Float, order: Float) = (progress * 2f - order).coerceIn(0f, 1f)

private class KeyColors(val key: Color, val alt: Color, val ink: Color)

@Composable
private fun Letters(
    state: KeyboardState,
    settings: Settings,
    colors: KeyColors,
    height: Dp,
    doneLabel: String,
    reveal: () -> Float,
    onEvent: (KeyEvent) -> Unit,
) {
    val keys = state.keys
    val enlarge = settings[Setting.ENLARGE]

    @Composable
    fun RowScope.characters(range: IntRange) = range.forEach { i ->
        Key(
            keys[i].toString(), colors.key, colors.ink, Modifier.weight(1f),
            enlarge = enlarge, reveal = { staggered(reveal(), i / 35f) },
        ) { onEvent(KeyEvent.Character(i)) }
    }
    Column(verticalArrangement = Arrangement.spacedBy(RowGap)) {
        KeyRow(height) { characters(0..9) }
        KeyRow(height) { characters(10..19) }
        KeyRow(height) {
            Spacer(Modifier.weight(0.42f))
            characters(20..28)
            Spacer(Modifier.weight(0.42f))
        }
        KeyRow(height) {
            val on = state.shifted
            IconKey(
                R.drawable.ic_shift,
                if (on) "Shift, on" else "Shift",
                if (on) Blue else colors.alt,
                if (on) NearBlack else colors.ink,
                Modifier.weight(1.55f).alpha(if (state.showSymbols) 0.4f else 1f),
            ) { onEvent(KeyEvent.Shift) }
            characters(29..35)
            DeleteKey(colors, Modifier.weight(1.55f)) { onEvent(KeyEvent.Delete) }
        }
        KeyRow(height) {
            Key(if (state.showSymbols) "abc" else "#+=", colors.alt, colors.ink, Modifier.width(72.dp), size = 16) { onEvent(KeyEvent.Symbols) }
            Key("space", colors.key, colors.ink, Modifier.weight(1f), size = 15) { onEvent(KeyEvent.Space) }
            Key(doneLabel, Blue, NearBlack, Modifier.width(88.dp), size = 16, weight = 700) { onEvent(KeyEvent.Done) }
        }
    }
}

@Composable
private fun PinPad(
    state: KeyboardState,
    settings: Settings,
    colors: KeyColors,
    height: Dp,
    doneLabel: String,
    reveal: () -> Float,
    onEvent: (KeyEvent) -> Unit,
) {
    @Composable
    fun RowScope.digit(i: Int) = Key(
        state.keys[i].toString(), colors.key, colors.ink, Modifier.weight(1f),
        size = 30, radius = 28, enlarge = settings[Setting.ENLARGE],
        reveal = { staggered(reveal(), i / 9f) },
    ) { onEvent(KeyEvent.Character(i)) }

    Column(verticalArrangement = Arrangement.spacedBy(RowGap)) {
        for (row in 0..2) KeyRow(height, RowGap) { for (i in 0..2) digit(row * 3 + i) }
        KeyRow(height, RowGap) {
            DeleteKey(colors, Modifier.weight(1f), radius = 28) { onEvent(KeyEvent.Delete) }
            digit(9)
            Key(doneLabel, Blue, NearBlack, Modifier.weight(1f), size = 17, weight = 700, radius = 28) { onEvent(KeyEvent.Done) }
        }
    }
}

@Composable
private fun KeyRow(height: Dp, gap: Dp = Gap, content: @Composable RowScope.() -> Unit) =
    Row(Modifier.fillMaxWidth().height(height), Arrangement.spacedBy(gap), content = content)

/** A key label keeps its size when the system font is enlarged, because the key cannot grow. */
@Composable
private fun KeyLabel(text: String, ink: Color, size: Int, weight: Int) {
    val scale = LocalDensity.current.fontScale
    Label(text, ink, size = (size / scale).sp, weight = weight, maxLines = 1)
}

@Composable
private fun Key(
    text: String,
    fill: Color,
    ink: Color,
    modifier: Modifier,
    size: Int = 22,
    weight: Int = 600,
    radius: Int = 16,
    enlarge: Boolean = false,
    reveal: () -> Float = { 1f },
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (!pressed) 1f else if (enlarge) 1.35f else 0.92f,
        tween(if (pressed) 40 else 140),
        label = "press",
    )
    Box(
        modifier
            .fillMaxHeight()
            .zIndex(if (enlarge && pressed) 1f else 0f)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(radius.dp))
            .background(fill)
            .alpha(if (pressed) 0.6f else 1f)
            .clickable(source, indication = null, role = Role.Button, onClick = onClick),
        Alignment.Center,
    ) {
        Box(
            Modifier.graphicsLayer {
                val shown = reveal()
                alpha = shown
                scaleX = 0.4f + 0.6f * shown
                scaleY = scaleX
            },
        ) { KeyLabel(text, ink, size, weight) }
    }
}

@Composable
private fun IconKey(@DrawableRes icon: Int, label: String, fill: Color, ink: Color, modifier: Modifier, onClick: () -> Unit) = Box(
    modifier
        .fillMaxHeight()
        .clip(RoundedCornerShape(16.dp))
        .background(fill)
        .clickable(role = Role.Button, interactionSource = null, indication = null, onClick = onClick)
        .semantics { contentDescription = label },
    Alignment.Center,
) { Icon(icon, ink) }

/** Deletes on touch, then keeps deleting while held. */
@Composable
private fun DeleteKey(colors: KeyColors, modifier: Modifier, radius: Int = 16, onDelete: () -> Unit) {
    val delete by rememberUpdatedState(onDelete)
    Box(
        modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(radius.dp))
            .background(colors.alt)
            .semantics {
                contentDescription = "Delete"
                role = Role.Button
                onClick { delete(); true }
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown()
                    delete()
                    var wait = 400L
                    while (true) {
                        val released = try {
                            withTimeout(wait) { waitForUpOrCancellation() }
                            true
                        } catch (_: PointerEventTimeoutCancellationException) {
                            false
                        }
                        if (released) break
                        delete()
                        wait = 60L
                    }
                }
            },
        Alignment.Center,
    ) { Icon(R.drawable.ic_delete, colors.ink) }
}

@Composable
private fun BarButton(
    text: String?,
    @DrawableRes icon: Int,
    description: String? = null,
    iconFirst: Boolean = false,
    rotation: () -> Float = { 0f },
    onClick: () -> Unit,
) = Row(
    Modifier
        .height(44.dp)
        .widthIn(min = 44.dp)
        .clip(RoundedCornerShape(22.dp))
        .clickable(role = Role.Button, interactionSource = null, indication = null, onClick = onClick)
        .semantics { if (description != null) contentDescription = description }
        .padding(horizontal = 10.dp),
    Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
    Alignment.CenterVertically,
) {
    if (iconFirst) Box(Modifier.graphicsLayer { rotationX = rotation() }) { Icon(icon, Cream, 20.dp) }
    if (text != null) KeyLabel(text, Cream, 15, 600)
    if (!iconFirst) Icon(icon, Cream)
}

@Composable
fun Icon(@DrawableRes icon: Int, tint: Color, size: Dp = 23.dp) =
    Image(painterResource(icon), contentDescription = null, Modifier.size(size), colorFilter = ColorFilter.tint(tint))

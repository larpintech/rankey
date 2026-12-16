package com.rankey.keyboard

import android.animation.ValueAnimator
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Card = RoundedCornerShape(28.dp)

@Composable
fun SetupScreen(enabled: Boolean, onToggle: () -> Unit, onTry: () -> Unit, onSettings: () -> Unit) {
    Box(Modifier.fillMaxSize().background(NearBlack)) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                HeroKeys()
                Column(Modifier.padding(horizontal = 24.dp, vertical = 18.dp), Arrangement.spacedBy(12.dp)) {
                    Label("Same password. New keys every time.", Cream, Modifier.semantics { heading() }, 40.sp, 800, tight = true)
                    Label("Only for passwords and PINs. Your usual keyboard stays in charge of everything else.", Cream)
                    Label("No internet access. Nothing you type is saved.", Cream)
                }
            }
            Column(Modifier.padding(horizontal = 24.dp, vertical = 16.dp), Arrangement.spacedBy(14.dp)) {
                Row(
                    Modifier.fillMaxWidth().clip(Card).border(2.dp, Muted, Card)
                        .toggleable(enabled, role = Role.Switch) { onToggle() }
                        .padding(start = 20.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
                    Arrangement.spacedBy(12.dp),
                    Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Label(if (enabled) "Rankey is on" else "Turn on Rankey", Cream, size = 18.sp, weight = 700)
                        Label("Opens Android’s keyboard settings", Muted, size = 15.sp)
                    }
                    Switch(enabled)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Pill("Try it out", Modifier.weight(1f), Blue, NearBlack, onClick = onTry)
                    Pill("Settings", Modifier, Color.Transparent, Cream, border = true, onClick = onSettings)
                }
            }
        }
    }
}

internal const val HERO_POOL = "abcdefghjkmnpqrstuvwxyz23456789"

private class HeroFace(val characters: List<Char>, val blue: Set<Int>)

/** One blue key in each row of ten, kept to the positions a phone shows. */
private fun heroFace() = HeroFace(
    HERO_POOL.toList().shuffled().take(30),
    (0..2).map { it * 10 + (1..5).random() }.toSet(),
)

/** Three rows of oversized keys that flip to new characters every few seconds. Decoration only. */
@Composable
private fun HeroKeys() {
    var front by remember { mutableStateOf(heroFace()) }
    var back by remember { mutableStateOf(heroFace()) }
    val flip = remember { Animatable(0f) }
    // A composition scope, because animations need its frame clock.
    val scope = rememberCoroutineScope()
    LifecycleResumeEffect(Unit) {
        val loop = scope.launch {
            // Stay still when the user has turned animations off.
            while (ValueAnimator.areAnimatorsEnabled()) {
                delay(2_200)
                flip.animateTo(1f, tween(900, easing = LinearEasing))
                front = back
                flip.snapTo(0f)
                back = heroFace()
            }
        }
        onPauseOrDispose { loop.cancel() }
    }
    Column(
        Modifier.fillMaxWidth().clipToBounds().padding(top = 16.dp).clearAndSetSemantics {},
        Arrangement.spacedBy(10.dp),
    ) {
        listOf(-34, -4, -52).forEachIndexed { row, shift ->
            Row(
                Modifier.wrapContentWidth(Alignment.Start, unbounded = true).requiredWidth(700.dp).offset(x = shift.dp),
                Arrangement.spacedBy(10.dp),
            ) {
                for (column in 0..9) {
                    HeroKey(front, back, row * 10 + column) { (flip.value * 2f - (column + row) / 11f).coerceIn(0f, 1f) }
                }
            }
        }
    }
}

@Composable
private fun HeroKey(front: HeroFace, back: HeroFace, index: Int, turn: () -> Float) {
    val flipped by remember { derivedStateOf { turn() >= 0.5f } }
    val face = if (flipped) back else front
    Box(
        Modifier.size(60.dp, 66.dp)
            .graphicsLayer {
                val t = turn()
                rotationX = if (t < 0.5f) t * 180f else (t - 1f) * 180f
            }
            .background(if (index in face.blue) Blue else Cream, RoundedCornerShape(24.dp)),
        Alignment.Center,
    ) { Label(face.characters[index].toString(), NearBlack, size = 28.sp, weight = 700) }
}

@Composable
fun SettingsScreen(settings: Settings, version: String, onChange: (Setting, Boolean) -> Unit, onBack: () -> Unit) {
    Box(Modifier.fillMaxSize().background(NearBlack), Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 600.dp).safeDrawingPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BackButton(Cream, onBack)
                Label("Settings", Cream, Modifier.semantics { heading() }, 32.sp, 800, tight = true)
            }
            Spacer(Modifier.height(12.dp))
            Column(Modifier.fillMaxWidth().background(Blue, Card).padding(horizontal = 20.dp, vertical = 16.dp)) {
                Label("New layout every time", NearBlack, size = 18.sp, weight = 700)
                Label("Keys shuffle whenever a password or PIN field opens. This is always on.", NearBlack, size = 15.sp)
            }
            SettingGroups.forEach { (title, items) ->
                Label(
                    title, Cream,
                    Modifier.padding(start = 20.dp, top = 18.dp, bottom = 8.dp).semantics { heading() }, weight = 700,
                )
                Column(Modifier.clip(Card).border(1.dp, Muted, Card).padding(vertical = 6.dp)) {
                    items.forEach { item ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 60.dp)
                                .toggleable(settings[item], role = Role.Switch) { onChange(item, it) }
                                .padding(horizontal = 20.dp, vertical = 8.dp),
                            Arrangement.spacedBy(14.dp),
                            Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Label(item.title, Cream, weight = 700)
                                Label(item.help, Muted, size = 14.sp)
                            }
                            Switch(settings[item])
                        }
                    }
                }
            }
            Column(
                Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 12.dp),
                Arrangement.spacedBy(2.dp),
                Alignment.CenterHorizontally,
            ) {
                Label("Version $version", Muted, size = 14.sp)
                Label("Made with ❤️ by Larpintech", Cream, size = 15.sp, weight = 600)
            }
        }
    }
}

/** A sign-in form that goes nowhere, for trying the keyboard safely. */
@Composable
fun TryScreen(enabled: Boolean, onSwitch: () -> Unit, onBack: () -> Unit) {
    var pin by remember { mutableStateOf(false) }
    // Kept in memory only: deliberately not saved across screens or restarts.
    var text by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val signIn = {
        message = if (text.isEmpty()) "Enter a made-up ${if (pin) "PIN" else "password"} first." else "Signed in. Open the field again to see a new layout."
        if (text.isNotEmpty()) {
            text = ""
            focusManager.clearFocus()
        }
    }
    LaunchedEffect(pin) { focus.requestFocus() }

    Box(Modifier.fillMaxSize().background(Cream), Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 600.dp).safeDrawingPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 14.dp),
            Arrangement.spacedBy(14.dp),
        ) {
            Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                BackButton(NearBlack, onBack)
                Row(Modifier.clip(CircleShape).border(1.dp, Muted, CircleShape)) {
                    listOf("Password" to false, "PIN" to true).forEach { (name, isPin) ->
                        val on = pin == isPin
                        Box(
                            Modifier.background(if (on) NearBlack else Color.Transparent)
                                .selectable(on, role = Role.Tab) { pin = isPin; text = ""; message = "" }
                                .heightIn(min = 44.dp).padding(horizontal = 18.dp),
                            Alignment.Center,
                        ) { Label(name, if (on) Cream else NearBlack, size = 15.sp, weight = 600) }
                    }
                }
            }
            Label("Sample sign-in", NearBlack, Modifier.semantics { heading() }, 28.sp, 800, tight = true)
            Label("This form goes nowhere. Use a made-up ${if (pin) "PIN" else "password"}.", NearBlack, size = 15.sp)
            Row(
                Modifier.fillMaxWidth().border(2.dp, NearBlack, RoundedCornerShape(20.dp)).heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BasicTextField(
                    value = text,
                    onValueChange = { text = it; message = "" },
                    modifier = Modifier.weight(1f).padding(start = 16.dp).focusRequester(focus)
                        .semantics { contentDescription = if (pin) "PIN" else "Password" },
                    textStyle = TextStyle(NearBlack, 20.sp, fontFamily = Atkinson),
                    singleLine = true,
                    cursorBrush = SolidColor(NearBlack),
                    keyboardOptions = KeyboardOptions(
                        autoCorrectEnabled = false,
                        keyboardType = if (pin) KeyboardType.NumberPassword else KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { signIn() }),
                    visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                    decorationBox = { field ->
                        Box(contentAlignment = Alignment.CenterStart) {
                            if (text.isEmpty()) Label(if (pin) "PIN" else "Password", Muted, size = 20.sp)
                            field()
                        }
                    },
                )
                Box(
                    Modifier.clip(CircleShape).clickable(role = Role.Button) { visible = !visible }
                        .heightIn(min = 48.dp).padding(horizontal = 16.dp),
                    Alignment.Center,
                ) { Label(if (visible) "Hide" else "Show", NearBlack, size = 15.sp, weight = 600) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Pill("Sign in", Modifier.weight(1f), NearBlack, Cream, onClick = signIn)
                Pill("Switch keyboard", Modifier.weight(1.3f), Blue, NearBlack, onClick = onSwitch)
            }
            val hint = if (enabled) "Tap Switch keyboard and choose Rankey." else "Turn on Rankey first, on the previous screen."
            Crossfade(message.ifEmpty { hint }, label = "message") { Label(it, NearBlack, size = 15.sp) }
        }
    }
}

@Composable
private fun Pill(text: String, modifier: Modifier, fill: Color, ink: Color, border: Boolean = false, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.95f else 1f, tween(120), label = "press")
    Box(
        modifier.graphicsLayer { scaleX = scale; scaleY = scale }.heightIn(min = 56.dp).clip(Card).background(fill)
            .then(if (border) Modifier.border(2.dp, Muted, Card) else Modifier)
            .clickable(source, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        Alignment.Center,
    ) { Label(text, ink, size = 17.sp, weight = 700) }
}

@Composable
private fun BackButton(tint: Color, onClick: () -> Unit) = Box(
    Modifier.offset(x = (-12).dp).size(48.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick)
        .semantics { contentDescription = "Back" },
    Alignment.Center,
) { Icon(R.drawable.ic_back, tint) }

@Composable
private fun Switch(on: Boolean) {
    val track by animateColorAsState(if (on) Blue else Muted, tween(180), label = "track")
    val knob by animateFloatAsState(if (on) 1f else 0f, spring(dampingRatio = 0.65f, stiffness = 700f), label = "knob")
    Box(
        Modifier.size(56.dp, 32.dp).drawBehind { drawRoundRect(track, cornerRadius = CornerRadius(size.height / 2)) }.padding(4.dp),
    ) {
        Box(Modifier.graphicsLayer { translationX = knob * 24.dp.toPx() }.size(24.dp).background(NearBlack, CircleShape))
    }
}

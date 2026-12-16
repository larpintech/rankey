package com.rankey.keyboard

import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.text.InputType
import android.view.HapticFeedbackConstants
import android.view.KeyEvent as AndroidKeyEvent
import android.view.View
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.rankey.core.FieldKind
import com.rankey.core.KeyboardSession
import kotlinx.coroutines.launch

/** The password keyboard. Typed characters go straight to the app being typed in and are not kept. */
class RankeyIme : InputMethodService(), LifecycleOwner, SavedStateRegistryOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedState = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry get() = savedState.savedStateRegistry

    private val session = KeyboardSession()
    private var keyboard by mutableStateOf(session.state)
    private var settings by mutableStateOf(Settings())
    private var doneLabel by mutableStateOf("Done")

    /** Goes up for each new layout that should animate in. Reshuffling after a tap stays instant. */
    private var shuffles by mutableIntStateOf(0)

    /** The last password or PIN field served, used to tell when the user has moved on from it. */
    private var lastSecretField: String? = null

    override fun onCreate() {
        super.onCreate()
        savedState.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        applyScreenshotBlock()
        lifecycleScope.launch {
            SettingsStore(this@RankeyIme).settings.collect {
                settings = it
                session.setOptions(it.shuffle)
                keyboard = session.state
                applyScreenshotBlock()
            }
        }
    }

    override fun onCreateInputView(): View {
        window.window?.decorView?.let {
            it.setViewTreeLifecycleOwner(this)
            it.setViewTreeSavedStateRegistryOwner(this)
        }
        return ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                KeyboardPanel(
                    keyboard, settings, doneLabel, ::onKey,
                    shuffles = shuffles,
                    modifier = Modifier.background(NearBlack).windowInsetsPadding(WindowInsets.navigationBars),
                )
            }
        }
    }

    /** The full-screen landscape editor would show the password field in our own window. */
    override fun onEvaluateFullscreenMode() = false

    override fun onStartInputView(info: EditorInfo, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        val field = "${info.packageName}/${info.fieldId}"
        if (info.isSecret) {
            lastSecretField = field
        } else if (lastSecretField != null && settings[Setting.SWITCH_BACK] &&
            (lastSecretField != field || info.initialSelEnd <= 0)
        ) {
            // The user finished a password and moved to an ordinary field. "Show password" can also turn
            // the same field into an ordinary one, so stay if it already holds text. Field IDs alone
            // are not enough: Compose apps and web pages report the same ID for every field.
            lastSecretField = null
            if (switchToPreviousInputMethod()) return
        }
        doneLabel = when (info.action) {
            EditorInfo.IME_ACTION_NEXT -> "Next"
            EditorInfo.IME_ACTION_GO -> "Go"
            else -> "Done"
        }
        val before = session.state.layout
        session.open(info.kind, continuing = restarting)
        if (session.state.layout !== before) shuffles++
        keyboard = session.state
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        session.finish()
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        }
    }

    override fun onDestroy() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        super.onDestroy()
    }

    private fun onKey(event: KeyEvent) {
        when (event) {
            is KeyEvent.Character -> type(session.tap(event.index))
            KeyEvent.Space -> type(session.space())
            KeyEvent.Delete -> sendDownUpKeyEvents(AndroidKeyEvent.KEYCODE_DEL)
            KeyEvent.Shift -> session.toggleShift()
            KeyEvent.Symbols -> session.toggleSymbols()
            KeyEvent.Shuffle -> {
                session.reshuffle()
                shuffles++
            }
            KeyEvent.Done -> done()
            KeyEvent.SwitchKeyboard -> getSystemService(InputMethodManager::class.java).showInputMethodPicker()
            KeyEvent.OpenSettings -> startActivity(
                Intent(this, MainActivity::class.java)
                    .setAction(MainActivity.ACTION_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
        keyboard = session.state
        feedback()
    }

    private fun type(character: Char) {
        currentInputConnection?.commitText(character.toString(), 1)
    }

    private fun done() {
        val action = currentInputEditorInfo?.action ?: EditorInfo.IME_ACTION_NONE
        session.finish()
        if (action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
            currentInputConnection?.performEditorAction(action)
        }
        // "Next" usually leads to another field, so stay: onStartInputView leaves if it isn't secret.
        if (action == EditorInfo.IME_ACTION_NEXT) return
        requestHideSelf(0)
        if (settings[Setting.SWITCH_BACK]) {
            lastSecretField = null
            switchToPreviousInputMethod()
        }
    }

    private fun feedback() {
        if (settings[Setting.VIBRATE]) {
            window.window?.decorView?.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
        if (settings[Setting.SOUND]) {
            // One sound for every key, so the sound itself never says which key it was.
            getSystemService(AudioManager::class.java).playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD, 0.5f)
        }
    }

    private fun applyScreenshotBlock() {
        val flag = if (settings[Setting.BLOCK_SCREENSHOTS]) WindowManager.LayoutParams.FLAG_SECURE else 0
        window?.window?.setFlags(flag, WindowManager.LayoutParams.FLAG_SECURE)
    }
}

private val EditorInfo.action: Int
    get() = if (imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION != 0) {
        EditorInfo.IME_ACTION_NONE
    } else {
        imeOptions and EditorInfo.IME_MASK_ACTION
    }

private val EditorInfo.isSecret: Boolean
    get() {
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        return when (inputType and InputType.TYPE_MASK_CLASS) {
            InputType.TYPE_CLASS_NUMBER -> variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
            InputType.TYPE_CLASS_TEXT -> variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            else -> false
        }
    }

private val EditorInfo.kind: FieldKind
    get() = when (inputType and InputType.TYPE_MASK_CLASS) {
        InputType.TYPE_CLASS_NUMBER, InputType.TYPE_CLASS_PHONE -> FieldKind.PIN
        else -> FieldKind.PASSWORD
    }

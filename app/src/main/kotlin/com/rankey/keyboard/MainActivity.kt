package com.rankey.keyboard

import android.content.Intent
import android.os.Bundle
import android.provider.Settings as SystemSettings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch

enum class Screen { SETUP, TRY, SETTINGS }

class MainActivity : ComponentActivity() {
    private var settingsRequests by mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(0), SystemBarStyle.dark(0))
        if (savedInstanceState == null && intent.action == ACTION_SETTINGS) settingsRequests++
        val store = SettingsStore(this)
        val version = packageManager.getPackageInfo(packageName, 0).versionName.orEmpty()
        setContent {
            var screen by rememberSaveable { mutableStateOf(Screen.SETUP) }
            var enabled by remember { mutableStateOf(isRankeyEnabled()) }
            val settings by store.settings.collectAsStateWithLifecycle(Settings())
            val scope = rememberCoroutineScope()
            // Null until read from storage, so neither the intro nor the app flashes up by mistake.
            val introSeen by store.introSeen.collectAsStateWithLifecycle(null)
            // Opening Settings from the keyboard goes straight there; the intro waits for a normal launch.
            var introOver by rememberSaveable { mutableStateOf(settingsRequests > 0) }

            LifecycleResumeEffect(Unit) {
                enabled = isRankeyEnabled()
                onPauseOrDispose {}
            }
            LaunchedEffect(settingsRequests) {
                if (settingsRequests > 0) {
                    introOver = true
                    screen = Screen.SETTINGS
                }
            }
            LaunchedEffect(screen) {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = screen == Screen.TRY
                    isAppearanceLightNavigationBars = screen == Screen.TRY
                }
            }
            BackHandler(screen != Screen.SETUP) { screen = Screen.SETUP }

            val playIntro = if (introOver) false else !(introSeen ?: return@setContent)
            Crossfade(playIntro, animationSpec = tween(320), label = "intro") { intro -> if (intro) Intro {
                introOver = true
                scope.launch { store.markIntroSeen() }
            } else AnimatedContent(
                screen,
                transitionSpec = {
                    // Forward slides in from the right, back from the left.
                    val from = if (targetState == Screen.SETUP) -1 else 1
                    (slideInHorizontally(tween(260)) { from * it / 4 } + fadeIn(tween(200))) togetherWith
                        (slideOutHorizontally(tween(260)) { -from * it / 4 } + fadeOut(tween(140)))
                },
                label = "screen",
            ) { shown -> when (shown) {
                Screen.SETUP -> SetupScreen(
                    enabled,
                    onToggle = { startActivity(Intent(SystemSettings.ACTION_INPUT_METHOD_SETTINGS)) },
                    onTry = { screen = Screen.TRY },
                    onSettings = { screen = Screen.SETTINGS },
                )
                Screen.TRY -> TryScreen(
                    enabled,
                    onSwitch = { getSystemService(InputMethodManager::class.java).showInputMethodPicker() },
                    onBack = { screen = Screen.SETUP },
                )
                Screen.SETTINGS -> SettingsScreen(
                    settings,
                    version,
                    onChange = { setting, on -> scope.launch { store.set(setting, on) } },
                    onBack = { screen = Screen.SETUP },
                )
            } } }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == ACTION_SETTINGS) settingsRequests++
    }

    private fun isRankeyEnabled() =
        getSystemService(InputMethodManager::class.java).enabledInputMethodList.any { it.packageName == packageName }

    companion object {
        const val ACTION_SETTINGS = "com.rankey.keyboard.SETTINGS"
    }
}

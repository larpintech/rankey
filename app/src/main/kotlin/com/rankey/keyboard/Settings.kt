package com.rankey.keyboard

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStore
import com.rankey.core.ShuffleOptions
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/** Every switch in the app. These booleans, and whether the intro has played, are all Rankey ever stores. */
enum class Setting(val title: String, val help: String, val default: Boolean) {
    RESHUFFLE_EVERY_TAP("Reshuffle after every tap", "Hides repeated characters, but slower to type", false),
    MIX_NUMBERS("Mix numbers with other keys", "Hides which taps are numbers, but harder to scan", false),
    SWITCH_BACK("Switch back when done", "Returns to your usual keyboard", true),
    DARK_KEYS("Dark keys", "Swaps cream keys for dark ones", false),
    TALL_KEYS("Taller keys", "Easier to hit, but takes more space", false),
    VIBRATE("Vibrate on tap", "Off is safer, as vibration can give clues", false),
    SOUND("Key sounds", "Off is safer near microphones", false),
    ENLARGE("Enlarge pressed keys", "Off is safer if someone can see your screen", false),
    BLOCK_SCREENSHOTS("Block screenshots", "Hides the keyboard from screen capture", true);

    val key = booleanPreferencesKey(name.lowercase())
}

val SettingGroups = listOf(
    "Shuffling" to listOf(Setting.RESHUFFLE_EVERY_TAP, Setting.MIX_NUMBERS),
    "Keyboard" to listOf(Setting.SWITCH_BACK, Setting.DARK_KEYS, Setting.TALL_KEYS),
    "Privacy" to listOf(Setting.VIBRATE, Setting.SOUND, Setting.ENLARGE, Setting.BLOCK_SCREENSHOTS),
)

@JvmInline
value class Settings(private val on: Set<Setting> = Setting.entries.filter { it.default }.toSet()) {
    operator fun get(setting: Setting) = setting in on

    val shuffle get() = ShuffleOptions(this[Setting.RESHUFFLE_EVERY_TAP], this[Setting.MIX_NUMBERS])
}

private val IntroSeen = booleanPreferencesKey("intro_seen")

private val Context.store by preferencesDataStore("settings")

class SettingsStore(context: Context) {
    private val store = context.applicationContext.store

    private val saved = store.data.catch { if (it is IOException) emit(emptyPreferences()) else throw it }

    val introSeen: Flow<Boolean> = saved.map { it[IntroSeen] ?: false }

    val settings: Flow<Settings> = saved
        .map { prefs: Preferences -> Settings(Setting.entries.filter { prefs[it.key] ?: it.default }.toSet()) }

    suspend fun set(setting: Setting, on: Boolean) {
        store.edit { it[setting.key] = on }
    }

    suspend fun markIntroSeen() {
        store.edit { it[IntroSeen] = true }
    }
}

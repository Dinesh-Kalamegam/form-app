package com.example.form

import android.content.Context
import android.content.pm.ActivityInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

enum class Orientation(val label: String, val requested: Int) {
    DEVICE("Follow device", ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED),
    PORTRAIT("Portrait", ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT),
    LANDSCAPE("Landscape", ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE),
}

data class ScreensaverSettings(
    val showDate: Boolean = true,
    val orientation: Orientation = Orientation.DEVICE,
    val animation: Boolean = true,
    val bright: Boolean = false,
    val shuffle: Boolean = false,
)

private const val SHOW_DATE = "show_date"
private const val ORIENTATION = "orientation"
private const val ANIMATION = "animation"
private const val BRIGHT = "bright"
private const val SHUFFLE = "shuffle"

fun readSettings(context: Context): ScreensaverSettings {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return ScreensaverSettings(
        showDate = prefs.getBoolean(SHOW_DATE, true),
        orientation = Orientation.entries.firstOrNull {
            it.name == prefs.getString(ORIENTATION, Orientation.DEVICE.name)
        } ?: Orientation.DEVICE,
        animation = prefs.getBoolean(ANIMATION, true),
        bright = prefs.getBoolean(BRIGHT, false),
        shuffle = prefs.getBoolean(SHUFFLE, false),
    )
}

fun saveSettings(context: Context, settings: ScreensaverSettings) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
        .putBoolean(SHOW_DATE, settings.showDate)
        .putString(ORIENTATION, settings.orientation.name)
        .putBoolean(ANIMATION, settings.animation)
        .putBoolean(BRIGHT, settings.bright)
        .putBoolean(SHUFFLE, settings.shuffle)
        .apply()
}

@Composable
fun rememberScreensaverSettings(): ScreensaverSettings {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    var settings by remember(prefs) { mutableStateOf(readSettings(context)) }
    DisposableEffect(prefs) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
            settings = readSettings(context)
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    return settings
}

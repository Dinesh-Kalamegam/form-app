package com.example.form

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.delay

class ScreensaverPreviewActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        setContent {
            FormTheme {
                var exercise by remember { mutableStateOf(readSelectedExercise(this)) }
                val settings = rememberScreensaverSettings()
                var controls by remember { mutableStateOf(true) }
                var controlGeneration by remember { mutableIntStateOf(0) }
                DisposableEffect(lifecycle) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) exercise = readSelectedExercise(this@ScreensaverPreviewActivity)
                    }
                    lifecycle.addObserver(observer)
                    onDispose { lifecycle.removeObserver(observer) }
                }
                LaunchedEffect(settings.orientation) {
                    requestedOrientation = settings.orientation.requested
                }
                LaunchedEffect(controlGeneration) {
                    controls = true
                    delay(3000)
                    controls = false
                }
                Box(Modifier.fillMaxSize()) {
                    ScreensaverContent(exercise, Modifier.fillMaxSize().clickable { controlGeneration++ })
                    AnimatedVisibility(visible = controls, enter = fadeIn(), exit = fadeOut()) {
                        Row(Modifier.fillMaxWidth().safeDrawingPadding().padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween) {
                            BackIconButton(onClick = { finish() })
                            SettingsIconButton(onClick = {
                                startActivity(Intent(this@ScreensaverPreviewActivity, MainActivity::class.java).putExtra(OPEN_SETTINGS, true))
                            })
                        }
                    }
                }
            }
        }
    }
}

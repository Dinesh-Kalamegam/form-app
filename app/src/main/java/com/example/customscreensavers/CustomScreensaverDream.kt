package com.example.customscreensavers

import android.content.Context
import android.service.dreams.DreamService
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView

class CustomScreensaverDream : DreamService() {
    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false
        isFullscreen = true

        val exercise = readSelectedExercise(this)
        val composeView = ComposeView(this).apply {
            setContent {
                CustomScreensaversTheme {
                    ScreensaverContent(exercise = exercise)
                }
            }
        }
        setContentView(composeView)
    }
}

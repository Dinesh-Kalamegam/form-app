package com.example.form

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.service.dreams.DreamService
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner

class FormDreamService : DreamService() {
    private var dreamOwner: DreamViewOwner? = null
    private var composeView: ComposeView? = null

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false
        isFullscreen = true
        val settings = readSettings(this)
        isScreenBright = settings.bright
        window?.let { dreamWindow ->
            val activity = dreamWindow.context.findActivity()
            if (activity != null) {
                activity.requestedOrientation = settings.orientation.requested
            } else {
                val attributes = dreamWindow.attributes
                attributes.screenOrientation = settings.orientation.requested
                dreamWindow.attributes = attributes
            }
        }

        val owner = DreamViewOwner()
        dreamOwner = owner
        val exercise = readSelectedExercise(this)
        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setContent {
                FormTheme {
                    ScreensaverContent(exercise = exercise, modifier = Modifier.fillMaxSize())
                }
            }
        }
        composeView = view
        setContentView(view)
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        dreamOwner?.start()
    }

    override fun onDreamingStopped() {
        dreamOwner?.stop()
        super.onDreamingStopped()
    }

    override fun onDetachedFromWindow() {
        composeView?.disposeComposition()
        composeView = null
        dreamOwner?.destroy()
        dreamOwner = null
        super.onDetachedFromWindow()
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> if (baseContext === this) null else baseContext.findActivity()
    else -> null
}

internal class DreamViewOwner : SavedStateRegistryOwner, ViewModelStoreOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry
    override val viewModelStore = ViewModelStore()

    init {
        savedStateController.performAttach()
        savedStateController.performRestore(null)
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
    }

    fun start() {
        lifecycleRegistry.currentState = Lifecycle.State.RESUMED
    }

    fun stop() {
        lifecycleRegistry.currentState = Lifecycle.State.CREATED
    }

    fun destroy() {
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        viewModelStore.clear()
    }
}

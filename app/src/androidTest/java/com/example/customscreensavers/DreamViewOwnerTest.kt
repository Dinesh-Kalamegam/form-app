package com.example.customscreensavers

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DreamViewOwnerTest {
    @Test
    fun dreamLifecycleRestoresStateAndClearsViewModels() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val owner = DreamViewOwner()
            assertEquals(Lifecycle.State.CREATED, owner.lifecycle.currentState)
            assertTrue(owner.savedStateRegistry.isRestored)

            val model = ViewModelProvider(owner)[TestViewModel::class.java]
            owner.start()
            assertEquals(Lifecycle.State.RESUMED, owner.lifecycle.currentState)
            owner.stop()
            assertEquals(Lifecycle.State.CREATED, owner.lifecycle.currentState)
            owner.start()
            owner.destroy()
            assertEquals(Lifecycle.State.DESTROYED, owner.lifecycle.currentState)
            assertTrue(model.cleared)
        }
    }

    class TestViewModel : ViewModel() {
        var cleared = false

        override fun onCleared() {
            cleared = true
        }
    }
}

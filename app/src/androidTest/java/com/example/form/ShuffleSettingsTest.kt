package com.example.form

import android.content.ContextWrapper
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ShuffleSettingsTest {
    private val context = object : ContextWrapper(InstrumentationRegistry.getInstrumentation().targetContext) {
        override fun getSharedPreferences(name: String?, mode: Int) =
            super.getSharedPreferences("shuffle_settings_test", mode)
    }

    @After
    fun cleanup() {
        context.deleteSharedPreferences("shuffle_settings_test")
    }

    @Test
    fun shuffleDefaultsOffAndPersistsWithoutChangingOtherSettings() {
        assertFalse(readSettings(context).shuffle)
        val settings = ScreensaverSettings(showDate = false, animation = false, shuffle = true)
        saveSettings(context, settings)
        assertEquals(settings, readSettings(context))
        saveSettings(context, settings.copy(shuffle = false))
        assertEquals(settings.copy(shuffle = false), readSettings(context))
    }
}

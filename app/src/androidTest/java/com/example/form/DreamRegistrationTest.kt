package com.example.form

import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.service.dreams.DreamService
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DreamRegistrationTest {
    @Test
    fun dreamAndSettingsActivityAreRegistered() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val manager = context.packageManager
        val service = manager.getServiceInfo(
            ComponentName(context, FormDreamService::class.java),
            PackageManager.GET_META_DATA,
        )
        assertEquals("android.permission.BIND_DREAM_SERVICE", service.permission)
        val xml = requireNotNull(service.loadXmlMetaData(manager, DreamService.DREAM_META_DATA))
        xml.use {
            while (it.next() != org.xmlpull.v1.XmlPullParser.START_TAG) {}
            val settings = it.getAttributeValue("http://schemas.android.com/apk/res/android", "settingsActivity")
            val component = requireNotNull(ComponentName.unflattenFromString(settings))
            assertEquals(ComponentName(context, MainActivity::class.java), component)
            assertNotNull(Intent().setComponent(component).resolveActivity(manager))
        }
    }
}

package com.example.form

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.form.model.ExerciseLibrary
import com.example.form.model.ExerciseGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FormRigTest {
    @Test
    fun posesRenderWithinBothFramesThroughoutTheirLoops() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val rig = FormRig(context)
        for ((width, height) in listOf(1920 to 1080, 1080 to 1920)) {
            for (exercise in ExerciseLibrary.exercises.filter { it.group == ExerciseGroup.RINGS }) {
                for (second in 0..18) {
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bitmap)
                    canvas.drawColor(android.graphics.Color.BLACK)
                    val landscape = width > height
                    val skin = exercise.id == "skin-the-cat"
                    rig.draw(
                        canvas, exercise.id, second.toFloat(), true,
                        if (landscape) RigPoint(560f, 540f) else RigPoint(540f, 500f),
                        if (skin) 1.28f else 1.6f, 0f, FOREGROUND, SECONDARY,
                        if (!skin) null else if (landscape) RigPoint(606f, 331f) else RigPoint(586f, 291f),
                    )
                    var hasFigure = false
                    for (y in 1 until height) {
                        assertEquals("${exercise.id} touches left edge at $second", android.graphics.Color.BLACK, bitmap.getPixel(0, y))
                        assertEquals("${exercise.id} touches right edge at $second", android.graphics.Color.BLACK, bitmap.getPixel(width - 1, y))
                    }
                    for (x in 0 until width) {
                        assertEquals("${exercise.id} touches bottom edge at $second", android.graphics.Color.BLACK, bitmap.getPixel(x, height - 1))
                    }
                    for (y in 1 until height step 12) for (x in 0 until width step 12) {
                        if (bitmap.getPixel(x, y) != android.graphics.Color.BLACK) hasFigure = true
                    }
                    assertTrue("${exercise.id} rendered nothing", hasFigure)
                    bitmap.recycle()
                }
            }
        }
    }

    @Test
    fun skinTheCatUsesRawAnglesAndInvertedRestPose() {
        val rig = FormRig(InstrumentationRegistry.getInstrumentation().targetContext)
        assertEquals(-176f, rig.pose("skin-the-cat", 0f, false).trunk, 0.001f)
        assertEquals(0f, rig.pose("skin-the-cat", 0f, true).trunk, 0.001f)
        assertEquals(-322f, rig.pose("skin-the-cat", 9f, true).trunk, 0.001f)
        assertEquals(-249f, rig.pose("skin-the-cat", 7.5f, true).trunk, 0.001f)
        assertEquals(rig.pose("skin-the-cat", 0f, true), rig.pose("skin-the-cat", 18f, true))
        assertFalse(rig.pose("tuck-hang", 2f, true) == rig.restPose("tuck-hang"))
    }
}

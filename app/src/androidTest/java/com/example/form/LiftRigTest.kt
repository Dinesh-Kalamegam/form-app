package com.example.form

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.form.model.ExerciseGroup
import com.example.form.model.ExerciseLibrary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LiftRigTest {
    private val lifts = FormRig(InstrumentationRegistry.getInstrumentation().targetContext).lifts
    private val exercises = ExerciseLibrary.exercises.filter { it.group == ExerciseGroup.STRENGTH }

    @Test
    fun allLiftsHoldTheirTargetsThroughoutTheLoop() {
        for (exercise in exercises) {
            val definition = lifts.definition(exercise.id)
            for (step in 0..exercise.loopSeconds * 20) {
                val target = lifts.target(exercise.id, step / 20f, exercise.loopSeconds.toFloat(), true)
                if (definition.front) {
                    val neck = requireNotNull(target.neck)
                    for (side in listOf(-1f, 1f)) {
                        val root = neck + RigPoint(46f * side, 14f)
                        val hand = RigPoint(target.hand.x * side, target.hand.y)
                        assertContact(root, hand, 82f, 82f, 1)
                        assertContact(root, hand, 82f, 82f, -1)
                    }
                } else {
                    val hip = lifts.reachableHip(target)
                    val angle = target.trunk * PI.toFloat() / 180f
                    val shoulder = hip + RigPoint(116f * sin(angle), -116f * cos(angle))
                    assertContact(shoulder, target.hand, 82f, 82f, definition.elbow)
                    target.ankle?.let { assertContact(hip, it, 112f, 108f, definition.knee) }
                }
            }
        }
    }

    private fun assertContact(root: RigPoint, target: RigPoint, upper: Float, lower: Float, bend: Int) {
        val solved = solveLimb(root, target, upper, lower, bend)
        val reached = advanceLimb(solved.joint, lower, solved.lower)
        assertEquals(target.x, reached.x, 0.15f)
        assertEquals(target.y, reached.y, 0.15f)
    }

    @Test
    fun motionPausesAtEachEndAndReturnsToTheStart() {
        for (exercise in exercises) {
            val duration = exercise.loopSeconds.toFloat()
            val first = lifts.definition(exercise.id).keys.first()
            val last = lifts.definition(exercise.id).keys.last()
            assertEquals(first, lifts.target(exercise.id, 0.3f, duration, true))
            assertEquals(last, lifts.target(exercise.id, duration / 2f, duration, true))
            assertEquals(first, lifts.target(exercise.id, duration, duration, true))
            assertEquals(first, lifts.target(exercise.id, duration / 2f, duration, false))
        }
        val overhead = lifts.definition("overhead-press").keys
        assertEquals(overhead[1].hand.y, lifts.target("overhead-press", 1.8f, 6f, true).hand.y, 0.001f)
        assertEquals(overhead[1].hand.y, lifts.target("overhead-press", 4.8f, 6f, true).hand.y, 0.001f)
    }

    @Test
    fun liftsRenderInsideBothFrames() {
        for ((width, height) in listOf(1920 to 1080, 1080 to 1920)) {
            for (exercise in exercises) {
                val definition = lifts.definition(exercise.id)
                for (second in 0..exercise.loopSeconds) {
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bitmap)
                    canvas.drawColor(Color.BLACK)
                    lifts.draw(canvas, exercise.id, second.toFloat(), exercise.loopSeconds.toFloat(), true,
                        if (width > height) definition.landscapeOrigin else definition.portraitOrigin,
                        definition.scale, FOREGROUND, SECONDARY)
                    for (y in 0 until height) {
                        assertEquals("${exercise.id} touches left edge", Color.BLACK, bitmap.getPixel(0, y))
                        assertEquals("${exercise.id} touches right edge", Color.BLACK, bitmap.getPixel(width - 1, y))
                    }
                    for (x in 0 until width) {
                        assertEquals("${exercise.id} touches top edge", Color.BLACK, bitmap.getPixel(x, 0))
                        assertEquals("${exercise.id} touches bottom edge", Color.BLACK, bitmap.getPixel(x, height - 1))
                    }
                    var visible = false
                    for (y in 0 until height step 12) for (x in 0 until width step 12) {
                        if (bitmap.getPixel(x, y) != Color.BLACK) visible = true
                    }
                    assertTrue("${exercise.id} rendered nothing", visible)
                    bitmap.recycle()
                }
            }
        }
    }
}

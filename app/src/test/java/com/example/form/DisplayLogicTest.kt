package com.example.form

import com.example.form.model.ExerciseLibrary
import kotlin.random.Random
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class DisplayLogicTest {
    @Test
    fun burnInMovementIsContinuousAndSettlesAfterThreeSeconds() {
        val before = burnInOffset(19, 59_999, 37, 24f)
        val atBoundary = burnInOffset(20, 0, 37, 24f)
        assertEquals(before, atBoundary, 0.0001f)
        val end = burnInOffset(20, 3000, 37, 24f)
        assertEquals(end, burnInOffset(20, 45_000, 37, 24f), 0.0001f)
        assertEquals((atBoundary + end) / 2f, burnInOffset(20, 1500, 37, 24f), 0.0001f)
    }

    @Test
    fun shuffleNeverImmediatelyRepeatsAndCanReachEveryExercise() {
        val exercises = ExerciseLibrary.exercises
        val random = Random(42)
        var current = exercises.first()
        val visited = mutableSetOf(current.id)
        repeat(300) {
            val next = nextShuffledExercise(current, exercises, random)
            assertNotEquals(current.id, next.id)
            visited.add(next.id)
            current = next
        }
        assertEquals(exercises.map { it.id }.toSet(), visited)
        assertEquals(current, nextShuffledExercise(current, listOf(current), random))
    }

    @Test
    fun shuffleWaitsBeforeEachChange() = runBlocking {
        val exercises = ExerciseLibrary.exercises
        val start = System.nanoTime()
        val changes = withTimeout(5_000) {
            shuffledExercises(exercises.first(), exercises, intervalMillis = 20, random = Random(7))
                .take(3).toList()
        }
        assertEquals(3, changes.size)
        assertNotEquals(exercises.first().id, changes.first().id)
        changes.zipWithNext().forEach { (first, next) -> assertNotEquals(first.id, next.id) }
        org.junit.Assert.assertTrue((System.nanoTime() - start) / 1_000_000 >= 45)
    }
}

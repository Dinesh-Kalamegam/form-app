package com.example.form

import com.example.form.model.Exercise
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow

internal const val SHUFFLE_INTERVAL_MILLIS = 10 * 60 * 1000L

internal fun nextShuffledExercise(current: Exercise, exercises: List<Exercise>, random: Random = Random.Default): Exercise {
    val alternatives = exercises.filter { it.id != current.id }
    return if (alternatives.isEmpty()) current else alternatives.random(random)
}

internal fun shuffledExercises(initial: Exercise, exercises: List<Exercise>,
                               intervalMillis: Long = SHUFFLE_INTERVAL_MILLIS, random: Random = Random.Default) = flow {
    var current = initial
    while (true) {
        delay(intervalMillis)
        current = nextShuffledExercise(current, exercises, random)
        emit(current)
    }
}

internal fun burnInOffset(minute: Long, elapsedMillis: Long, period: Long, amplitude: Float): Float {
    val fraction = (elapsedMillis / 3000f).coerceIn(0f, 1f)
    val eased = (1f - cos(PI.toFloat() * fraction)) / 2f
    fun position(index: Long) = sin(2.0 * PI * (index % period) / period).toFloat() * amplitude
    val previous = position(minute - 1)
    return previous + (position(minute) - previous) * eased
}

package com.example.form

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun burnInOffset(minute: Long, elapsedMillis: Long, period: Long, amplitude: Float): Float {
    val fraction = (elapsedMillis / 3000f).coerceIn(0f, 1f)
    val eased = (1f - cos(PI.toFloat() * fraction)) / 2f
    fun position(index: Long) = sin(2.0 * PI * (index % period) / period).toFloat() * amplitude
    val previous = position(minute - 1)
    return previous + (position(minute) - previous) * eased
}

package com.example.form

import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.form.model.Exercise
import com.example.form.model.ExerciseGroup
import com.example.form.model.ExerciseLibrary
import java.util.Calendar
import kotlin.math.min
import kotlinx.coroutines.delay

internal const val FOREGROUND = 0xffcccccc.toInt()
internal const val SECONDARY = 0xff777777.toInt()

private data class ClockDisplay(val hour: Int, val minute: Int, val dayOfWeek: Int, val day: Int, val month: Int) {
    companion object {
        fun now(): ClockDisplay {
            val now = Calendar.getInstance()
            return ClockDisplay(now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE),
                now.get(Calendar.DAY_OF_WEEK), now.get(Calendar.DAY_OF_MONTH), now.get(Calendar.MONTH))
        }
    }
}

private object SharedFormRig {
    @Volatile private var instance: FormRig? = null

    fun get(context: android.content.Context): FormRig = instance ?: synchronized(this) {
        instance ?: FormRig(context.applicationContext).also { instance = it }
    }
}

@Composable
internal fun rememberFormRig(): FormRig {
    val context = LocalContext.current
    return remember(context) { SharedFormRig.get(context) }
}

@Composable
fun ScreensaverContent(exercise: Exercise, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val rig = rememberFormRig()
    val settings = rememberScreensaverSettings()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val typeface = remember(context) {
        if (Build.VERSION.SDK_INT >= 26) {
            Typeface.Builder(context.assets, "form/outfit_variable.ttf")
                .setFontVariationSettings("'wght' 700").build()
        } else {
            Typeface.create(requireNotNull(ResourcesCompat.getFont(context, R.font.outfit_variable)), Typeface.BOLD)
        }
    }
    val dateTypeface = remember(context) {
        if (Build.VERSION.SDK_INT >= 26) {
            Typeface.Builder(context.assets, "form/outfit_variable.ttf")
                .setFontVariationSettings("'wght' 500").build()
        } else {
            requireNotNull(ResourcesCompat.getFont(context, R.font.outfit_variable))
        }
    }
    val calendarIcon = remember(context) { requireNotNull(ContextCompat.getDrawable(context, R.drawable.ic_calendar)).mutate() }
    var clock by remember { mutableStateOf(ClockDisplay.now()) }
    var previousClock by remember { mutableStateOf(clock) }
    val clockFade = remember { Animatable(1f) }
    var shownExercise by remember { mutableStateOf(exercise) }
    var previousExercise by remember { mutableStateOf<Exercise?>(null) }
    val exerciseFade = remember { Animatable(1f) }
    val nameFade = remember { Animatable(0f) }
    var elapsedNanos by remember { mutableLongStateOf(0L) }

    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            clockFade.snapTo(1f)
            while (true) {
                val next = ClockDisplay.now()
                if (next != clock) {
                    clockFade.snapTo(0f)
                    previousClock = clock
                    clock = next
                    clockFade.animateTo(1f, tween(800))
                }
                delay(1000L - System.currentTimeMillis() % 1000L)
            }
        }
    }
    LaunchedEffect(lifecycle, exercise.id, settings.shuffle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            suspend fun show(next: Exercise) {
                if (next.id != shownExercise.id) {
                    exerciseFade.snapTo(0f)
                    nameFade.snapTo(0f)
                    previousExercise = shownExercise
                    shownExercise = next
                    exerciseFade.animateTo(1f, tween(1000))
                    previousExercise = null
                } else {
                    exerciseFade.snapTo(1f)
                    previousExercise = null
                }
            }
            show(exercise)
            if (settings.shuffle) {
                shuffledExercises(shownExercise, ExerciseLibrary.exercises).collect { show(it) }
            }
        }
    }
    LaunchedEffect(lifecycle, shownExercise.id) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            nameFade.snapTo(0f)
            nameFade.animateTo(1f, tween(700))
            delay(3000)
            nameFade.animateTo(0f, tween(800))
        }
    }
    LaunchedEffect(lifecycle, settings.animation) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var start = 0L
            while (true) {
                val remainder = System.currentTimeMillis() % 60_000L
                if (!settings.animation && remainder >= 3000L) {
                    delay(60_000L - remainder)
                } else {
                    withFrameNanos { frame ->
                        if (start == 0L) start = frame
                        elapsedNanos = frame - start
                    }
                }
            }
        }
    }
    val density = androidx.compose.ui.platform.LocalDensity.current.density
    Canvas(modifier = modifier.fillMaxSize()) {
        val landscape = size.width > size.height
        val refWidth = if (landscape) 1920f else 1080f
        val refHeight = if (landscape) 1080f else 1920f
        val scale = min(size.width / refWidth, size.height / refHeight)
        val left = (size.width - refWidth * scale) / 2f
        val top = (size.height - refHeight * scale) / 2f
        val fg = FOREGROUND
        val secondary = SECONDARY
        val driftTime = System.currentTimeMillis()
        val minute = driftTime / 60_000L
        val dx = burnInOffset(minute, driftTime % 60_000L, 37, 24f * density / scale)
        val dy = burnInOffset(minute, driftTime % 60_000L, 23, 16f * density / scale)
        drawIntoCanvas { composeCanvas ->
            val canvas = composeCanvas.nativeCanvas
            canvas.drawColor(AndroidColor.BLACK)
            canvas.save()
            canvas.translate(left, top)
            canvas.scale(scale, scale)
            canvas.translate(dx, dy)
            fun drawFigure(figure: Exercise, alpha: Float) {
                if (alpha <= 0f) return
                if (alpha >= 1f) canvas.save()
                else canvas.saveLayerAlpha(null, (alpha * 255).toInt().coerceIn(0, 255))
                val figureCenter = if (landscape) RigPoint(560f, 540f) else RigPoint(540f, 500f)
                val skinAnchor = if (figure.id == "skin-the-cat") {
                    if (landscape) RigPoint(606f, 331f) else RigPoint(586f, 291f)
                } else null
                val seconds = (elapsedNanos % (figure.loopSeconds * 1_000_000_000L)) / 1_000_000_000f
                if (figure.group == ExerciseGroup.STRENGTH) {
                    val lift = rig.lifts.definition(figure.id)
                    rig.lifts.draw(canvas, figure.id, seconds, figure.loopSeconds.toFloat(), settings.animation,
                        if (landscape) lift.landscapeOrigin else lift.portraitOrigin, lift.scale, fg, secondary)
                } else {
                    rig.draw(
                        canvas, figure.id, seconds, settings.animation, figureCenter,
                        if (skinAnchor != null) 1.28f else 1.6f, -top / scale - dy, fg, secondary, skinAnchor,
                    )
                }
                canvas.restore()
            }
            previousExercise?.let { drawFigure(it, 1f - exerciseFade.value) }
            drawFigure(shownExercise, if (previousExercise == null) 1f else exerciseFade.value)

            val centerX = if (landscape) 1360f else 540f
            val fontSize = if (landscape) 530f else 500f
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = fg
                textSize = fontSize
                this.typeface = typeface
                textAlign = Paint.Align.CENTER
            }
            fun digits(old: Int, value: Int, baseline: Float) {
                val cell = fontSize * 0.6f
                fun digit(before: Int, after: Int, x: Float) {
                    if (before != after && clockFade.value < 1f) {
                        paint.alpha = ((1f - clockFade.value) * 255).toInt()
                        canvas.drawText(before.toString(), x, baseline, paint)
                    }
                    paint.alpha = if (before == after) 255 else (clockFade.value * 255).toInt()
                    canvas.drawText(after.toString(), x, baseline, paint)
                }
                digit(old / 10, value / 10, centerX - cell / 2f)
                digit(old % 10, value % 10, centerX + cell / 2f)
                paint.alpha = 255
            }
            digits(previousClock.hour, clock.hour, if (landscape) 455f else 1330f)
            digits(previousClock.minute, clock.minute, if (landscape) 916f else 1770f)
            fun drawDate(date: ClockDisplay, alpha: Float) {
                if (alpha <= 0f) return
                if (alpha >= 1f) canvas.save()
                else canvas.saveLayerAlpha(null, (alpha * 255).toInt().coerceIn(0, 255))
                val day = listOf("SUN", "MON", "TUE", "WED", "THUR", "FRI", "SAT")[date.dayOfWeek - 1]
                val month = listOf("JAN", "FEB", "MAR", "APR", "MAY", "JUN", "JUL", "AUG", "SEP", "OCT", "NOV", "DEC")[date.month]
                val text = "$day ${date.day} $month"
                val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = secondary; textSize = 42f; this.typeface = dateTypeface }
                val spacing = 8f
                val textWidth = datePaint.measureText(text) + spacing * (text.length - 1)
                val totalWidth = 34f + 16f + textWidth
                val baseline = if (landscape) 996f else 1870f
                val iconLeft = centerX - totalWidth / 2f
                calendarIcon.setTint(secondary)
                calendarIcon.setBounds(iconLeft.toInt(), (baseline - 35f).toInt(), (iconLeft + 34f).toInt(), (baseline - 1f).toInt())
                calendarIcon.draw(canvas)
                var x = iconLeft + 50f
                text.forEach { char ->
                    val charText = char.toString()
                    canvas.drawText(charText, x, baseline, datePaint)
                    x += datePaint.measureText(charText) + spacing
                }
                canvas.restore()
            }
            if (settings.showDate) {
                val sameDate = previousClock.dayOfWeek == clock.dayOfWeek &&
                    previousClock.day == clock.day && previousClock.month == clock.month
                if (!sameDate) drawDate(previousClock, 1f - clockFade.value)
                drawDate(clock, if (sameDate) 1f else clockFade.value)
            }
            val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = secondary
                alpha = (nameFade.value * 255).toInt().coerceIn(0, 255)
                textSize = 34f
                this.typeface = dateTypeface
            }
            canvas.drawText(shownExercise.name.uppercase(), 60f, 120f, namePaint)
            canvas.restore()
        }
    }
}

@Composable
fun CharacterCanvas(exercise: Exercise, modifier: Modifier = Modifier) {
    val rig = rememberFormRig()
    Canvas(modifier = modifier) {
        drawIntoCanvas {
            if (exercise.group == ExerciseGroup.STRENGTH) {
                val scale = min(size.width / 1120f, size.height / 1080f)
                val lift = rig.lifts.definition(exercise.id)
                val origin = RigPoint(
                    (size.width - 1120f * scale) / 2f + lift.landscapeOrigin.x * scale,
                    (size.height - 1080f * scale) / 2f + lift.landscapeOrigin.y * scale,
                )
                rig.lifts.draw(it.nativeCanvas, exercise.id, 0f, exercise.loopSeconds.toFloat(),
                    false, origin, lift.scale * scale, FOREGROUND, SECONDARY)
            } else {
                val scale = min(size.width / 600f, size.height / 600f)
                rig.draw(it.nativeCanvas, exercise.id, 0f, false, RigPoint(size.width / 2f, size.height / 2f),
                    scale, 0f, FOREGROUND, SECONDARY)
            }
        }
    }
}

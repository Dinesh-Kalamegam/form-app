package com.example.customscreensavers

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.customscreensavers.model.CharacterPose
import com.example.customscreensavers.model.Equipment
import com.example.customscreensavers.model.Exercise
import com.example.customscreensavers.model.Point
import kotlin.math.min

@Composable
fun CharacterCanvas(exercise: Exercise, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "character")
    val animationPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "motion",
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val scale = min(size.width / 1000f, size.height / 1000f)
        val offsetX = (size.width - 1000f * scale) / 2f
        val offsetY = (size.height - 1000f * scale) / 2f
        val toScreen: (Point) -> Offset = { point ->
            Offset(
                offsetX + point.x * scale,
                offsetY + point.y * scale,
            )
        }

        if (exercise.equipment == Equipment.RINGS) {
            drawRings(toScreen, scale, exercise.id, animationPhase)
        }

        val stabilization = kotlin.math.sin(animationPhase) * 3f
        val sway = kotlin.math.sin(animationPhase * 0.5f) * 4f
        val pose = exercise.pose.offset(stabilization, sway, exercise.id)
        drawCharacter(pose, toScreen, scale)
    }
}

private fun CharacterPose.offset(dx: Float, sway: Float, exerciseId: String): CharacterPose {
    fun Point.move(x: Float = 0f, y: Float = 0f) = Point(this.x + x, this.y + y)
    val bodySway = if (exerciseId == "tuck-hang" || exerciseId == "skin-the-cat") sway else dx
    val smallLegMove = if (exerciseId == "l-sit" || exerciseId == "ring-support") dx * 0.4f else 0f
    return copy(
        head = head.move(bodySway, dx * 0.25f),
        shoulderLeft = shoulderLeft.move(bodySway, dx),
        shoulderRight = shoulderRight.move(bodySway, dx),
        elbowLeft = elbowLeft.move(bodySway * 0.35f, dx),
        elbowRight = elbowRight.move(bodySway * 0.35f, dx),
        handLeft = handLeft.move(dx * 0.15f),
        handRight = handRight.move(dx * 0.15f),
        hipLeft = hipLeft.move(bodySway, dx),
        hipRight = hipRight.move(bodySway, dx),
        kneeLeft = kneeLeft.move(bodySway + smallLegMove),
        kneeRight = kneeRight.move(bodySway - smallLegMove),
        footLeft = footLeft.move(bodySway + smallLegMove),
        footRight = footRight.move(bodySway - smallLegMove),
    )
}

private fun DrawScope.drawRings(
    toScreen: (Point) -> Offset,
    scale: Float,
    exerciseId: String,
    phase: Float,
) {
    val ringSway = kotlin.math.sin(phase) * 5f * scale
    val topLeft = toScreen(Point(365f, 0f))
    val topRight = toScreen(Point(635f, 0f))
    val ringLeft = toScreen(Point(365f + ringSway / scale, 245f))
    val ringRight = toScreen(Point(635f + ringSway / scale, 245f))

    val ringCenterLeft = if (exerciseId == "ring-support" || exerciseId == "iron-cross") ringLeft else ringLeft
    val ringCenterRight = if (exerciseId == "ring-support" || exerciseId == "iron-cross") ringRight else ringRight
    val strapWidth = 4f * scale

    drawLine(Color(0xFF777777), topLeft, ringCenterLeft, strapWidth)
    drawLine(Color(0xFF777777), topRight, ringCenterRight, strapWidth)
    drawCircle(Color(0xFFFFFFFF), radius = 19f * scale, center = ringCenterLeft, style = Stroke(width = 7f * scale))
    drawCircle(Color(0xFFFFFFFF), radius = 19f * scale, center = ringCenterRight, style = Stroke(width = 7f * scale))
}

private fun DrawScope.drawCharacter(
    pose: CharacterPose,
    toScreen: (Point) -> Offset,
    scale: Float,
) {
    val white = Color(0xFFFFFFFF)
    val limbWidth = 30f * scale
    val jointRadius = 12f * scale

    fun line(a: Point, b: Point, width: Float = limbWidth) =
        drawLine(white, toScreen(a), toScreen(b), strokeWidth = width)

    line(pose.shoulderLeft, pose.elbowLeft)
    line(pose.elbowLeft, pose.handLeft)
    line(pose.shoulderRight, pose.elbowRight)
    line(pose.elbowRight, pose.handRight)

    line(pose.hipLeft, pose.kneeLeft)
    line(pose.kneeLeft, pose.footLeft)
    line(pose.hipRight, pose.kneeRight)
    line(pose.kneeRight, pose.footRight)

    val shoulderLeft = toScreen(pose.shoulderLeft)
    val shoulderRight = toScreen(pose.shoulderRight)
    val hipLeft = toScreen(pose.hipLeft)
    val hipRight = toScreen(pose.hipRight)
    val torso = Path().apply {
        moveTo(shoulderLeft.x, shoulderLeft.y)
        lineTo(shoulderRight.x, shoulderRight.y)
        lineTo(hipRight.x, hipRight.y)
        lineTo(hipLeft.x, hipLeft.y)
        close()
    }
    drawPath(torso, white)

    drawCircle(white, radius = 54f * scale, center = toScreen(pose.head))
    listOf(
        pose.handLeft, pose.handRight,
        pose.elbowLeft, pose.elbowRight,
        pose.hipLeft, pose.hipRight,
        pose.kneeLeft, pose.kneeRight,
    ).forEach { point ->
        drawCircle(white, radius = jointRadius, center = toScreen(point))
    }

    drawOval(
        color = white,
        topLeft = toScreen(pose.footLeft).let { Offset(it.x - 22f * scale, it.y - 8f * scale) },
        size = Size(44f * scale, 16f * scale),
    )
    drawOval(
        color = white,
        topLeft = toScreen(pose.footRight).let { Offset(it.x - 22f * scale, it.y - 8f * scale) },
        size = Size(44f * scale, 16f * scale),
    )
}

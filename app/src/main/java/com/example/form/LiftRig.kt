package com.example.form

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

internal data class LiftTarget(
    val hip: RigPoint?,
    val trunk: Float,
    val hand: RigPoint,
    val ankle: RigPoint?,
    val neck: RigPoint?,
)

internal data class LiftDefinition(
    val front: Boolean,
    val plates: Int,
    val knee: Int,
    val elbow: Int,
    val keys: List<LiftTarget>,
    val scale: Float,
    val landscapeOrigin: RigPoint,
    val portraitOrigin: RigPoint,
)

internal data class SolvedLimb(val upper: Float, val lower: Float, val joint: RigPoint)

internal fun advanceLimb(point: RigPoint, length: Float, radians: Float) =
    point + RigPoint(-sin(radians) * length, cos(radians) * length)

internal fun solveLimb(root: RigPoint, target: RigPoint, l1: Float, l2: Float, bend: Int): SolvedLimb {
    val v = target - root
    val distance = hypot(v.x, v.y).coerceIn(abs(l1 - l2) + 0.1f, l1 + l2 - 0.01f)
    val beta = acos(((l1 * l1 + distance * distance - l2 * l2) / (2f * l1 * distance)).coerceIn(-1f, 1f))
    val upper = atan2(-v.x, v.y) + bend * beta
    val joint = advanceLimb(root, l1, upper)
    val w = target - joint
    return SolvedLimb(upper, atan2(-w.x, w.y), joint)
}

internal class LiftRig(context: Context, private val paths: Map<String, Path>, private val lengths: Map<String, Float>) {
    private fun JSONArray.point() = RigPoint(getDouble(0).toFloat(), getDouble(1).toFloat())
    private val definitions: Map<String, LiftDefinition>
    private val foreground = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val equipment = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val plateFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; style = Paint.Style.FILL }
    private val plateEdge = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 6f }
    private val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        style = Paint.Style.STROKE
        strokeWidth = 4f
        strokeJoin = Paint.Join.ROUND
    }

    init {
        val lifts = JSONObject(context.assets.open("form/form_lifts.json").bufferedReader().use { it.readText() })
            .getJSONObject("lifts")
        definitions = lifts.keys().asSequence().associate { key ->
            val item = lifts.getJSONObject(key)
            val keys = item.getJSONArray("keys")
            key.replace('_', '-') to LiftDefinition(
                front = item.getString("view") == "front",
                plates = item.getInt("plates"),
                knee = item.optInt("knee", -1),
                elbow = item.optInt("elbow", 1),
                keys = (0 until keys.length()).map { index ->
                    val frame = keys.getJSONObject(index)
                    LiftTarget(
                        hip = frame.optJSONArray("hip")?.point(),
                        trunk = frame.optDouble("trunk", 0.0).toFloat(),
                        hand = frame.getJSONArray("hand").point(),
                        ankle = frame.optJSONArray("ankle")?.point(),
                        neck = frame.optJSONArray("neck")?.point(),
                    )
                },
                scale = item.getDouble("scale").toFloat(),
                landscapeOrigin = item.getJSONArray("landscapeOrigin").point(),
                portraitOrigin = item.getJSONArray("portraitOrigin").point(),
            )
        }
    }

    fun definition(id: String): LiftDefinition = definitions.getValue(id)

    fun target(id: String, seconds: Float, duration: Float, animated: Boolean): LiftTarget {
        val keys = definition(id).keys
        if (!animated) return keys.first()
        val sequence = keys.indices.toList() + (keys.size - 2 downTo 0).toList()
        val movementDuration = (duration - 1.2f) / (sequence.size - 1)
        val time = ((seconds % duration) + duration) % duration
        if (time < 0.6f) return keys.first()
        val afterStart = time - 0.6f
        val outward = movementDuration * (keys.size - 1)
        val movingTime = when {
            afterStart < outward -> afterStart
            afterStart < outward + 0.6f -> return keys.last()
            else -> afterStart - 0.6f
        }
        val position = movingTime / movementDuration
        val index = position.toInt().coerceIn(0, sequence.size - 2)
        val fraction = (position - index).coerceIn(0f, 1f)
        val t = (1f - cos(PI.toFloat() * fraction)) / 2f
        val a = keys[sequence[index]]
        val b = keys[sequence[index + 1]]
        fun lerp(x: Float, y: Float) = x + (y - x) * t
        fun point(x: RigPoint?, y: RigPoint?): RigPoint? =
            if (x != null && y != null) RigPoint(lerp(x.x, y.x), lerp(x.y, y.y)) else null
        return LiftTarget(point(a.hip, b.hip), lerp(a.trunk, b.trunk),
            requireNotNull(point(a.hand, b.hand)), point(a.ankle, b.ankle), point(a.neck, b.neck))
    }

    private fun radians(degrees: Float) = degrees * PI.toFloat() / 180f
    private fun degrees(radians: Float) = radians * 180f / PI.toFloat()

    internal fun reachableHip(target: LiftTarget): RigPoint {
        val hip = requireNotNull(target.hip)
        val angle = radians(target.trunk)
        val shoulder = hip + RigPoint(116f * sin(angle), -116f * cos(angle))
        val delta = target.hand - shoulder
        val distance = hypot(delta.x, delta.y)
        val maxReach = lengths.getValue("upperArm") + lengths.getValue("forearm") + 8f - 0.01f
        // The deadlift's interpolated targets exceed arm reach; move the hip just enough to keep the bar gripped.
        return if (distance > maxReach) hip + RigPoint(delta.x * (distance - maxReach) / distance, delta.y * (distance - maxReach) / distance) else hip
    }

    fun draw(canvas: Canvas, id: String, seconds: Float, duration: Float, animated: Boolean,
             origin: RigPoint, scale: Float, fg: Int, secondary: Int) {
        val definition = definition(id)
        val pose = target(id, seconds, duration, animated)
        foreground.color = fg
        equipment.color = secondary
        fill.color = secondary
        canvas.save()
        canvas.translate(origin.x, origin.y)
        canvas.scale(scale, scale)
        if (definition.front) drawFront(canvas, pose) else drawSide(canvas, id, definition, pose, fg)
        canvas.restore()
    }

    private fun segment(canvas: Canvas, name: String, origin: RigPoint, angle: Float, outlined: Boolean) {
        canvas.save()
        canvas.translate(origin.x, origin.y)
        canvas.rotate(degrees(angle))
        val path = paths.getValue(name)
        canvas.drawPath(path, foreground)
        if (outlined) canvas.drawPath(path, outline)
        canvas.restore()
    }

    private fun circle(canvas: Canvas, point: RigPoint, radius: Float, outlined: Boolean = false) {
        canvas.drawCircle(point.x, point.y, radius, foreground)
        if (outlined) canvas.drawCircle(point.x, point.y, radius, outline)
    }

    private fun arm(canvas: Canvas, shoulder: RigPoint, target: RigPoint, bend: Int) {
        val solved = solveLimb(shoulder, target, 82f, 82f, bend)
        segment(canvas, "upperArm", shoulder, solved.upper, true)
        segment(canvas, "forearm", solved.joint, solved.lower, true)
        circle(canvas, target, 11f, true)
    }

    private fun leg(canvas: Canvas, hip: RigPoint, ankle: RigPoint, bend: Int) {
        val solved = solveLimb(hip, ankle, 112f, 108f, bend)
        segment(canvas, "thigh", hip, solved.upper, true)
        segment(canvas, "shin", solved.joint, solved.lower, true)
        segment(canvas, "foot", ankle, radians(-90f), true)
    }

    private fun drawSide(canvas: Canvas, id: String, definition: LiftDefinition, pose: LiftTarget, fg: Int) {
        equipment.strokeWidth = 3f
        canvas.drawLine(-150f, 0f, 260f, 0f, equipment)
        when (id) {
            "bench-press" -> {
                canvas.drawRoundRect(-100f, -115f, 140f, -97f, 6f, 6f, fill)
                equipment.strokeWidth = 8f
                canvas.drawLine(-70f, -97f, -70f, 0f, equipment)
                canvas.drawLine(110f, -97f, 110f, 0f, equipment)
            }
            "dips" -> {
                equipment.strokeWidth = 8f
                canvas.drawLine(-55f, -240f, 75f, -240f, equipment)
                canvas.drawLine(62f, -240f, 62f, 0f, equipment)
            }
        }
        if (definition.plates > 0) {
            plateEdge.color = fg
            for (i in definition.plates - 1 downTo 0) {
                val x = pose.hand.x - 15f * i
                canvas.drawCircle(x, pose.hand.y, 60f, plateFill)
                canvas.drawCircle(x, pose.hand.y, 60f, plateEdge)
            }
        }
        val hip = reachableHip(pose)
        val trunk = radians(pose.trunk)
        val shoulder = hip + RigPoint(116f * sin(trunk), -116f * cos(trunk))
        canvas.save()
        canvas.translate(shoulder.x, shoulder.y)
        canvas.rotate(pose.trunk)
        canvas.translate(0f, -18f)
        circle(canvas, RigPoint(3f, -42f), 30f)
        canvas.drawPath(paths.getValue("torsoSide"), foreground)
        canvas.drawPath(paths.getValue("pelvisSide"), foreground)
        canvas.restore()
        if (pose.ankle != null) {
            leg(canvas, hip, pose.ankle, definition.knee)
        } else {
            val thigh = radians(8f)
            val shin = radians(65f)
            val knee = advanceLimb(hip, 112f, thigh)
            val ankle = advanceLimb(knee, 108f, shin)
            segment(canvas, "thigh", hip, thigh, true)
            segment(canvas, "shin", knee, shin, true)
            segment(canvas, "foot", ankle, radians(40f), true)
        }
        arm(canvas, shoulder, pose.hand, definition.elbow)
    }

    private fun drawFront(canvas: Canvas, pose: LiftTarget) {
        val neck = requireNotNull(pose.neck)
        equipment.strokeWidth = 9f
        canvas.drawLine(-150f, -140f, 150f, -140f, equipment)
        circle(canvas, neck + RigPoint(0f, -42f), 30f)
        canvas.save()
        canvas.translate(neck.x, neck.y)
        canvas.drawPath(paths.getValue("torsoFront"), foreground)
        canvas.drawPath(paths.getValue("pelvisFront"), foreground)
        canvas.restore()
        for (side in listOf(-1f, 1f)) {
            val shoulder = neck + RigPoint(46f * side, 14f)
            val hand = RigPoint(pose.hand.x * side, pose.hand.y)
            val first = solveLimb(shoulder, hand, 82f, 82f, 1)
            val second = solveLimb(shoulder, hand, 82f, 82f, -1)
            val bend = if (first.joint.x * side > second.joint.x * side) 1 else -1
            arm(canvas, shoulder, hand, bend)
            val hip = neck + RigPoint(17f * side, 138f)
            val thigh = radians(1.5f * side)
            val shin = radians(1.05f * side)
            val knee = advanceLimb(hip, 112f, thigh)
            val ankle = advanceLimb(knee, 108f, shin)
            segment(canvas, "thigh", hip, thigh, false)
            segment(canvas, "shin", knee, shin, false)
            segment(canvas, "foot", ankle, 0f, false)
        }
    }
}

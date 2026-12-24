package com.example.form

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.core.graphics.PathParser
import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal data class RigPoint(val x: Float, val y: Float) {
    operator fun plus(other: RigPoint) = RigPoint(x + other.x, y + other.y)
    operator fun minus(other: RigPoint) = RigPoint(x - other.x, y - other.y)
}

internal data class RigPose(
    val front: Boolean,
    val arm: Float,
    val trunk: Float = 0f,
    val thigh: Float = 0f,
    val shin: Float = 0f,
    val foot: Float = 0f,
)

internal class FormRig(context: Context) {
    private val rig = JSONObject(context.assets.open("form/form_rig.json").bufferedReader().use { it.readText() })
    private val poseJson = JSONObject(context.assets.open("form/form_poses.json").bufferedReader().use { it.readText() })
        .getJSONObject("poses")
    private val paths = rig.getJSONObject("paths").let { json ->
        listOf("upperArm", "forearm", "thigh", "shin", "foot", "torsoFront", "pelvisFront", "torsoSide", "pelvisSide")
            .associateWith { PathParser.createPathFromPathData(json.getString(it)) }
    }
    private val lengths = rig.getJSONObject("segments").let { segments ->
        listOf("upperArm", "forearm", "thigh", "shin", "foot")
            .associateWith { segments.getJSONObject(it).getDouble("length").toFloat() }
    }
    val lifts = LiftRig(context, paths, lengths)
    private fun org.json.JSONArray.point() = RigPoint(getDouble(0).toFloat(), getDouble(1).toFloat())
    private val front = rig.getJSONObject("front")
    private val side = rig.getJSONObject("side")
    private val frontHead = front.getJSONArray("headCentre").point()
    private val frontShoulders = front.getJSONArray("shoulders").let { listOf(it.getJSONArray(0).point(), it.getJSONArray(1).point()) }
    private val frontHips = front.getJSONArray("hips").let { listOf(it.getJSONArray(0).point(), it.getJSONArray(1).point()) }
    private val sideHead = side.getJSONArray("headCentre").point()
    private val sideShoulder = side.getJSONArray("shoulder").point()
    private val sideHip = side.getJSONArray("hip").point()
    private val poses = poseJson.keys().asSequence().associateWith { key ->
        val pose = poseJson.getJSONObject(key)
        RigPose(
            front = pose.getString("view") == "front",
            arm = pose.getDouble("arm").toFloat(),
            trunk = pose.optDouble("trunk", 0.0).toFloat(),
            thigh = pose.optDouble("thigh", 0.0).toFloat(),
            shin = pose.optDouble("shin", 0.0).toFloat(),
            foot = pose.optDouble("foot", 0.0).toFloat(),
        )
    }
    private val foreground = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        style = Paint.Style.STROKE
        strokeWidth = 4f
        strokeJoin = Paint.Join.ROUND
    }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 7f }
    private val strapPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 5f }

    fun restPose(id: String): RigPose = poses.getValue(if (id == "skin-the-cat") "skin_the_cat_3_inverted" else id.replace('-', '_'))

    fun pose(id: String, seconds: Float, animated: Boolean): RigPose {
        val rest = restPose(id)
        if (!animated) return rest
        fun wave(period: Float) = sin(seconds * (2f * PI.toFloat()) / period)
        return when (id) {
            "ring-support" -> rest.copy(arm = rest.arm + wave(7f))
            "l-sit" -> wave(6f).let { rest.copy(thigh = rest.thigh + it * 1.5f, shin = rest.shin + it * 1.5f, foot = rest.foot + it * 1.5f) }
            "front-lever" -> wave(8f).let { rest.copy(trunk = rest.trunk + it, thigh = rest.thigh + it, shin = rest.shin + it, foot = rest.foot + it) }
            "iron-cross" -> rest.copy(arm = rest.arm + wave(7f) * 1.5f)
            "tuck-hang" -> wave(8f).let { rest.copy(trunk = rest.trunk + 2f * it, arm = rest.arm + 2f * it, thigh = rest.thigh + 2f * it, shin = rest.shin + 5f * it, foot = rest.foot + 2f * it) }
            "skin-the-cat" -> {
                val sequence = listOf(1, 2, 3, 4, 3, 2, 1)
                val position = (seconds % 18f) / 3f
                val index = position.toInt().coerceIn(0, 5)
                val fraction = position - index
                val eased = (1f - cos(PI.toFloat() * fraction)) / 2f
                interpolate(poses.getValue("skin_the_cat_${sequence[index]}_${skinNames[sequence[index] - 1]}"),
                    poses.getValue("skin_the_cat_${sequence[index + 1]}_${skinNames[sequence[index + 1] - 1]}"), eased)
            }
            else -> rest
        }
    }

    private fun interpolate(a: RigPose, b: RigPose, t: Float): RigPose {
        fun lerp(x: Float, y: Float) = x + (y - x) * t
        return RigPose(a.front, lerp(a.arm, b.arm), lerp(a.trunk, b.trunk),
            lerp(a.thigh, b.thigh), lerp(a.shin, b.shin), lerp(a.foot, b.foot))
    }

    private sealed interface Shape {
        data class Segment(val path: Path, val origin: RigPoint, val angle: Float, val outlined: Boolean) : Shape
        data class Circle(val center: RigPoint, val radius: Float, val outlined: Boolean = false) : Shape
        data class Ring(val hand: RigPoint) : Shape
    }

    private fun advance(point: RigPoint, length: Float, degrees: Float): RigPoint {
        val radians = degrees * PI.toFloat() / 180f
        return point + RigPoint(-sin(radians) * length, cos(radians) * length)
    }

    private fun rotate(point: RigPoint, pivot: RigPoint, degrees: Float): RigPoint {
        val r = degrees * PI.toFloat() / 180f
        val p = point - pivot
        return pivot + RigPoint(p.x * cos(r) - p.y * sin(r), p.x * sin(r) + p.y * cos(r))
    }

    private fun hand(shoulder: RigPoint, angle: Float): RigPoint =
        advance(shoulder, lengths.getValue("upperArm") + lengths.getValue("forearm") + 8f, angle)

    private fun shapes(pose: RigPose): Pair<List<Shape>, RigPoint> {
        val result = mutableListOf<Shape>()
        fun segment(name: String, origin: RigPoint, angle: Float, outlined: Boolean = false) {
            result.add(Shape.Segment(paths.getValue(name), origin, angle, outlined))
        }
        fun arm(shoulder: RigPoint, angle: Float) {
            val elbow = advance(shoulder, lengths.getValue("upperArm"), angle)
            segment("upperArm", shoulder, angle, true)
            segment("forearm", elbow, angle, true)
            result.add(Shape.Circle(hand(shoulder, angle), 11f, true))
        }
        fun leg(hip: RigPoint, thigh: Float, shin: Float, foot: Float, outlined: Boolean) {
            val knee = advance(hip, lengths.getValue("thigh"), thigh)
            val ankle = advance(knee, lengths.getValue("shin"), shin)
            segment("thigh", hip, thigh, outlined)
            segment("shin", knee, shin, outlined)
            segment("foot", ankle, foot, outlined)
        }
        if (pose.front) {
            val leftShoulder = frontShoulders[0]
            val rightShoulder = frontShoulders[1]
            val leftHand = hand(leftShoulder, pose.arm)
            val rightHand = hand(rightShoulder, -pose.arm)
            result.add(Shape.Ring(leftHand)); result.add(Shape.Ring(rightHand))
            result.add(Shape.Circle(frontHead, 30f))
            segment("torsoFront", RigPoint(0f, 0f), 0f)
            segment("pelvisFront", RigPoint(0f, 0f), 0f)
            arm(leftShoulder, pose.arm)
            leg(frontHips[0], -1.5f, -1.05f, 0f, false)
            arm(rightShoulder, -pose.arm)
            leg(frontHips[1], 1.5f, 1.05f, 0f, false)
            return result to RigPoint((leftHand.x + rightHand.x) / 2f, (leftHand.y + rightHand.y) / 2f)
        }
        val shoulder = sideShoulder
        val hand = hand(shoulder, pose.arm)
        result.add(Shape.Ring(hand))
        result.add(Shape.Circle(rotate(sideHead, shoulder, pose.trunk), 30f))
        val trunkOrigin = rotate(RigPoint(0f, 0f), shoulder, pose.trunk)
        segment("torsoSide", trunkOrigin, pose.trunk)
        segment("pelvisSide", trunkOrigin, pose.trunk)
        leg(rotate(sideHip, shoulder, pose.trunk), pose.thigh, pose.shin, pose.foot, true)
        arm(shoulder, pose.arm)
        return result to hand
    }

    private fun bounds(shapes: List<Shape>): RectF {
        val bounds = RectF()
        var first = true
        for (shape in shapes) {
            val rect = when (shape) {
                is Shape.Circle -> RectF(shape.center.x - shape.radius, shape.center.y - shape.radius, shape.center.x + shape.radius, shape.center.y + shape.radius)
                is Shape.Ring -> RectF(shape.hand.x - 20.5f, shape.hand.y - 54.5f, shape.hand.x + 20.5f, shape.hand.y + 6.5f)
                is Shape.Segment -> RectF().also {
                    shape.path.computeBounds(it, true)
                    val matrix = Matrix().apply {
                        setRotate(shape.angle)
                        postTranslate(shape.origin.x, shape.origin.y)
                    }
                    matrix.mapRect(it)
                    if (shape.outlined) it.inset(-2f, -2f)
                }
            }
            if (first) { bounds.set(rect); first = false } else bounds.union(rect)
        }
        return bounds
    }

    private val restGeometry = mutableMapOf<String, Pair<RectF, RigPoint>>()

    fun draw(canvas: Canvas, id: String, seconds: Float, animated: Boolean, center: RigPoint,
             scale: Float, screenTop: Float, fg: Int, secondary: Int, skinAnchor: RigPoint? = null) {
        val (bounds, restHand) = restGeometry.getOrPut(id) {
            val (restShapes, hand) = shapes(restPose(id))
            bounds(restShapes) to hand
        }
        val anchor = skinAnchor ?: RigPoint(
            center.x + (restHand.x - bounds.centerX()) * scale,
            center.y + (restHand.y - bounds.centerY()) * scale,
        )
        val (currentShapes, currentHand) = shapes(pose(id, seconds, animated))
        val origin = anchor - RigPoint(currentHand.x * scale, currentHand.y * scale)
        foreground.color = fg
        ringPaint.color = fg
        strapPaint.color = secondary

        canvas.save()
        canvas.translate(origin.x, origin.y)
        canvas.scale(scale, scale)
        for (ring in currentShapes.filterIsInstance<Shape.Ring>()) {
            canvas.drawLine(ring.hand.x, (screenTop - origin.y) / scale, ring.hand.x, ring.hand.y - 50f, strapPaint)
        }
        for (shape in currentShapes) {
            when (shape) {
                is Shape.Ring -> canvas.drawOval(shape.hand.x - 17f, shape.hand.y - 51f, shape.hand.x + 17f, shape.hand.y + 3f, ringPaint)
                is Shape.Circle -> {
                    canvas.drawCircle(shape.center.x, shape.center.y, shape.radius, foreground)
                    if (shape.outlined) canvas.drawCircle(shape.center.x, shape.center.y, shape.radius, outline)
                }
                is Shape.Segment -> {
                    canvas.save()
                    canvas.translate(shape.origin.x, shape.origin.y)
                    canvas.rotate(shape.angle)
                    canvas.drawPath(shape.path, foreground)
                    if (shape.outlined) canvas.drawPath(shape.path, outline)
                    canvas.restore()
                }
            }
        }
        canvas.restore()
    }

    private companion object {
        val skinNames = listOf("hang", "tuck", "inverted", "german_hang")
    }
}

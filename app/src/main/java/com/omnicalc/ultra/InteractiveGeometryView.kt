package com.omnicalc.ultra

import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import kotlin.math.*

class InteractiveGeometryView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    var shapeIndex: Int = 0
    var dims: Map<String, Double> = emptyMap()
    var theme: AppTheme = ThemeManager.THEMES["midnight"]!!
        set(value) {
            field = value
            invalidate()
        }

    var yaw: Float = 0.55f
    var pitch: Float = 0.38f
    var zoom: Float = 1.0f

    private var lastX = 0f
    private var lastY = 0f

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 6f
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3.5f
    }
    private val dashPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
        pathEffect = DashPathEffect(floatArrayOf(12f, 8f), 0f)
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val gridPaint = Paint().apply {
        strokeWidth = 1.5f
    }

    private val scaleDetector = ScaleGestureDetector(context, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            zoom = (zoom * detector.scaleFactor).coerceIn(0.45f, 2.5f)
            invalidate()
            return true
        }
    })

    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastX = event.x
                lastY = event.y
            }
            MotionEvent.ACTION_MOVE -> {
                if (!scaleDetector.isInProgress) {
                    val dx = event.x - lastX
                    val dy = event.y - lastY
                    yaw += dx * 0.015f
                    pitch = (pitch + dy * 0.015f).coerceIn(-1.4f, 1.4f)
                    lastX = event.x
                    lastY = event.y
                    invalidate()
                }
            }
        }
        return true
    }

    private fun dim(key: String, default: Double = 1.0): Double {
        val v = dims[key]
        return if (v != null && v > 0) v else default
    }

    private fun project3D(x: Double, y: Double, z: Double, cx: Float, cy: Float, scale: Double): Pair<Float, Float> {
        val ay = yaw.toDouble()
        val ax = pitch.toDouble()
        val x1 = x * cos(ay) + z * sin(ay)
        val z1 = -x * sin(ay) + z * cos(ay)
        val y2 = y * cos(ax) - z1 * sin(ax)
        val z2 = y * sin(ax) + z1 * cos(ax)
        val persp = (3.4 / (3.4 + z2 * 0.35)) * zoom
        return Pair((cx + x1 * scale * persp).toFloat(), (cy + y2 * scale * persp).toFloat())
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(theme.bgDisplay)
        strokePaint.color = theme.shapeStroke
        glowPaint.color = theme.accentGlow
        dashPaint.color = theme.accentGlow
        fillPaint.color = theme.shapeFill
        gridPaint.color = theme.borderSubtle

        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f
        val cy = h / 2f

        var gx = 0f
        while (gx < w) { canvas.drawLine(gx, 0f, gx, h, gridPaint); gx += 48f }
        var gy = 0f
        while (gy < h) { canvas.drawLine(0f, gy, w, gy, gridPaint); gy += 48f }

        val baseScale = min(w, h) * 0.32f * zoom

        when (shapeIndex) {
            0 -> { // Circle
                canvas.drawCircle(cx, cy, baseScale, fillPaint)
                canvas.drawCircle(cx, cy, baseScale, strokePaint)
                canvas.drawLine(cx, cy, cx + baseScale, cy, dashPaint)
            }
            1 -> { // Rectangle
                val lv = dim("l", 8.0)
                val wv = dim("w", 5.0)
                val m = max(lv, wv)
                val hw = ((lv / m) * baseScale * 1.3f).toFloat()
                val hh = ((wv / m) * baseScale).toFloat()
                canvas.drawRect(cx - hw, cy - hh, cx + hw, cy + hh, fillPaint)
                canvas.drawRect(cx - hw, cy - hh, cx + hw, cy + hh, strokePaint)
                canvas.drawLine(cx - hw, cy - hh, cx + hw, cy + hh, dashPaint)
            }
            2 -> { // Triangle
                val path = Path().apply {
                    moveTo(cx, cy - baseScale)
                    lineTo(cx - baseScale * 1.1f, cy + baseScale * 0.8f)
                    lineTo(cx + baseScale * 1.1f, cy + baseScale * 0.8f)
                    close()
                }
                canvas.drawPath(path, fillPaint)
                canvas.drawPath(path, strokePaint)
            }
            3, 4 -> { // Trapezoids
                val ba = dim("a", 4.0)
                val bb = dim("b", 8.0)
                val m = max(ba, bb)
                val wa = ((ba / m) * baseScale * 1.1f).toFloat()
                val wb = ((bb / m) * baseScale * 1.1f).toFloat()
                val hh = baseScale * 0.8f
                val path = Path().apply {
                    moveTo(cx - wa, cy - hh)
                    lineTo(cx + wa, cy - hh)
                    lineTo(cx + wb, cy + hh)
                    lineTo(cx - wb, cy + hh)
                    close()
                }
                canvas.drawPath(path, fillPaint)
                canvas.drawPath(path, strokePaint)
            }
            5 -> { // Sphere 3D
                canvas.drawCircle(cx, cy, baseScale, fillPaint)
                canvas.drawCircle(cx, cy, baseScale, strokePaint)
                for (i in 0..2) {
                    val rx = abs(baseScale * cos(yaw + i * (PI.toFloat() / 3f)))
                    canvas.drawOval(cx - rx, cy - baseScale, cx + rx, cy + baseScale, glowPaint)
                }
                canvas.drawOval(cx - baseScale, cy - baseScale * 0.32f, cx + baseScale, cy + baseScale * 0.32f, dashPaint)
            }
            6 -> { // Cylinder 3D
                val rv = dim("r", 3.0)
                val hv = dim("h", 6.0)
                val m = max(rv * 2.0, hv)
                val rn = (rv / m) * 1.5
                val hn = (hv / m) * 1.2
                val sc = min(w, h) * 0.28
                val segs = 24
                val topPath = Path()
                val botPath = Path()
                for (i in 0 until segs) {
                    val th = (2.0 * PI * i) / segs
                    val pt = project3D(rn * cos(th), -hn, rn * sin(th), cx, cy, sc)
                    val pb = project3D(rn * cos(th), hn, rn * sin(th), cx, cy, sc)
                    if (i == 0) { topPath.moveTo(pt.first, pt.second); botPath.moveTo(pb.first, pb.second) }
                    else { topPath.lineTo(pt.first, pt.second); botPath.lineTo(pb.first, pb.second) }
                    if (i % 6 == 0) canvas.drawLine(pt.first, pt.second, pb.first, pb.second, glowPaint)
                }
                topPath.close(); botPath.close()
                canvas.drawPath(botPath, fillPaint); canvas.drawPath(botPath, strokePaint)
                canvas.drawPath(topPath, fillPaint); canvas.drawPath(topPath, glowPaint)
            }
            7 -> { // Cone 3D
                val rv = dim("r", 3.0)
                val hv = dim("h", 6.0)
                val m = max(rv * 2.0, hv)
                val rn = (rv / m) * 1.5
                val hn = (hv / m) * 1.2
                val sc = min(w, h) * 0.28
                val apex = project3D(0.0, -hn, 0.0, cx, cy, sc)
                val basePath = Path()
                val segs = 24
                for (i in 0 until segs) {
                    val th = (2.0 * PI * i) / segs
                    val pb = project3D(rn * cos(th), hn, rn * sin(th), cx, cy, sc)
                    if (i == 0) basePath.moveTo(pb.first, pb.second) else basePath.lineTo(pb.first, pb.second)
                    if (i % 4 == 0) canvas.drawLine(apex.first, apex.second, pb.first, pb.second, glowPaint)
                }
                basePath.close()
                canvas.drawPath(basePath, fillPaint); canvas.drawPath(basePath, strokePaint)
            }
            else -> { // Cube & Rectangular Prism 3D
                val lv = if (shapeIndex == 8) 1.0 else dim("l", 8.0)
                val wv = if (shapeIndex == 8) 1.0 else dim("w", 5.0)
                val hv = if (shapeIndex == 8) 1.0 else dim("h", 4.0)
                val m = max(lv, max(wv, hv))
                val sx = (lv / m) * 1.2
                val sy = (hv / m) * 1.0
                val sz = (wv / m) * 1.0
                val sc = min(w, h) * 0.26
                val verts = listOf(
                    Triple(-sx, -sy, -sz), Triple(sx, -sy, -sz), Triple(sx, sy, -sz), Triple(-sx, sy, -sz),
                    Triple(-sx, -sy, sz), Triple(sx, -sy, sz), Triple(sx, sy, sz), Triple(-sx, sy, sz)
                ).map { project3D(it.first, it.second, it.third, cx, cy, sc) }
                val edges = listOf(
                    0 to 1, 1 to 2, 2 to 3, 3 to 0,
                    4 to 5, 5 to 6, 6 to 7, 7 to 4,
                    0 to 4, 1 to 5, 2 to 6, 3 to 7
                )
                for ((a, b) in edges) {
                    canvas.drawLine(verts[a].first, verts[a].second, verts[b].first, verts[b].second, glowPaint)
                }
            }
        }
    }
}

package com.blackhole.launcher

import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** High-contrast monochrome black hole with a rotating, luminous accretion disk. */
class BlackHoleView(context: Context) : View(context) {
    var animationIsEnabled: Boolean = true
        set(value) { field = value; invalidate() }
    var compassBearing: Float = 0f
        set(value) { field = value; invalidate() }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var phase = 0f
    private val stars = List(110) { i ->
        Star(((i * 73 + 19) % 997) / 997f, ((i * 137 + 31) % 991) / 991f,
            0.55f + (i % 4) * 0.32f, 45 + (i * 17 % 145))
    }
    private data class Star(val x: Float, val y: Float, val radius: Float, val alpha: Int)

    init { setLayerType(LAYER_TYPE_SOFTWARE, null) }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val d = resources.displayMetrics.density
        val cx = width / 2f
        val cy = height / 2f

        paint.style = Paint.Style.FILL
        paint.maskFilter = null
        stars.forEachIndexed { i, star ->
            val drift = if (animationIsEnabled) phase * (if (i % 2 == 0) 0.12f else -0.08f) else 0f
            paint.color = Color.WHITE
            paint.alpha = star.alpha
            canvas.drawCircle((star.x * width + drift * d + width) % width,
                star.y * height, star.radius * d, paint)
        }

        drawVortex(canvas, cx, cy, d)
        if (animationIsEnabled && visibility == VISIBLE && windowVisibility == VISIBLE) {
            phase = (phase + 0.55f) % 360f
            postInvalidateDelayed(32L)
        }
    }

    private fun drawVortex(canvas: Canvas, cx: Float, cy: Float, d: Float) {
        val pulse = if (animationIsEnabled) sin(phase * PI / 90.0).toFloat() else 0f
        val tilt = -24f + pulse * 1.8f
        val rx = 116f * d
        val ry = 62f * d

        canvas.save()
        canvas.rotate(tilt, cx, cy)

        // Diffuse outer glow.
        paint.style = Paint.Style.STROKE
        paint.color = Color.WHITE
        paint.alpha = 55
        paint.strokeWidth = (29f + pulse * 3f) * d
        paint.maskFilter = BlurMaskFilter(22f * d, BlurMaskFilter.Blur.NORMAL)
        canvas.drawOval(RectF(cx-rx, cy-ry, cx+rx, cy+ry), paint)
        paint.maskFilter = null

        // Wide, layered luminous disk. Different arcs create an uneven energetic rim.
        paint.alpha = 38
        paint.strokeWidth = 34f * d
        canvas.drawArc(RectF(cx-rx, cy-ry, cx+rx, cy+ry), 12f, 330f, false, paint)
        paint.alpha = 150
        paint.strokeWidth = 17f * d
        canvas.drawArc(RectF(cx-rx*0.96f, cy-ry*0.96f, cx+rx*0.96f, cy+ry*0.96f),
            190f + phase, 155f, false, paint)
        paint.alpha = 230
        paint.strokeWidth = 5f * d
        canvas.drawArc(RectF(cx-rx*0.91f, cy-ry*0.91f, cx+rx*0.91f, cy+ry*0.91f),
            8f - phase*0.7f, 155f, false, paint)
        paint.alpha = 185
        paint.strokeWidth = 2f * d
        canvas.drawOval(RectF(cx-rx*0.82f, cy-ry*0.82f, cx+rx*0.82f, cy+ry*0.82f), paint)

        // Fine turbulent filaments sweep away from one side of the disk.
        paint.alpha = 105
        paint.strokeWidth = 1.2f * d
        for (i in 0 until 13) {
            val inset = i * 2.2f * d
            val start = 205f + i * 1.8f + phase * (if (i % 2 == 0) 0.5f else -0.35f)
            canvas.drawArc(
                RectF(cx-rx-inset, cy-ry-inset*0.48f, cx+rx+inset, cy+ry+inset*0.48f),
                start, 112f, false, paint
            )
        }

        // Bright moving hot spots along the accretion disk.
        paint.style = Paint.Style.FILL
        for (i in 0 until 34) {
            val a = (i * (360.0 / 34.0) + phase * (if (i % 2 == 0) 1.1 else -0.72)) * PI / 180.0
            val px = cx + cos(a).toFloat() * rx * 0.92f
            val py = cy + sin(a).toFloat() * ry * 0.92f
            paint.alpha = 65 + (i * 31 % 175)
            val radius = (0.6f + (i % 4) * 0.42f) * d
            canvas.drawCircle(px, py, radius, paint)
        }

        // Event horizon covers the inner part of the disk.
        paint.color = Color.BLACK
        paint.alpha = 255
        canvas.drawOval(RectF(cx-53f*d, cy-38f*d, cx+53f*d, cy+38f*d), paint)

        // Thin photon rim around the black event horizon.
        paint.style = Paint.Style.STROKE
        paint.color = Color.WHITE
        paint.alpha = 230
        paint.strokeWidth = 2.4f * d
        paint.maskFilter = BlurMaskFilter(4f*d, BlurMaskFilter.Blur.NORMAL)
        canvas.drawOval(RectF(cx-54f*d, cy-39f*d, cx+54f*d, cy+39f*d), paint)
        paint.maskFilter = null

        // Foreground crescent gives the disk a layered, three-dimensional look.
        paint.alpha = 240
        paint.strokeWidth = 4f * d
        canvas.drawArc(RectF(cx-65f*d, cy-45f*d, cx+65f*d, cy+45f*d),
            12f, 155f, false, paint)

        canvas.restore()
    }
}

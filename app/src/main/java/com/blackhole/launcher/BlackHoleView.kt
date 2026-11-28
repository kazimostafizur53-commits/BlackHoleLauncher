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

/** Animated black hole rendered strictly in black, white and grayscale. */
class BlackHoleView(context: Context) : View(context) {
    var animationIsEnabled: Boolean = true
        set(value) { field = value; invalidate() }
    var compassBearing: Float = 0f
        set(value) { field = value; invalidate() }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var phase = 0f
    private val stars = List(100) { i ->
        Star(((i * 73 + 19) % 997) / 997f, ((i * 137 + 31) % 991) / 991f,
            0.7f + (i % 4) * 0.38f, 70 + (i * 17 % 150))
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
            val drift = if (animationIsEnabled) phase * (if (i % 2 == 0) 0.22f else -0.16f) else 0f
            paint.color = Color.WHITE
            paint.alpha = star.alpha
            canvas.drawCircle((star.x * width + drift * d + width) % width,
                star.y * height, star.radius * d, paint)
        }

        drawBlackHole(canvas, cx, cy, d)
        if (animationIsEnabled && visibility == VISIBLE && windowVisibility == VISIBLE) {
            phase = (phase + 1.1f) % 360f
            postInvalidateDelayed(32L)
        }
    }

    private fun drawBlackHole(canvas: Canvas, cx: Float, cy: Float, d: Float) {
        val rotation = phase + compassBearing * 0.08f
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 18f * d
        paint.color = Color.WHITE
        paint.alpha = 35
        paint.maskFilter = BlurMaskFilter(18f * d, BlurMaskFilter.Blur.NORMAL)
        canvas.drawOval(RectF(cx - 112f*d, cy - 62f*d, cx + 112f*d, cy + 62f*d), paint)
        paint.maskFilter = null

        canvas.save()
        canvas.rotate(rotation, cx, cy)
        paint.strokeWidth = 13f * d
        paint.alpha = 90
        val outer = RectF(cx - 112f*d, cy - 62f*d, cx + 112f*d, cy + 62f*d)
        canvas.drawArc(outer, 8f, 164f, false, paint)
        canvas.drawArc(outer, 188f, 164f, false, paint)

        paint.strokeWidth = 5f * d
        paint.alpha = 235
        val inner = RectF(cx - 101f*d, cy - 53f*d, cx + 101f*d, cy + 53f*d)
        canvas.drawArc(inner, 5f, 170f, false, paint)
        paint.alpha = 170
        canvas.drawArc(inner, 185f, 170f, false, paint)

        paint.strokeWidth = 1.5f * d
        paint.alpha = 190
        canvas.drawOval(RectF(cx - 87f*d, cy - 43f*d, cx + 87f*d, cy + 43f*d), paint)
        paint.strokeWidth = 1f * d
        paint.alpha = 100
        canvas.drawOval(RectF(cx - 122f*d, cy - 68f*d, cx + 122f*d, cy + 68f*d), paint)

        paint.style = Paint.Style.FILL
        for (i in 0 until 18) {
            val angle = (i * 20.0 + phase * (1.0 + (i % 3) * 0.12)) * PI / 180.0
            val rx = (92f + (i % 4) * 7f) * d
            val ry = (45f + (i % 4) * 4f) * d
            paint.alpha = 100 + (i * 9 % 150)
            canvas.drawCircle(cx + cos(angle).toFloat() * rx,
                cy + sin(angle).toFloat() * ry, (0.8f + (i % 3) * 0.45f) * d, paint)
        }
        canvas.restore()

        paint.style = Paint.Style.FILL
        paint.color = Color.BLACK
        paint.alpha = 255
        canvas.drawCircle(cx, cy, 39f*d, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 3f*d
        paint.color = Color.WHITE
        paint.alpha = 235
        paint.maskFilter = BlurMaskFilter(5f*d, BlurMaskFilter.Blur.NORMAL)
        canvas.drawCircle(cx, cy, 40f*d, paint)
        paint.maskFilter = null
        paint.style = Paint.Style.FILL
        paint.color = Color.BLACK
        paint.alpha = 255
        canvas.drawCircle(cx, cy, 37f*d, paint)
    }
}

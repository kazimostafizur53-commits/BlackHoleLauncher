package com.blackhole.launcher

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View

class BlackHoleView(context: Context) : View(context) {

    var animationIsEnabled: Boolean = true
        set(value) {
            field = value
            invalidate()
        }

    var compassBearing: Float = 0f
        set(value) {
            field = value
            invalidate()
        }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stars = List(72) { index ->
        val x = ((index * 73 + 19) % 997) / 997f
        val y = ((index * 137 + 31) % 991) / 991f
        val radius = 1f + (index % 3) * 0.5f
        Star(x, y, radius)
    }

    private var animationPhase = 0f

    private data class Star(
        val x: Float,
        val y: Float,
        val radius: Float
    )

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val centerX = width / 2f
        val centerY = height / 2f
        val density = resources.displayMetrics.density

        paint.style = Paint.Style.FILL
        paint.color = Color.WHITE
        paint.alpha = 145

        stars.forEach { star ->
            canvas.drawCircle(
                star.x * width,
                star.y * height,
                star.radius * density,
                paint
            )
        }

        if (!animationIsEnabled) {
            drawStaticBlackHole(canvas, centerX, centerY, density)
            return
        }

        animationPhase = (animationPhase + 0.012f) % 360f

        canvas.save()
        canvas.rotate(
            animationPhase + compassBearing,
            centerX,
            centerY
        )

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 8f * density
        paint.color = Color.WHITE
        paint.alpha = 85
        canvas.drawOval(
            centerX - 76f * density,
            centerY - 25f * density,
            centerX + 76f * density,
            centerY + 25f * density,
            paint
        )

        paint.strokeWidth = 3f * density
        paint.alpha = 210
        canvas.drawOval(
            centerX - 62f * density,
            centerY - 18f * density,
            centerX + 62f * density,
            centerY + 18f * density,
            paint
        )

        canvas.restore()

        drawEventHorizon(canvas, centerX, centerY, density)

        if (windowVisibility == VISIBLE && visibility == VISIBLE) {
            postInvalidateDelayed(50L)
        }
    }

    private fun drawStaticBlackHole(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        density: Float
    ) {
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f * density
        paint.color = Color.WHITE
        paint.alpha = 190
        canvas.drawCircle(centerX, centerY, 42f * density, paint)

        paint.style = Paint.Style.FILL
        paint.color = Color.BLACK
        paint.alpha = 255
        canvas.drawCircle(centerX, centerY, 38f * density, paint)
    }

    private fun drawEventHorizon(
        canvas: Canvas,
        centerX: Float,
        centerY: Float,
        density: Float
    ) {
        paint.style = Paint.Style.FILL
        paint.color = Color.BLACK
        paint.alpha = 255
        canvas.drawCircle(centerX, centerY, 28f * density, paint)

        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2f * density
        paint.color = Color.WHITE
        paint.alpha = 170
        canvas.drawCircle(centerX, centerY, 29f * density, paint)

        paint.style = Paint.Style.FILL
        paint.color = Color.BLACK
        paint.alpha = 255
        canvas.drawCircle(centerX, centerY, 25f * density, paint)
    }
}

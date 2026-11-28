package com.blackhole.launcher

import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Cinematic monochrome black hole: dark event horizon and a flowing luminous disk. */
class BlackHoleView(context: Context) : View(context) {
    var animationIsEnabled = true
        set(value) { field = value; invalidate() }
    var compassBearing = 0f
        set(value) { field = value; invalidate() }

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private var phase = 0f
    private val stars = List(105) { i ->
        Star(((i * 73 + 19) % 997) / 997f, ((i * 137 + 31) % 991) / 991f,
            0.55f + (i % 4) * 0.3f, 55 + (i * 17 % 150))
    }
    private data class Star(val x: Float, val y: Float, val radius: Float, val alpha: Int)

    init { setLayerType(LAYER_TYPE_SOFTWARE, null) }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val density = resources.displayMetrics.density
        val scale = minOf(width / (300f * density), height / (230f * density)).coerceAtLeast(0.5f)
        val d = density * scale
        val cx = width / 2f
        val cy = height / 2f

        p.style = Paint.Style.FILL
        p.maskFilter = null
        stars.forEachIndexed { i, s ->
            val drift = if (animationIsEnabled) phase * (if (i % 2 == 0) .10f else -.07f) else 0f
            p.color = Color.WHITE
            p.alpha = s.alpha
            canvas.drawCircle((s.x * width + drift * d + width) % width,
                s.y * height, s.radius * d, p)
        }

        drawDisk(canvas, cx, cy, d)
        if (animationIsEnabled && visibility == VISIBLE && windowVisibility == VISIBLE) {
            phase = (phase + .7f) % 360f
            postInvalidateDelayed(32L)
        }
    }

    private fun drawDisk(c: Canvas, x: Float, y: Float, d: Float) {
        val t = phase
        val pulse = sin(t * PI / 90.0).toFloat()
        c.save()
        c.rotate(-17f + pulse * 1.2f, x, y)

        // A diffuse halo gives the disk a bright, photographic glow.
        p.style = Paint.Style.STROKE
        p.color = Color.WHITE
        p.alpha = 70
        p.strokeWidth = 35f * d
        p.maskFilter = BlurMaskFilter(25f * d, BlurMaskFilter.Blur.NORMAL)
        c.drawOval(RectF(x-111f*d, y-58f*d, x+111f*d, y+58f*d), p)
        p.maskFilter = null

        // Broad crescent-like flow: bright on the near side, softer on the far side.
        p.alpha = 38
        p.strokeWidth = 31f * d
        c.drawArc(RectF(x-112f*d, y-59f*d, x+112f*d, y+59f*d), 188f, 300f, false, p)
        p.alpha = 210
        p.strokeWidth = 13f * d
        c.drawArc(RectF(x-105f*d, y-54f*d, x+105f*d, y+54f*d),
            198f + t*.25f, 142f, false, p)
        p.alpha = 245
        p.strokeWidth = 5f * d
        c.drawArc(RectF(x-100f*d, y-50f*d, x+100f*d, y+50f*d),
            205f - t*.3f, 135f, false, p)

        // Tapered stream of hot gas falling toward the hole from the upper-left.
        val stream = Path().apply {
            moveTo(x-145f*d, y-44f*d)
            cubicTo(x-91f*d, y-80f*d, x-73f*d, y-61f*d, x-43f*d, y-35f*d)
            cubicTo(x-15f*d, y-11f*d, x+5f*d, y-6f*d, x+39f*d, y-10f*d)
        }
        p.style = Paint.Style.STROKE
        p.strokeCap = Paint.Cap.ROUND
        p.strokeJoin = Paint.Join.ROUND
        p.alpha = 75
        p.strokeWidth = 22f*d
        p.maskFilter = BlurMaskFilter(15f*d, BlurMaskFilter.Blur.NORMAL)
        c.drawPath(stream, p)
        p.maskFilter = null
        p.alpha = 195
        p.strokeWidth = 8f*d
        c.drawPath(stream, p)
        p.alpha = 245
        p.strokeWidth = 2f*d
        c.drawPath(stream, p)

        // Multiple thin turbulent filaments create the flowing, layered texture.
        for (i in 0 until 24) {
            val offset = i * 1.65f * d
            val path = Path().apply {
                moveTo(x-137f*d + offset*.28f, y-39f*d-offset*.42f)
                cubicTo(x-88f*d, y-72f*d-offset*.28f,
                    x-57f*d, y-48f*d+offset*.12f,
                    x-24f*d, y-23f*d+offset*.10f)
                cubicTo(x+22f*d, y+9f*d+offset*.18f,
                    x+75f*d, y+21f*d+offset*.2f,
                    x+116f*d, y-5f*d+offset*.1f)
            }
            p.alpha = 35 + (i * 7 % 100)
            p.strokeWidth = (.45f + (i % 3)*.28f)*d
            c.drawPath(path, p)
        }

        // The black event horizon occludes the center of the disk.
        p.style = Paint.Style.FILL
        p.color = Color.BLACK
        p.alpha = 255
        c.drawCircle(x, y, 39f*d, p)

        // Thin photon ring, softly glowing in white.
        p.style = Paint.Style.STROKE
        p.color = Color.WHITE
        p.alpha = 205
        p.strokeWidth = 2.5f*d
        p.maskFilter = BlurMaskFilter(5f*d, BlurMaskFilter.Blur.NORMAL)
        c.drawCircle(x, y, 40f*d, p)
        p.maskFilter = null

        // A foreground luminous arc passes in front of the event horizon.
        p.alpha = 235
        p.strokeWidth = 3.2f*d
        c.drawArc(RectF(x-49f*d, y-36f*d, x+49f*d, y+36f*d),
            12f + t*.22f, 154f, false, p)

        // Orbiting hot spots move along the outer rim.
        p.style = Paint.Style.FILL
        for (i in 0 until 28) {
            val a = (i*360.0/28.0 + t*(if (i%2==0) 1.0 else -.65))*PI/180.0
            p.alpha = 70 + (i*29%175)
            c.drawCircle(x+cos(a).toFloat()*100f*d,
                y+sin(a).toFloat()*49f*d, (.65f+(i%3)*.35f)*d, p)
        }
        c.restore()
    }
}

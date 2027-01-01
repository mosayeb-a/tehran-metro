package com.ma.tehro.feature.map.city

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import com.ma.tehro.common.COLOR_LINE_1
import com.ma.tehro.common.COLOR_LINE_2
import com.ma.tehro.common.COLOR_LINE_3
import com.ma.tehro.common.COLOR_LINE_4
import com.ma.tehro.common.COLOR_LINE_5
import com.ma.tehro.common.COLOR_LINE_6
import com.ma.tehro.common.COLOR_LINE_7
import kotlin.math.min

enum class StationMarkerShape { PIN, DOT }

class StationMarkerDrawable(
    private val lineNumbers: List<Int>,
    private val shape: StationMarkerShape = StationMarkerShape.PIN,
) : Drawable() {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = OUTLINE
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    private val path = Path()
    private val oval = RectF()

    override fun draw(canvas: Canvas) {
        if (bounds.width() <= 0 || bounds.height() <= 0) return
        val colors = lineNumbers.distinct().mapNotNull(::lineColor)
        when (shape) {
            StationMarkerShape.PIN -> drawPin(canvas, colors)
            StationMarkerShape.DOT -> drawDot(canvas, colors)
        }
    }

    private fun drawPin(canvas: Canvas, colors: List<Int>) {
        val w = bounds.width().toFloat()
        val h = bounds.height().toFloat()
        val stroke = w * 0.075f
        strokePaint.strokeWidth = stroke
        val inset = stroke / 2f + 0.5f

        val cx = bounds.exactCenterX()
        val r = min(w / 2f - inset, (h - 2 * inset) * 0.40f)
        val cy = bounds.top + inset + r
        val needleStartY = cy + r * 0.90f
        val tipY = bounds.bottom - inset
        val neck = r * 0.12f

        path.reset()
        path.moveTo(cx - r, cy)
        path.cubicTo(cx - r, cy - r * 0.55f, cx - r * 0.55f, cy - r, cx, cy - r)
        path.cubicTo(cx + r * 0.55f, cy - r, cx + r, cy - r * 0.55f, cx + r, cy)
        path.cubicTo(cx + r, cy + r * 0.55f, cx + r * 0.55f, cy + r * 0.90f, cx + r * 0.45f, needleStartY)
        path.cubicTo(cx + neck * 0.8f, needleStartY + r * 0.15f, cx + neck * 0.3f, tipY - r * 0.3f, cx, tipY)
        path.cubicTo(cx - neck * 0.3f, tipY - r * 0.3f, cx - neck * 0.8f, needleStartY + r * 0.15f, cx - r * 0.45f, needleStartY)
        path.cubicTo(cx - r * 0.55f, cy + r * 0.90f, cx - r, cy + r * 0.55f, cx - r, cy)
        path.close()

        if (colors.size <= 1) {
            fillPaint.color = colors.firstOrNull() ?: Color.GRAY
            canvas.drawPath(path, fillPaint)
        } else {
            canvas.save()
            canvas.clipPath(path)
            val left = cx - r
            val band = 2 * r / colors.size
            colors.forEachIndexed { i, c ->
                fillPaint.color = c
                val l = if (i == 0) bounds.left.toFloat() else left + band * i
                val rr = if (i == colors.lastIndex) bounds.right.toFloat() else left + band * (i + 1)
                canvas.drawRect(l, bounds.top.toFloat(), rr, bounds.bottom.toFloat(), fillPaint)
            }
            canvas.restore()
        }
        canvas.drawPath(path, strokePaint)

        val dotR = r * 0.38f
        fillPaint.color = Color.WHITE
        canvas.drawCircle(cx, cy, dotR, fillPaint)
        strokePaint.strokeWidth = stroke * 0.6f
        canvas.drawCircle(cx, cy, dotR, strokePaint)
    }

    private fun drawDot(canvas: Canvas, colors: List<Int>) {
        val cx = bounds.exactCenterX()
        val cy = bounds.exactCenterY()
        val outer = min(bounds.width(), bounds.height()) / 2f - 0.5f
        val ring = outer * 0.16f
        val white = outer * 0.20f

        fillPaint.color = OUTLINE
        canvas.drawCircle(cx, cy, outer, fillPaint)
        fillPaint.color = Color.WHITE
        canvas.drawCircle(cx, cy, outer - ring, fillPaint)

        val inner = outer - ring - white
        if (colors.size <= 1) {
            fillPaint.color = colors.firstOrNull() ?: Color.GRAY
            canvas.drawCircle(cx, cy, inner, fillPaint)
        } else {
            oval.set(cx - inner, cy - inner, cx + inner, cy + inner)
            val sweep = 360f / colors.size
            colors.forEachIndexed { i, c ->
                fillPaint.color = c
                canvas.drawArc(oval, 90f + sweep * i, sweep, true, fillPaint)
            }
        }
    }

    private fun lineColor(line: Int): Int? = when (line) {
        1 -> COLOR_LINE_1.toInt()
        2 -> COLOR_LINE_2.toInt()
        3 -> COLOR_LINE_3.toInt()
        4 -> COLOR_LINE_4.toInt()
        5 -> COLOR_LINE_5.toInt()
        6 -> COLOR_LINE_6.toInt()
        7 -> COLOR_LINE_7.toInt()
        else -> null
    }

    override fun setAlpha(alpha: Int) {
        fillPaint.alpha = alpha
        strokePaint.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        fillPaint.colorFilter = colorFilter
        strokePaint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    override fun getIntrinsicWidth(): Int = if (shape == StationMarkerShape.PIN) 84 else 48
    override fun getIntrinsicHeight(): Int = if (shape == StationMarkerShape.PIN) 108 else 48

    private companion object {
        const val OUTLINE = 0xFF1B1B1B.toInt()
    }
}
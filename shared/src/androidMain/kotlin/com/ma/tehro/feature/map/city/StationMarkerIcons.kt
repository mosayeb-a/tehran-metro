package com.ma.tehro.feature.map.city

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.util.Base64
import com.binayshaw7777.leaflekt.LeaflektMarkerIconInfo
import com.ma.tehro.common.toFarsiNumber
import java.io.ByteArrayOutputStream
import kotlin.math.ceil
import kotlin.math.max

internal enum class MarkerTier { TINY, SMALL, PIN }

/**
 * Renders marker bitmaps (PNG data-URLs) for Leaflekt. Everything is drawn at SCALE x and displayed
 * at 1/SCALE in CSS px, so it stays sharp on high-dpi screens. Results are cached.
 */
internal object StationMarkerIcons {
    private const val SCALE = 3
    const val PIN_W = 28
    const val PIN_H = 36
    private const val TINY_SIZE = 9
    private const val SMALL_SIZE = 14
    private const val HIT_PAD = 4

    private val cache = HashMap<String, LeaflektMarkerIconInfo>()

    fun tierForZoom(zoom: Double): MarkerTier = when {
        zoom < 12.0 -> MarkerTier.TINY
        zoom < 14.0 -> MarkerTier.SMALL
        else -> MarkerTier.PIN
    }

    fun forLines(lines: List<Int>, tier: MarkerTier): LeaflektMarkerIconInfo {
        val key = lines.distinct().sorted()
        return synchronized(cache) {
            cache.getOrPut("m|$tier|$key") {
                when (tier) {
                    MarkerTier.PIN -> renderPin(key)
                    MarkerTier.SMALL -> renderDot(key, SMALL_SIZE)
                    MarkerTier.TINY -> renderDot(key, TINY_SIZE)
                }
            }
        }
    }

    fun bubble(nameFa: String, lines: List<Int>): LeaflektMarkerIconInfo {
        val key = lines.distinct().sorted()
        return synchronized(cache) { cache.getOrPut("b|$nameFa|$key") { renderBubble(nameFa, key) } }
    }

    private fun renderPin(lines: List<Int>): LeaflektMarkerIconInfo {
        val w = PIN_W * SCALE
        val h = PIN_H * SCALE
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        StationMarkerDrawable(lines, StationMarkerShape.PIN).apply { setBounds(0, 0, w, h) }.draw(Canvas(bmp))
        return icon(bmp, PIN_W, PIN_H, 0.5f, 1f)
    }

    private fun renderDot(lines: List<Int>, sizeCss: Int): LeaflektMarkerIconInfo {
        val total = sizeCss + 2 * HIT_PAD
        val px = total * SCALE
        val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val pad = HIT_PAD * SCALE
        StationMarkerDrawable(lines, StationMarkerShape.DOT).apply { setBounds(pad, pad, px - pad, px - pad) }
            .draw(Canvas(bmp))
        return icon(bmp, total, total, 0.5f, 0.5f)
    }

    private fun renderBubble(nameFa: String, lines: List<Int>): LeaflektMarkerIconInfo {
        val s = SCALE.toFloat()
        val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF111111.toInt(); textSize = 15f * s
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val linePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF777777.toInt(); textSize = 11f * s
        }
        val linesText = linesLabel(lines)
        val contentW = ceil(max(Layout.getDesiredWidth(nameFa, namePaint), Layout.getDesiredWidth(linesText, linePaint))).toInt()

        fun layout(text: String, paint: TextPaint) =
            StaticLayout.Builder.obtain(text, 0, text.length, paint, contentW)
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setTextDirection(TextDirectionHeuristics.RTL)
                .setIncludePad(false)
                .build()

        val nameL = layout(nameFa, namePaint)
        val lineL = layout(linesText, linePaint)

        val stroke = 1.6f * s
        val padX = 14f * s
        val padTop = 8f * s
        val padBottom = 9f * s
        val gap = 1f * s
        val tail = 7f * s
        val below = (PIN_H + 2) * s

        val bubbleW = contentW + 2 * padX
        val bubbleH = padTop + nameL.height + gap + lineL.height + padBottom
        val totalW = ceil(bubbleW + 2 * stroke).toInt()
        val totalH = ceil(bubbleH + tail + below + 2 * stroke).toInt()

        val bmp = Bitmap.createBitmap(totalW, totalH, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val rect = RectF(stroke, stroke, stroke + bubbleW, stroke + bubbleH)
        val cx = rect.centerX()
        val shape = Path().apply {
            addRoundRect(rect, bubbleH / 2.2f, bubbleH / 2.2f, Path.Direction.CW)
            op(Path().apply {
                moveTo(cx - 6f * s, rect.bottom - 1f)
                lineTo(cx, rect.bottom + tail)
                lineTo(cx + 6f * s, rect.bottom - 1f)
                close()
            }, Path.Op.UNION)
        }
        c.drawPath(shape, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = Color.WHITE })
        c.drawPath(shape, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; color = 0xFF1B1B1B.toInt(); strokeWidth = stroke
            strokeJoin = Paint.Join.ROUND
        })

        c.save()
        c.translate(rect.left + padX, rect.top + padTop)
        nameL.draw(c)
        c.translate(0f, nameL.height + gap)
        lineL.draw(c)
        c.restore()

        return icon(bmp, ceil(totalW / s).toInt(), ceil(totalH / s).toInt(), 0.5f, 1f)
    }

    private fun linesLabel(lines: List<Int>): String {
        val n = lines.map { it.toFarsiNumber() }
        return when (n.size) {
            0 -> ""
            1 -> "خط ${n[0]}"
            else -> "خط ${n.dropLast(1).joinToString("، ")} و ${n.last()}"
        }
    }

    private fun icon(bmp: Bitmap, wCss: Int, hCss: Int, ax: Float, ay: Float): LeaflektMarkerIconInfo {
        val out = ByteArrayOutputStream().also { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
        return LeaflektMarkerIconInfo(
            dataUrl = "data:image/png;base64," + Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP),
            widthPx = wCss, heightPx = hCss, anchorFractionX = ax, anchorFractionY = ay,
        )
    }
}
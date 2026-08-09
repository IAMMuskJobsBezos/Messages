package org.fossify.messages.extensions

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import androidx.core.content.ContextCompat
import org.fossify.messages.R

/**
 * The handoff spec wants every avatar the same brand colour (byzantium initial on a light
 * byzantium circle), not Commons' default per-contact hash-based palette
 * (SimpleContactsHelper.getContactLetterIcon picks from a multi-colour list keyed off
 * name.hashCode()). Passed as loadContactImage's placeholderImage, this covers both the
 * loading state and the no-photo fallback.
 */
fun Context.getInitialsAvatar(name: String, diameterPx: Int): Drawable {
    val letter = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "#"
    val fillColor = ContextCompat.getColor(this, R.color.eb_accent_12)
    val textColor = ContextCompat.getColor(this, R.color.eb_accent)

    val bitmap = Bitmap.createBitmap(diameterPx, diameterPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val radius = diameterPx / 2f

    val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillColor }
    canvas.drawCircle(radius, radius, radius, circlePaint)

    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        textAlign = Paint.Align.CENTER
        textSize = diameterPx * 0.4f
        isFakeBoldText = true
    }
    val textY = radius - (textPaint.descent() + textPaint.ascent()) / 2f
    canvas.drawText(letter, radius, textY, textPaint)

    return BitmapDrawable(resources, bitmap)
}

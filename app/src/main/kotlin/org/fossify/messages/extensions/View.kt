package org.fossify.messages.extensions

import android.animation.ObjectAnimator
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.core.animation.doOnStart
import androidx.core.view.isVisible

fun View.showWithAnimation(duration: Long = 250L) {
    if (!isVisible) {
        ObjectAnimator.ofFloat(
            this, "alpha", 0f, 1f
        ).apply {
            this.duration = duration
            doOnStart { visibility = View.VISIBLE }
        }.start()
    }
}

// Solid-fill pill buttons invert to an outline on press so elders get a visible touch
// confirmation, matching Phone's keypad Call button / 911 dialog - mandated by
// ~/Downloads/shared-app-spec/01-button-press-feedback.md for every solid-color button. Colors
// are dynamic (theme primary), so this is built in code rather than as a static XML selector.
fun setupInvertingPillButton(button: View, icon: ImageView, label: TextView, fillColor: Int, contrastColor: Int) {
    val density = button.resources.displayMetrics.density
    fun pill(fillArg: Int, strokeArg: Int?) = GradientDrawable().apply {
        shape = GradientDrawable.RECTANGLE
        cornerRadius = 28 * density
        setColor(fillArg)
        if (strokeArg != null) {
            setStroke((2 * density).toInt(), strokeArg)
        }
    }

    button.background = StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_pressed), pill(contrastColor, fillColor))
        addState(intArrayOf(), pill(fillColor, null))
    }

    val contentColors = ColorStateList(
        arrayOf(intArrayOf(android.R.attr.state_pressed), intArrayOf()),
        intArrayOf(fillColor, contrastColor)
    )
    icon.imageTintList = contentColors
    label.setTextColor(contentColors)
}


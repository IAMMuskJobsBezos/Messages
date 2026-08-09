package org.fossify.messages.extensions

import android.graphics.drawable.GradientDrawable
import androidx.recyclerview.widget.DividerItemDecoration
import androidx.recyclerview.widget.RecyclerView

fun RecyclerView.addDividerIfNeeded() {
    if (itemDecorationCount == 0) {
        // eb_divider/eb_separator_height, not Commons' default divider_grey/divider_height -
        // for rows whose own layout doesn't already draw a separator (contact rows, search
        // results), so the line still matches the spec's 2px rgba(36,16,48,.1) everywhere else
        val divider = DividerItemDecoration(context, DividerItemDecoration.VERTICAL).apply {
            setDrawable(GradientDrawable().apply {
                setColor(resources.getColor(org.fossify.messages.R.color.eb_divider, context.theme))
                setSize(0, resources.getDimensionPixelSize(org.fossify.messages.R.dimen.eb_separator_height))
            })
        }
        addItemDecoration(divider)
    }
}

fun RecyclerView.onScroll(
    onScrolled: ((dx: Int, dy: Int) -> Unit),
    onScrollStateChanged: ((newState: Int) -> Unit)
) {
    addOnScrollListener(object : RecyclerView.OnScrollListener() {
        override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
            onScrolled.invoke(dx, dy)
        }

        override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
            onScrollStateChanged.invoke(newState)
        }
    })
}

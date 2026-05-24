package com.netratechnosys.eventhive

import android.graphics.Rect
import android.view.View
import androidx.recyclerview.widget.RecyclerView

class GridSpacingItemDecoration(
    private val spanCount: Int,
    private val spacing: Int
) : RecyclerView.ItemDecoration() {

    override fun getItemOffsets(
        outRect: Rect,
        view: View,
        parent: RecyclerView,
        state: RecyclerView.State
    ) {
        val position = parent.getChildAdapterPosition(view)
        if (position == RecyclerView.NO_POSITION) return

        val column = position % spanCount

        // horizontal spacing
        outRect.left = (spacing * column) / spanCount
        outRect.right = spacing - (spacing * (column + 1)) / spanCount

        // vertical spacing (gap between rows)
        if (position >= spanCount) {
            outRect.top = spacing
        }
    }
}


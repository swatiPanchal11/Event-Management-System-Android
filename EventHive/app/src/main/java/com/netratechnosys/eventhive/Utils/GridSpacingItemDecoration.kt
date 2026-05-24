package com.netratechnosys.eventhive.Utils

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
        val position = parent.getChildAdapterPosition(view) // item position
        val column = position % spanCount // item column

        // **Left spacing**
        outRect.left = if (column == 0) 0 else spacing / 2
        // **Right spacing**
        outRect.right = if (column == spanCount - 1) 0 else spacing / 2

        // **Top spacing** for all rows except first
        outRect.top = if (position >= spanCount) spacing else 0

        // **Bottom spacing** optional, can be zero
        outRect.bottom = 0
    }
}

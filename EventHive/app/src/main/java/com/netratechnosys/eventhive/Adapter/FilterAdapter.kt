package com.netratechnosys.eventhive.Adapter

import android.util.DisplayMetrics
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.LinearSmoothScroller
import androidx.recyclerview.widget.RecyclerView
import com.netratechnosys.eventhive.Model.ItemFilter
import com.netratechnosys.eventhive.R

class FilterAdapter(
    private val itemFilter: ArrayList<ItemFilter>,
    private val recyclerView: RecyclerView,
    private val onFilterSelected: (filterName: String) -> Unit
) : RecyclerView.Adapter<FilterAdapter.MyViewHolder>() {

    private var selectedPosition: Int = 0 // first item ("All") is selected by default

    inner class MyViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val itemName: TextView = itemView.findViewById(R.id.tvText)
        val itemImage: ImageView = itemView.findViewById(R.id.ivImage)
        val container: View = itemView.findViewById(R.id.rootContainer)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MyViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_categories, parent, false)
        return MyViewHolder(view)
    }

    override fun onBindViewHolder(holder: MyViewHolder, position: Int) {
        val filterItem = itemFilter[position]
        holder.itemName.text = filterItem.name

        // Show or hide image
        if (filterItem.image != null) {
            holder.itemImage.visibility = View.VISIBLE
            holder.itemImage.setImageResource(filterItem.image)
        } else {
            holder.itemImage.visibility = View.GONE
        }

        // Highlight logic
        holder.container.background =
            if (position == selectedPosition)
                ContextCompat.getDrawable(holder.itemView.context, R.drawable.filter_shape_highlight)
            else
                ContextCompat.getDrawable(holder.itemView.context, R.drawable.filter_shape)

        // Click listener
        holder.itemView.setOnClickListener {
            val clickedPos = holder.bindingAdapterPosition
            if (clickedPos == RecyclerView.NO_POSITION) return@setOnClickListener

            selectedPosition = clickedPos
            notifyDataSetChanged()

            // Trigger filter callback
            onFilterSelected(filterItem.name)

            // Center clicked item
            recyclerView.post {
                val layoutManager = recyclerView.layoutManager as LinearLayoutManager
                val recyclerCenter = recyclerView.width / 2

                val child = layoutManager.findViewByPosition(clickedPos)
                if (child != null) {
                    val offset = child.left - recyclerCenter + child.width / 2
                    recyclerView.smoothScrollBy(offset, 0)
                } else {
                    val smoothScroller = object : LinearSmoothScroller(recyclerView.context) {
                        override fun getHorizontalSnapPreference(): Int = SNAP_TO_START
                        override fun calculateSpeedPerPixel(displayMetrics: DisplayMetrics): Float {
                            return 250f / displayMetrics.densityDpi
                        }
                    }
                    smoothScroller.targetPosition = clickedPos
                    layoutManager.startSmoothScroll(smoothScroller)
                }
            }
        }
    }

    override fun getItemCount(): Int = itemFilter.size
}

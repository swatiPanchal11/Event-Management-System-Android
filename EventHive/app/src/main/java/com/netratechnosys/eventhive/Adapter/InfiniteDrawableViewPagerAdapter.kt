package com.netratechnosys.eventhive.Adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.netratechnosys.eventhive.Model.PageItemDrawable
import com.netratechnosys.eventhive.R

class InfiniteDrawableViewPagerAdapter(private val pageItems: List<PageItemDrawable>) :
    RecyclerView.Adapter<InfiniteDrawableViewPagerAdapter.ViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_page, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val actualPosition = if (pageItems.size > 1) position % pageItems.size else position
        holder.imageView.setImageDrawable(pageItems[actualPosition].drawable)
    }

    override fun getItemCount(): Int = if (pageItems.size > 1) Int.MAX_VALUE else pageItems.size

    class ViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imageView: ImageView = itemView.findViewById(R.id.imageView)
    }
}

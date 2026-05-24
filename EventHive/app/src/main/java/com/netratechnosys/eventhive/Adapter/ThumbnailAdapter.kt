package com.netratechnosys.eventhive.Adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.android.material.card.MaterialCardView
import com.netratechnosys.eventhive.R

class ThumbnailAdapter(
    private val images: List<String>,        // <-- String URLs now
    private var selectedPosition: Int = 0,
    private val onItemClick: (position: Int) -> Unit
) : RecyclerView.Adapter<ThumbnailAdapter.ThumbViewHolder>() {

    inner class ThumbViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val thumbImage: ImageView = itemView.findViewById(R.id.thumbImage)
        val cardView: MaterialCardView = itemView as MaterialCardView
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ThumbViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_thumbnail, parent, false)
        return ThumbViewHolder(view)
    }

    override fun onBindViewHolder(holder: ThumbViewHolder, position: Int) {
        val imageUrl = images[position]

        // Load image from URL
        Glide.with(holder.thumbImage.context)
            .load(imageUrl)
            .placeholder(R.drawable.art) // optional placeholder
            .into(holder.thumbImage)

        // Highlight selected thumbnail
        if (position == selectedPosition) {
            holder.cardView.strokeColor = holder.itemView.context.getColor(R.color.border_active_color)
            holder.cardView.strokeWidth = 4
        } else {
            holder.cardView.strokeColor = holder.itemView.context.getColor(android.R.color.transparent)
            holder.cardView.strokeWidth = 2
        }

        // Click listener
        holder.thumbImage.setOnClickListener {
            val previousPosition = selectedPosition
            selectedPosition = position
            notifyItemChanged(previousPosition)
            notifyItemChanged(selectedPosition)
            onItemClick(position)
        }
    }

    override fun getItemCount(): Int = images.size

    fun setSelected(position: Int) {
        val previous = selectedPosition
        selectedPosition = position
        notifyItemChanged(previous)
        notifyItemChanged(selectedPosition)
    }
}

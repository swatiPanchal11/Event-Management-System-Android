package com.netratechnosys.eventhive.Adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.netratechnosys.eventhive.R

class EventPhotoAdapter(
    private val images: List<String>,
    private val onItemClick: ((String) -> Unit)? = null
) : RecyclerView.Adapter<EventPhotoAdapter.MyViewHolder>() {

    inner class MyViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val image: ImageView = itemView.findViewById(R.id.ivImage)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MyViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_event_photos, parent, false)
        return MyViewHolder(view)
    }

    override fun onBindViewHolder(holder: MyViewHolder, position: Int) {
        val imageUrl = images[position]

        Glide.with(holder.image.context)
            .load(imageUrl)
            .placeholder(R.drawable.art)
            .into(holder.image)

        holder.itemView.setOnClickListener {
            onItemClick?.invoke(imageUrl)
        }
    }

    override fun getItemCount(): Int = images.size
}


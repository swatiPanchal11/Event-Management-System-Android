package com.netratechnosys.adminhive.Adapter

import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.netratechnosys.adminhive.R

class SelectedImagesAdapter(
    private val images: MutableList<Uri>,
    private val onRemove: (Uri) -> Unit
) : RecyclerView.Adapter<SelectedImagesAdapter.ImageViewHolder>() {

    inner class ImageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val ivImage: ImageView = itemView.findViewById(R.id.ivSelected)
        val ivRemove: ImageView = itemView.findViewById(R.id.ivRemove)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ImageViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_selected_image, parent, false)
        return ImageViewHolder(view)
    }

    override fun getItemCount(): Int = images.size

    override fun onBindViewHolder(holder: ImageViewHolder, position: Int) {
        val uri = images[position]

        // Check if it's a remote URL or local URI
        val urlString = uri.toString()
        if (urlString.startsWith("http") || urlString.startsWith("https")) {
            Glide.with(holder.ivImage.context)
                .load(urlString)
                .placeholder(R.drawable.art1) // optional
                .into(holder.ivImage)
        } else {
            holder.ivImage.setImageURI(uri)
        }

        holder.ivRemove.setOnClickListener {
            val pos = holder.adapterPosition
            if (pos != RecyclerView.NO_POSITION) {
                val uriToRemove = images[pos]
                images.removeAt(pos)
                notifyItemRemoved(pos)
                onRemove(uriToRemove)
            }
        }
    }

}

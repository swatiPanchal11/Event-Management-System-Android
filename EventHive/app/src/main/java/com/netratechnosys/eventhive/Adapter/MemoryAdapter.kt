package com.netratechnosys.eventhive.Adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.netratechnosys.eventhive.Model.MemoryModel
import com.netratechnosys.eventhive.R

class MemoryAdapter(
    private val context: Context,
    private val memories: List<MemoryModel>, // Your model class
    private val onItemClick: (MemoryModel) -> Unit
) : RecyclerView.Adapter<MemoryAdapter.MemoryViewHolder>() {

    inner class MemoryViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val imgMemory: ImageView = view.findViewById(R.id.imgMemory)
        val txtMemoryTitle: TextView = view.findViewById(R.id.txtMemoryTitle)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MemoryViewHolder {
        val view = LayoutInflater.from(context).inflate(R.layout.item_memory, parent, false)
        return MemoryViewHolder(view)
    }

    override fun getItemCount(): Int = memories.size

    override fun onBindViewHolder(holder: MemoryViewHolder, position: Int) {
        val memory = memories[position]

        // Load image (use Glide or Picasso)
        Glide.with(context)
            .load(memory.imageUrl)
            .placeholder(R.drawable.art1) // optional placeholder
            .into(holder.imgMemory)

        // Optional title
        if (memory.title.isNotEmpty()) {
            holder.txtMemoryTitle.text = memory.title
            holder.txtMemoryTitle.visibility = View.VISIBLE
        } else {
            holder.txtMemoryTitle.visibility = View.GONE
        }

        holder.itemView.setOnClickListener {
            onItemClick(memory)
        }
    }
}

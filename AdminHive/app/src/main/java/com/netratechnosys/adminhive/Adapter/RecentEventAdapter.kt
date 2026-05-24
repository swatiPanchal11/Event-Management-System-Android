package com.netratechnosys.adminhive.Adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.netratechnosys.adminhive.Model.Event
import com.netratechnosys.adminhive.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class RecentEventAdapter(
    private var eventList: List<Event>,
    private val onEditClick: (Event) -> Unit,
    private val onDeleteClick: (Event) -> Unit
) : RecyclerView.Adapter<RecentEventAdapter.EventViewHolder>() {

    inner class EventViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val imgEvent: ImageView = itemView.findViewById(R.id.imgEvent)
        val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        val tvDateTime: TextView = itemView.findViewById(R.id.tvDateTime)
        val tvLocation:TextView=itemView.findViewById(R.id.tvLocation)
//        val edit: ImageView = itemView.findViewById(R.id.edit)
//        val delete: ImageView = itemView.findViewById(R.id.delete)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EventViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_events, parent, false)
        return EventViewHolder(view)
    }

    override fun onBindViewHolder(holder: EventViewHolder, position: Int) {
        val event = eventList[position]

        holder.tvTitle.text = event.name
        val isoDate = event.start_date_time // "2026-02-08T07:00:00+05:30"

        // Parse the ISO date
        val inputFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.getDefault())
        val date: Date? = try {
            inputFormat.parse(isoDate)
        } catch (e: Exception) {
            null
        }

        // Format to desired output
        val outputFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
        val formattedDate = date?.let { outputFormat.format(it) } ?: "N/A"

        holder.tvDateTime.text = formattedDate

        holder.tvLocation.text=event.location

        // Load first image safely
        if (!event.images.isNullOrEmpty()) {
            Glide.with(holder.itemView.context)
                .load(event.images[0])
                .placeholder(R.drawable.art1)
                .error(R.drawable.art1)
                .into(holder.imgEvent)
        } else {
            holder.imgEvent.setImageResource(R.drawable.art1)
        }

//        holder.edit.setOnClickListener {
//            onEditClick(event)
//        }
//
//        holder.delete.setOnClickListener {
//            onDeleteClick(event)
//        }
    }

    override fun getItemCount(): Int = eventList.size

    fun updateList(newList: List<Event>) {
        eventList = newList
        notifyDataSetChanged()
    }
}

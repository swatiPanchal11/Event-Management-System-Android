package com.netratechnosys.eventhive.Adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.netratechnosys.eventhive.Model.Notification
import com.netratechnosys.eventhive.R

class NotificationAdapter(
    private val notifications: MutableList<Notification>
) : RecyclerView.Adapter<NotificationAdapter.NotificationViewHolder>() {

    inner class NotificationViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        val tvMessage: TextView = itemView.findViewById(R.id.tvMessage)
        val ivNotificationImage: ImageView = itemView.findViewById(R.id.ivNotificationImage)
        val card: CardView = itemView.findViewById(R.id.card)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): NotificationViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_notifications, parent, false)
        return NotificationViewHolder(view)
    }

    override fun onBindViewHolder(holder: NotificationViewHolder, position: Int) {
        val notification = notifications[position]
        holder.tvTitle.text = notification.title
        holder.tvMessage.text = notification.message

        val imageUrl = notification.imageUrl?.takeIf { it.isNotBlank() && it != "null" }

        if (imageUrl != null) {
            holder.card.visibility = View.VISIBLE
            holder.ivNotificationImage.visibility = View.VISIBLE

            Glide.with(holder.itemView.context)
                .load(imageUrl)
                .placeholder(R.drawable.art1)
                .into(holder.ivNotificationImage)
        } else {
            holder.ivNotificationImage.visibility = View.GONE
            holder.card.visibility = View.GONE
        }
    }

    override fun getItemCount(): Int = notifications.size
}

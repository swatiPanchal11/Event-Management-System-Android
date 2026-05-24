package com.netratechnosys.eventhive.Adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.netratechnosys.eventhive.Model.ChatMessage
import com.netratechnosys.eventhive.Model.MessageType
import com.netratechnosys.eventhive.R
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.*

class ChatAdapter(
    private val currentUserId: UUID,
    private val messages: MutableList<ChatMessage> // make mutable for realtime updates
) : RecyclerView.Adapter<ChatAdapter.ChatViewHolder>() {

    inner class ChatViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val leftContainer: View = view.findViewById(R.id.leftMessageContainer)
        val rightContainer: View = view.findViewById(R.id.rightMessageContainer)

        val messageTextLeft: TextView = view.findViewById(R.id.messageTextLeft)
        val messageTextRight: TextView = view.findViewById(R.id.messageTextRight)

        val imgLeft: ImageView = view.findViewById(R.id.imgMessageLeft)
        val imgRight: ImageView = view.findViewById(R.id.imgMessageRight)

        val timestampLeft: TextView = view.findViewById(R.id.timestampLeft)
        val timestampRight: TextView = view.findViewById(R.id.timestampRight)

        val readStatus: ImageView = view.findViewById(R.id.readStatusRight)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChatViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_chat_message, parent, false)
        return ChatViewHolder(view)
    }

    override fun onBindViewHolder(holder: ChatViewHolder, position: Int) {
        val message = messages[position]

        // Format timestamp to hh:mm a (local time)
        val formattedTime = try {
            val instant = Instant.parse(message.createdAt) // parse ISO-8601
            val formatter = DateTimeFormatter.ofPattern("hh:mm a")
                .withLocale(Locale.getDefault())
                .withZone(ZoneId.systemDefault())
            formatter.format(instant)
        } catch (e: Exception) {
            message.createdAt // fallback to raw string
        }

        if (message.senderId == currentUserId) {
            // Right (current user)
            holder.rightContainer.visibility = View.VISIBLE
            holder.leftContainer.visibility = View.GONE

            // Text
            if (message.messageType == MessageType.TEXT && !message.messageText.isNullOrEmpty()) {
                holder.messageTextRight.visibility = View.VISIBLE
                holder.messageTextRight.text = message.messageText
            } else holder.messageTextRight.visibility = View.GONE

            // Image
            if (message.messageType == MessageType.IMAGE && !message.messageImage.isNullOrEmpty()) {
                holder.imgRight.visibility = View.VISIBLE
                Glide.with(holder.itemView.context)
                    .load(message.messageImage)
                    .into(holder.imgRight)
            } else holder.imgRight.visibility = View.GONE

            holder.timestampRight.text = formattedTime

            // Read/unread status (like WhatsApp)
            holder.readStatus.visibility = View.VISIBLE
            if (message.isRead) {
                holder.readStatus.setImageResource(R.drawable.ic_read) // read
            } else {
                holder.readStatus.setImageResource(R.drawable.ic_unread) // delivered/unread
            }

        } else {
            // Left (admin)
            holder.leftContainer.visibility = View.VISIBLE
            holder.rightContainer.visibility = View.GONE

            // Text
            if (message.messageType == MessageType.TEXT && !message.messageText.isNullOrEmpty()) {
                holder.messageTextLeft.visibility = View.VISIBLE
                holder.messageTextLeft.text = message.messageText
            } else holder.messageTextLeft.visibility = View.GONE

            // Image
            if (message.messageType == MessageType.IMAGE && !message.messageImage.isNullOrEmpty()) {
                holder.imgLeft.visibility = View.VISIBLE
                Glide.with(holder.itemView.context)
                    .load(message.messageImage)
                    .into(holder.imgLeft)
            } else holder.imgLeft.visibility = View.GONE

            holder.timestampLeft.text = formattedTime
            holder.readStatus.visibility = View.GONE // no read indicator for messages from admin
        }

    }

    override fun getItemCount(): Int = messages.size
}

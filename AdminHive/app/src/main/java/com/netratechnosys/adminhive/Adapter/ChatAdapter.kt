package com.netratechnosys.adminhive.Adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.netratechnosys.adminhive.Model.ChatMessage
import com.netratechnosys.adminhive.Model.MessageType
import com.netratechnosys.adminhive.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.*

class ChatAdapter(
    private val currentUserId: UUID,
    private val messages: MutableList<ChatMessage>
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
        if (position >= messages.size) return
        val message = messages[position]

        val formattedTime = formatTimestamp(message.createdAt)

        if (message.senderId == currentUserId) {
            // Right (current user / admin)
            holder.rightContainer.visibility = View.VISIBLE
            holder.leftContainer.visibility = View.GONE

            holder.messageTextRight.visibility =
                if (message.messageType == MessageType.TEXT && !message.messageText.isNullOrEmpty()) View.VISIBLE else View.GONE
            holder.messageTextRight.text = message.messageText

            if (message.messageType == MessageType.IMAGE && !message.messageImage.isNullOrEmpty()) {
                holder.imgRight.visibility = View.VISIBLE
                Glide.with(holder.itemView.context)
                    .load(message.messageImage)
                    .into(holder.imgRight)
            } else holder.imgRight.visibility = View.GONE

            holder.timestampRight.text = formattedTime

            // ✅ Read/unread icon like EventHive
            holder.readStatus.visibility = View.VISIBLE
            holder.readStatus.setImageResource(
                if (message.isRead) R.drawable.ic_read else R.drawable.ic_unread
            )

        } else {
            // Left (other user)
            holder.leftContainer.visibility = View.VISIBLE
            holder.rightContainer.visibility = View.GONE

            holder.messageTextLeft.visibility =
                if (message.messageType == MessageType.TEXT && !message.messageText.isNullOrEmpty()) View.VISIBLE else View.GONE
            holder.messageTextLeft.text = message.messageText

            if (message.messageType == MessageType.IMAGE && !message.messageImage.isNullOrEmpty()) {
                holder.imgLeft.visibility = View.VISIBLE
                Glide.with(holder.itemView.context)
                    .load(message.messageImage)
                    .into(holder.imgLeft)
            } else holder.imgLeft.visibility = View.GONE

            holder.timestampLeft.text = formattedTime

            // ✅ Hide read/unread for left-side messages (other user)
            holder.readStatus.visibility = View.GONE
        }
    }

    override fun getItemCount(): Int = messages.size

    // --- Helper function to format timestamp ---
    private fun formatTimestamp(timestamp: String): String {
        return try {
            val instant = Instant.parse(timestamp)
            val zone = ZoneId.systemDefault()
            val localDateTime = instant.atZone(zone)
            // Always show time
            localDateTime.format(DateTimeFormatter.ofPattern("hh:mm a"))
        } catch (e: Exception) {
            timestamp // fallback
        }
    }


}

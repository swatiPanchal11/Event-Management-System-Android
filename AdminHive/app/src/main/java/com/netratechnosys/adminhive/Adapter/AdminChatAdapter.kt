package com.netratechnosys.adminhive.Adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.netratechnosys.adminhive.Model.AdminChatUser
import com.netratechnosys.adminhive.R
import de.hdodenhof.circleimageview.CircleImageView
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class AdminChatListAdapter(
    private val users: MutableList<AdminChatUser>,
    private val onClick: (AdminChatUser) -> Unit
) : RecyclerView.Adapter<AdminChatListAdapter.ViewHolder>() {

    inner class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val imgAvatar: CircleImageView = view.findViewById(R.id.imgUserAvatar)
        val tvName: TextView = view.findViewById(R.id.tvUserName)
        val tvLastMessage: TextView = view.findViewById(R.id.tvLastMessage)
        val tvTime: TextView = view.findViewById(R.id.tvTime)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_admin_chat_user, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val user = users[position]

        holder.tvName.text = user.name
        holder.tvLastMessage.text = user.lastMessage ?: "Photo"
        holder.tvTime.text = formatTimestamp(user.lastMessageTime)

        Glide.with(holder.itemView.context)
            .load(user.profileUrl)
            .placeholder(R.drawable.ic_user)
            .into(holder.imgAvatar)

        holder.itemView.setOnClickListener { onClick(user) }
    }

    override fun getItemCount() = users.size

    // --- Helper function to format timestamp ---
    private fun formatTimestamp(timestamp: String): String {
        return try {
            val instant = Instant.parse(timestamp)
            val zone = ZoneId.systemDefault()
            val localDateTime = instant.atZone(zone)
            val messageDate = localDateTime.toLocalDate()
            val today = LocalDate.now()
            val yesterday = today.minusDays(1)

            when (messageDate) {
                today -> localDateTime.format(DateTimeFormatter.ofPattern("hh:mm a"))
                yesterday -> "Yesterday"
                else -> localDateTime.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
            }
        } catch (e: Exception) {
            timestamp // fallback in case parsing fails
        }
    }
}

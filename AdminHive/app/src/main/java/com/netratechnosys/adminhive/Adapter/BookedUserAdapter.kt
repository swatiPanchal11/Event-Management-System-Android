package com.netratechnosys.adminhive.Adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.netratechnosys.adminhive.Model.BookedUser
import com.netratechnosys.adminhive.R

class BookedUsersAdapter(
    private val users: List<BookedUser>
) : RecyclerView.Adapter<BookedUsersAdapter.UserViewHolder>() {

    inner class UserViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val profileImage: ImageView = itemView.findViewById(R.id.profile_image)
        val userName: TextView = itemView.findViewById(R.id.user_name)
        val userEmail: TextView = itemView.findViewById(R.id.user_email)
        val ticketsRecycler: RecyclerView = itemView.findViewById(R.id.recycleTickets)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_booked_participants, parent, false)
        return UserViewHolder(view)
    }

    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        val user = users[position]

        // Bind user info
        holder.userName.text = user.name
        holder.userEmail.text = user.email

        // Load profile image using Glide (you can use Picasso if you prefer)
        Glide.with(holder.itemView.context)
            .load(user.profileImageUrl) // Make sure BookedUser has profileImageUrl: String?
            .placeholder(R.drawable.ic_user) // fallback placeholder
            .into(holder.profileImage)

        // Bind nested tickets RecyclerView
        holder.ticketsRecycler.apply {
            layoutManager = LinearLayoutManager(holder.itemView.context)
            adapter = TicketDetailsAdapter(user.tickets)
            isNestedScrollingEnabled = false
        }
    }

    override fun getItemCount(): Int = users.size
}

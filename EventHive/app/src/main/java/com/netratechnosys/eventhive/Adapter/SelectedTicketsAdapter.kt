package com.netratechnosys.eventhive.Adapter

import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.netratechnosys.eventhive.Model.SelectedTicket
import com.netratechnosys.eventhive.R

class SelectedTicketsAdapter(
    private val tickets: List<SelectedTicket>
) : RecyclerView.Adapter<SelectedTicketsAdapter.ViewHolder>() {

    inner class ViewHolder(itemView: android.view.View) : RecyclerView.ViewHolder(itemView) {
        val imgTicket: ImageView = itemView.findViewById(R.id.imgTicket)
        val txtTitle: TextView = itemView.findViewById(R.id.txtTitle)
        val selectedTicketsCount: TextView = itemView.findViewById(R.id.selectedTicketsCount)
        val ticketPrice: TextView = itemView.findViewById(R.id.finalPrice)
    }

    override fun onCreateViewHolder(parent: android.view.ViewGroup, viewType: Int): ViewHolder {
        val view = android.view.LayoutInflater.from(parent.context)
            .inflate(R.layout.item_selected_tickets, parent, false)
        return ViewHolder(view)
    }

    override fun getItemCount(): Int = tickets.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val ticket = tickets[position]

        // Set event title
        holder.txtTitle.text = ticket.title

        // Set ticket count and type
        holder.selectedTicketsCount.text = "${ticket.count} x ${ticket.ticketType}"

        // Set total price
        holder.ticketPrice.text = "₹%.2f".format(ticket.totalPrice)

        // Set image based on ticket type
        val imageRes = when (ticket.ticketType) {
            "Early Bird" -> R.drawable.ic_ticket
            "General Admission" -> R.drawable.ic_stadium
            "VIP PASS" -> R.drawable.ic_diamond
            else -> R.drawable.ic_diamond
        }
        holder.imgTicket.setImageResource(imageRes)
    }
}

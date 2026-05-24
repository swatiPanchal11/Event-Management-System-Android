package com.netratechnosys.adminhive.Adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.netratechnosys.adminhive.Model.SelectedTicket
import com.netratechnosys.adminhive.R

class TicketDetailsAdapter(private val tickets: List<SelectedTicket>) :
    RecyclerView.Adapter<TicketDetailsAdapter.TicketViewHolder>() {

    class TicketViewHolder(view: View) : RecyclerView.ViewHolder(view) {
//        val txtTicketTitle: TextView = view.findViewById(R.id.txtTicketTitle)
        val txtTicketType: TextView = view.findViewById(R.id.txtTicketType)
        val txtQuantity: TextView = view.findViewById(R.id.txtQuantity)
        val txtPrice: TextView = view.findViewById(R.id.txtPrice)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TicketViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_ticket_detail, parent, false)
        return TicketViewHolder(view)
    }

    override fun onBindViewHolder(holder: TicketViewHolder, position: Int) {
        val ticket = tickets[position]
//        holder.txtTicketTitle.text = ticket.title
        holder.txtTicketType.text = ticket.ticketType
        holder.txtQuantity.text = "x${ticket.count}"
        holder.txtPrice.text = "₹%.2f".format(ticket.totalPrice)
    }

    override fun getItemCount(): Int = tickets.size
}

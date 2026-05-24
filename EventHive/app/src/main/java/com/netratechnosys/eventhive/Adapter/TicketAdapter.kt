package com.netratechnosys.eventhive.Adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.netratechnosys.eventhive.Model.Tickets
import com.netratechnosys.eventhive.R

class TicketAdapter(
    private var tickets: List<Tickets>,
    private val onItemClick: (Tickets) -> Unit
) : RecyclerView.Adapter<TicketAdapter.TicketViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TicketViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_tickets_pageview, parent, false)
        return TicketViewHolder(view)
    }

    override fun getItemCount(): Int = tickets.size

    override fun onBindViewHolder(holder: TicketViewHolder, position: Int) {
        holder.bind(tickets[position])
    }

    fun updateData(newList: List<Tickets>) {
        tickets = newList
        notifyDataSetChanged()
    }

    inner class TicketViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val title: TextView = itemView.findViewById(R.id.txtTitle)
        private val date: TextView = itemView.findViewById(R.id.date)
        private val time: TextView = itemView.findViewById(R.id.time)
        private val image: ImageView = itemView.findViewById(R.id.imageView)
        private val btnViewTicket: TextView = itemView.findViewById(R.id.btnViewTicket)

        fun bind(ticket: Tickets) {
            title.text = ticket.title
            date.text = ticket.date
            time.text = ticket.time

            Glide.with(itemView.context)
                .load(ticket.imageUrl)
                .placeholder(R.drawable.art)
                .error(R.drawable.art)
                .into(image)

            itemView.setOnClickListener { onItemClick(ticket) }

            // ✅ wallet button click
            btnViewTicket.setOnClickListener { onItemClick(ticket) }
        }

    }
}


package com.netratechnosys.eventhive.Fragment

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.netratechnosys.eventhive.Activity.TicketActivity
import com.netratechnosys.eventhive.Adapter.TicketAdapter
import com.netratechnosys.eventhive.Database.SupabaseHolder
import com.netratechnosys.eventhive.Model.GetEvent
import com.netratechnosys.eventhive.Model.Tickets
import com.netratechnosys.eventhive.R
import com.netratechnosys.eventhive.Const
import com.netratechnosys.eventhive.Model.BookingWithEvent
import com.netratechnosys.eventhive.Model.SelectedTicket
import com.netratechnosys.eventhive.Model.TicketEvent
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

class TicketsFragment : Fragment() {

    private val TAG = "TicketF"

    private lateinit var tabUpcoming: View
    private lateinit var tabPast: View
    private lateinit var recycleUpcoming: RecyclerView
    private lateinit var recyclePast: RecyclerView
    private lateinit var upcomingAdapter: TicketAdapter
    private lateinit var pastAdapter: TicketAdapter
    private lateinit var currentUserId: String

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        Log.d(TAG, "onCreateView called")

        val view = inflater.inflate(R.layout.fragment_tickets, container, false)

        tabUpcoming = view.findViewById(R.id.tabUpcoming)
        tabPast = view.findViewById(R.id.tabPast)
        recycleUpcoming = view.findViewById(R.id.recycleUpcoming)
        recyclePast = view.findViewById(R.id.recyclePast)

        val currentUser = Const(requireContext()).requireCurrentUser()
        currentUserId = currentUser.id.toString()
        Log.d(TAG, "Current user ID: $currentUserId")

        setupTabs()
        setupRecyclerViews()
        fetchAndDisplayUpcomingEvents()
        fetchAndDisplayPastEvents()

        return view
    }

    private fun setupRecyclerViews() {

        upcomingAdapter = TicketAdapter(emptyList()) { ticket ->
            openTicketFromFragment(ticket)
        }

        pastAdapter = TicketAdapter(emptyList()) { ticket ->
            openTicketFromFragment(ticket)
        }

        recycleUpcoming.layoutManager = LinearLayoutManager(context)
        recycleUpcoming.adapter = upcomingAdapter

        recyclePast.layoutManager = LinearLayoutManager(context)
        recyclePast.adapter = pastAdapter
    }

    private fun openTicketFromFragment(ticket: Tickets) {
        lifecycleScope.launch {

            // 1) fetch full event object by event_id
            val event: GetEvent = fetchEventById(ticket.eventId) ?: run {
                Toast.makeText(requireContext(), "Event not found!", Toast.LENGTH_SHORT).show()
                return@launch
            }

            // 2) fetch bookings of this event for this user -> create selectedTickets
            val selectedTickets = fetchSelectedTickets(ticket.eventId)

            if (selectedTickets.isEmpty()) {
                Toast.makeText(requireContext(), "No ticket details found!", Toast.LENGTH_SHORT).show()
                return@launch
            }

            // 3) open TicketActivity
            val intent = Intent(requireContext(), TicketActivity::class.java)
            intent.putExtra("event", event)
            intent.putParcelableArrayListExtra("selectedTickets", ArrayList(selectedTickets))
            startActivity(intent)
        }
    }

    private suspend fun fetchEventById(eventId: Int): GetEvent? {
        return withContext(Dispatchers.IO) {
            try {
                SupabaseHolder.client
                    .from("add_event")
                    .select() {
                        filter { eq("id", eventId) }
                    }
                    .decodeSingle<GetEvent>()
            } catch (e: Exception) {
                Log.e(TAG, "fetchEventById error", e)
                null
            }
        }
    }

    private suspend fun fetchSelectedTickets(eventId: Int): List<SelectedTicket> {
        return withContext(Dispatchers.IO) {
            try {
                val response = SupabaseHolder.client
                    .from("bookings")
                    .select(
                        Columns.raw(
                            """
                        booking_type,
                        booking_details
                        """.trimIndent()
                        )
                    ) {
                        filter {
                            eq("user_id", currentUserId)
                            eq("event_id", eventId)
                        }
                    }

                val bookingRows = response.decodeList<BookingRow>()

                // ✅ merge same ticket types
                bookingRows
                    .groupBy { it.booking_type }
                    .map { (type, rows) ->
                        val totalCount = rows.sumOf { it.booking_details.ticket_count }

                        // take first non-zero price (or 0)
                        val price = rows.firstNotNullOfOrNull {
                            it.booking_details.discount?.price_per_ticket
                        } ?: 0.0

                        SelectedTicket(
                            title = "",
                            ticketType = type,
                            count = totalCount,
                            pricePerTicket = price
                        )
                    }

            } catch (e: Exception) {
                Log.e(TAG, "fetchSelectedTickets error", e)
                emptyList()
            }
        }
    }

    private fun fetchAndDisplayUpcomingEvents() {
        Log.d(TAG, "Fetching upcoming events for user: $currentUserId")
        lifecycleScope.launch {
            val events = fetchUpcomingEventsForUser(currentUserId)
            Log.d(TAG, "Upcoming events fetched: ${events.size}")
            if (events.isNotEmpty()) {
                val tickets = events.map {
                    Tickets(
                        eventId = it.id!!,  // ✅ ADD THIS
                        title = it.name,
                        date = it.start_date_time.substring(0, 10),
                        time = formatEventTime(it.start_date_time, it.end_date_time),
                        imageUrl = it.images.firstOrNull()
                    )
                }
                upcomingAdapter.updateData(tickets)
            } else {
                Log.d(TAG, "No upcoming tickets found")
            }
        }
    }

    private fun fetchAndDisplayPastEvents() {
        Log.d(TAG, "Fetching past events for user: $currentUserId")
        lifecycleScope.launch {
            val events = fetchPastEventsForUser(currentUserId)
            Log.d(TAG, "Past events fetched: ${events.size}")
            if (events.isNotEmpty()) {
                val tickets = events.map {
                    Tickets(
                        eventId = it.id!!,  // ✅ ADD THIS
                        title = it.name,
                        date = it.start_date_time.substring(0, 10),
                        time = formatEventTime(it.start_date_time, it.end_date_time),
                        imageUrl = it.images.firstOrNull()
                    )
                }
                pastAdapter.updateData(tickets)
            } else {
                Log.d(TAG, "No past tickets found")
            }
        }
    }

    private suspend fun fetchUpcomingEventsForUser(currentUserId: String): List<TicketEvent> {
        return withContext(Dispatchers.IO) {
            try {
                val nowIso = OffsetDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)

                val response = SupabaseHolder.client
                    .from("bookings")
                    .select(
                        Columns.raw(
                            """
                        event_id,
                        add_event (
                            id, name, start_date_time, end_date_time, images
                        )
                        """.trimIndent()
                        )
                    ) {
                        filter { eq("user_id", currentUserId) }
                    }

                val bookings = response.decodeList<BookingWithEvent>()

                bookings.map { it.event }
                    .filter { it.start_date_time >= nowIso }
                    .distinctBy { it.id }   // ✅ IMPORTANT (remove duplicates)
                    .sortedBy { it.start_date_time }

            } catch (e: Exception) {
                Log.e(TAG, "Error fetching upcoming events", e)
                emptyList()
            }
        }
    }

    private suspend fun fetchPastEventsForUser(currentUserId: String): List<TicketEvent> {
        return withContext(Dispatchers.IO) {
            try {
                val nowIso = OffsetDateTime.now().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)

                val response = SupabaseHolder.client
                    .from("bookings")
                    .select(
                        Columns.raw(
                            """
                        event_id,
                        add_event (
                            id, name, start_date_time, end_date_time, images
                        )
                        """.trimIndent()
                        )
                    ) {
                        filter { eq("user_id", currentUserId) }
                    }

                val bookings = response.decodeList<BookingWithEvent>()

                bookings.map { it.event }
                    .filter { it.start_date_time < nowIso }
                    .distinctBy { it.id }   // ✅ IMPORTANT
                    .sortedByDescending { it.start_date_time }

            } catch (e: Exception) {
                Log.e(TAG, "Error fetching past events", e)
                emptyList()
            }
        }
    }

    private fun formatEventTime(start: String, end: String): String {
        return try {
            val displayFormatter = DateTimeFormatter.ofPattern("hh:mm a")
            val startTime = OffsetDateTime.parse(start.replace(" ", "T")).toLocalTime()
            val endTime = OffsetDateTime.parse(end.replace(" ", "T")).toLocalTime()
            "${startTime.format(displayFormatter)} - ${endTime.format(displayFormatter)}"
        } catch (e: Exception) {
            Log.e(TAG, "Error formatting time for $start - $end", e)
            ""
        }
    }

    private fun setupTabs() {
        tabUpcoming.setOnClickListener { selectTab(isUpcoming = true) }
        tabPast.setOnClickListener { selectTab(isUpcoming = false) }
    }

    private fun selectTab(isUpcoming: Boolean) {
        val selectedTab = if (isUpcoming) tabUpcoming else tabPast
        val unSelectedTab = if (isUpcoming) tabPast else tabUpcoming

        selectedTab.setBackgroundResource(R.drawable.bg_tab_selected)
        unSelectedTab.setBackgroundResource(0)

        (selectedTab as? android.widget.TextView)?.setTextColor(
            ContextCompat.getColor(requireContext(), R.color.white)
        )
        (unSelectedTab as? android.widget.TextView)?.setTextColor(
            ContextCompat.getColor(requireContext(), R.color.placeholder)
        )

        recycleUpcoming.visibility = if (isUpcoming) View.VISIBLE else View.GONE
        recyclePast.visibility = if (isUpcoming) View.GONE else View.VISIBLE

        Log.d(TAG, "Tab selected: ${if (isUpcoming) "Upcoming" else "Past"}")
    }
}

@kotlinx.serialization.Serializable
data class BookingRow(
    val booking_type: String,
    val booking_details: BookingDetailsRow
)

@kotlinx.serialization.Serializable
data class BookingDetailsRow(
    val ticket_count: Int,
    val discount: DiscountRow? = null   // ✅ make nullable
)

@kotlinx.serialization.Serializable
data class DiscountRow(
    val price_per_ticket: Double = 0.0,
    val total_amount: Double = 0.0
)


package com.netratechnosys.adminhive.Activity

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import android.util.Log
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContentProviderCompat.requireContext
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.netratechnosys.adminhive.Adapter.BookedUsersAdapter
import com.netratechnosys.adminhive.databinding.ActivityBookingAndParticipantsBinding
import com.netratechnosys.adminhive.Model.BookedUser
import com.netratechnosys.adminhive.Model.SelectedTicket
import com.netratechnosys.adminhive.R
import com.netratechnosys.eventhive.Database.SupabaseHolder
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray

class BookingAndParticipantsActivity : AppCompatActivity(),
    EventNameBottomsheetActivity.OnEventSelectedListener {

    private lateinit var binding: ActivityBookingAndParticipantsBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityBookingAndParticipantsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Edge-to-edge padding
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Open BottomSheet
        binding.selectEventName.setOnClickListener {
            val bottomSheet = EventNameBottomsheetActivity()
            bottomSheet.show(supportFragmentManager, "EventNameBottomsheetActivity")
        }

        binding.btnBack.setOnClickListener { finish() }

        // Initialize RecyclerView
        binding.bookedUsers.layoutManager = LinearLayoutManager(this)
    }

    // 🔹 Event clicked in BottomSheet
    override fun onEventSelected(eventName: String) {
        binding.txtEventName.text = eventName
        binding.txtEventName.setTextColor(ContextCompat.getColor(this, R.color.black))
        fetchBookedUsers(eventName)
    }

    private fun fetchBookedUsers(eventName: String) {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                // 1️⃣ Get event_id from add_event by name
                val eventResponse = SupabaseHolder.client.postgrest["add_event"]
                    .select {
                        filter { eq("name", eventName) }
                    }

                val eventArray = JSONArray(eventResponse.data.toString())

                if (eventArray.length() == 0) {
                    withContext(Dispatchers.Main) {
                        binding.booked.visibility = View.GONE
                        binding.noRecords.visibility = View.VISIBLE
                    }
                    return@launch
                }

                val eventId = eventArray.getJSONObject(0).getInt("id")

                // 2️⃣ Get all bookings for this event
                val bookingsResponse = SupabaseHolder.client.postgrest["bookings"]
                    .select {
                        filter { eq("event_id", eventId) }
                    }

                val bookingsArray = JSONArray(bookingsResponse.data.toString())
                if (bookingsArray.length() == 0) {
                    withContext(Dispatchers.Main) {
                        binding.booked.visibility = View.GONE
                        binding.noRecords.visibility = View.VISIBLE
                    }
                    return@launch
                }

                // 3️⃣ Map bookings to users (merge duplicates)
                val userMap = mutableMapOf<String, MutableMap<String, SelectedTicket>>()
                // userId -> (ticketType -> SelectedTicket)

                for (i in 0 until bookingsArray.length()) {
                    val booking = bookingsArray.getJSONObject(i)
                    val userId = booking.getString("user_id")
                    val bookingType = booking.optString("booking_type", "Unknown")

                    val bookingDetails = booking.optJSONObject("booking_details") ?: continue

                    val ticketCount = bookingDetails.optInt("ticket_count", 1)

                    // amount - handle both old + new structures
                    val amountFromNew = bookingDetails.optDouble("total_amount", 0.0)
                    val amountFromOld = bookingDetails
                        .optJSONObject("discount")
                        ?.optDouble("total_amount", 0.0) ?: 0.0

                    val totalPrice = when {
                        amountFromNew > 0 -> amountFromNew
                        amountFromOld > 0 -> amountFromOld
                        else -> 0.0
                    }

                    // ✅ Skip 0 amount rows
                    if (totalPrice <= 0.0) continue

                    val userTickets = userMap.getOrPut(userId) { mutableMapOf() }

                    // Merge duplicates
                    val existing = userTickets[bookingType]
                    if (existing == null) {
                        userTickets[bookingType] = SelectedTicket(
                            title = bookingType,
                            ticketType = bookingType,
                            count = ticketCount,
                            totalPrice = totalPrice
                        )
                    } else {
                        userTickets[bookingType] = existing.copy(
                            count = existing.count + ticketCount,
                            totalPrice = existing.totalPrice + totalPrice
                        )
                    }
                }

                // 4️⃣ Fetch user details for each unique userId
                val bookedUsers = mutableListOf<BookedUser>()
                for ((userId, ticketMap) in userMap) {
                    val tickets = ticketMap.values.toMutableList()

                    val userResponse = SupabaseHolder.client.postgrest["users"]
                        .select { filter { eq("id", userId) } }

                    val usersArray = JSONArray(userResponse.data.toString())
                    if (usersArray.length() > 0) {
                        val userObj = usersArray.getJSONObject(0)
                        val name = "${userObj.getString("fname")} ${userObj.getString("lname")}"
                        val email = userObj.getString("email")
                        val profileUrl = userObj.optString("profile_url", "")

                        bookedUsers.add(
                            BookedUser(
                                userId = userId,
                                name = name,
                                email = email,
                                profileImageUrl = profileUrl,
                                tickets = tickets
                            )
                        )
                    }
                }

                // 5️⃣ Update UI on main thread
                withContext(Dispatchers.Main) {
                    if (bookedUsers.isEmpty()) {
                        binding.booked.visibility = View.GONE
                        binding.noRecords.visibility = View.VISIBLE
                    } else {
                        binding.booked.visibility = View.VISIBLE
                        binding.noRecords.visibility = View.GONE
                        binding.bookedUsers.adapter = BookedUsersAdapter(bookedUsers)
                    }
                }

            } catch (e: Exception) {
                Log.e("BookingFetch", "Error fetching booked users", e)
                withContext(Dispatchers.Main) {
                    binding.booked.visibility = View.GONE
                    binding.noRecords.visibility = View.VISIBLE
                }
            }
        }
    }
}

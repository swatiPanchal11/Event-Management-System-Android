package com.netratechnosys.eventhive.Activity

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.netratechnosys.eventhive.Const
import com.netratechnosys.eventhive.Model.GetEvent
import com.netratechnosys.eventhive.Model.SelectedTicket
import com.netratechnosys.eventhive.Model.User
import com.netratechnosys.eventhive.R
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

class TicketBookActivity : AppCompatActivity() {

    private lateinit var btnProceed: TextView
    private lateinit var btnBack: ImageView
    private lateinit var txtTitle: TextView
    private lateinit var event: GetEvent

    private lateinit var ticketPrice1: TextView
    private lateinit var minusFirst: ImageView
    private lateinit var ticketsNumber: TextView
    private lateinit var plusFirst: ImageView

    private lateinit var ticketPrice2: TextView
    private lateinit var minusGeneral: ImageView
    private lateinit var generalTicketsNumber: TextView
    private lateinit var plusGeneral: ImageView

    private lateinit var ticketPrice3: TextView
    private lateinit var minusVip: ImageView
    private lateinit var vipTicketsNumber: TextView
    private lateinit var plusVip: ImageView

    private lateinit var Xtickets: TextView
    private lateinit var finalPrice: TextView
    private lateinit var tvDate: TextView
    private lateinit var tvMainLocation: TextView

    private lateinit var rvBottom: RelativeLayout

    private lateinit var const: Const
    private lateinit var currentUser: User


    // Ticket counts
    private var countFirst = 0
    private var countGeneral = 0
    private var countVip = 0

    // Ticket prices
    private var price1 = 0.0
    private var price2 = 0.0
    private var price3 = 0.0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_ticket_book)

        // Handle system bars padding
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Initialize views
        btnProceed = findViewById(R.id.btnProceed)
        btnBack = findViewById(R.id.btnBack)
        txtTitle = findViewById(R.id.txtTitle)
        tvDate = findViewById(R.id.tvDate)
        tvMainLocation = findViewById(R.id.tvMainLocation)

        ticketPrice1 = findViewById(R.id.ticketPrice1)
        minusFirst = findViewById(R.id.minusFirst)
        ticketsNumber = findViewById(R.id.ticketsNumber)
        plusFirst = findViewById(R.id.plusFirst)

        ticketPrice2 = findViewById(R.id.ticketPrice2)
        minusGeneral = findViewById(R.id.minusGeneral)
        generalTicketsNumber = findViewById(R.id.generalTicketsNumber)
        plusGeneral = findViewById(R.id.plusGeneral)

        ticketPrice3 = findViewById(R.id.ticketPrice3)
        minusVip = findViewById(R.id.minusVip)
        vipTicketsNumber = findViewById(R.id.vipTicketsNumber)
        plusVip = findViewById(R.id.plusVip)

        Xtickets = findViewById(R.id.Xtickets)
        finalPrice = findViewById(R.id.finalPrice)
        rvBottom = findViewById(R.id.rvBottom)

        rvBottom.visibility = View.GONE

        // Back button
        btnBack.setOnClickListener { finish() }

        const = Const(this)

        // Check user session
        if (!const.isLoggedIn()) {
            const.ShowDialog("Please login to book tickets")
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            return
        }

        // Safe: get current user
        currentUser = const.requireCurrentUser()
        Log.d("TicketBooking", "Current user: ${currentUser.email}")


        // Get event
        event = intent.getParcelableExtra("event") ?: return
        Log.d("TicketBooking", "Event name: ${event.name}")

        txtTitle.text = event.name

        fun formatEventDate(start: String, end: String): String {

            // Parse ISO date-time with offset
            val startDateTime = OffsetDateTime.parse(start)
            val endDateTime = OffsetDateTime.parse(end)

            // Desired output format
            val formatter = DateTimeFormatter.ofPattern(
                "EEE, dd MMM, h:mm a",
                Locale.ENGLISH
            )

            val startFormatted = startDateTime.format(formatter)
            val endFormatted = endDateTime.format(formatter)

            return "$startFormatted - $endFormatted"
        }

        tvDate.text = formatEventDate(
            event.start_date_time,
            event.end_date_time
        )


        tvMainLocation.text=event.location

        val basePrice = event.price

        // Set ticket prices based on base price
        price1 = basePrice                 // Early Bird
        price2 = basePrice + 200           // General Admission
        price3 = basePrice + 500           // VIP Pass

// Show prices in UI
        ticketPrice1.text = "₹%.2f".format(price1)
        ticketPrice2.text = "₹%.2f".format(price2)
        ticketPrice3.text = "₹%.2f".format(price3)


        btnProceed.setOnClickListener {
            val const = Const(this)
            Log.d("BookingFlow", "Proceed button clicked")

            // Step 1: check if user is logged in
            if (!const.isLoggedIn()) {
                Log.d("BookingFlow", "User not logged in")
                const.ShowDialog("Please login to book tickets")
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
                return@setOnClickListener
            }
            Log.d("BookingFlow", "User is logged in")

            // Step 2: get current logged-in user
            val currentUser = try {
                val user = const.requireCurrentUser()
                Log.d("BookingFlow", "Current user: ${user.id}")
                user
            } catch (e: IllegalStateException) {
                e.printStackTrace()
                Log.d("BookingFlow", "User session expired")
                const.ShowDialog("User session expired. Please login again.")
                startActivity(Intent(this, LoginActivity::class.java))
                finish()
                return@setOnClickListener
            }

            // Step 3: ensure at least one ticket selected
            val totalSelected = countFirst + countGeneral + countVip
            Log.d("BookingFlow", "Tickets selected - First: $countFirst, General: $countGeneral, VIP: $countVip, Total: $totalSelected")
            if (totalSelected == 0) {
                Log.d("BookingFlow", "No tickets selected")
                const.ShowDialog("Please select at least one ticket")
                return@setOnClickListener
            }

            // Step 4: build selected tickets list
            val selectedTickets = ArrayList<SelectedTicket>()
            if (countFirst > 0) {
                selectedTickets.add(SelectedTicket(event.name, "Early Bird", countFirst, price1))
                Log.d("BookingFlow", "Added Early Bird tickets: $countFirst x $price1")
            }
            if (countGeneral > 0) {
                selectedTickets.add(SelectedTicket(event.name, "General Admission", countGeneral, price2))
                Log.d("BookingFlow", "Added General Admission tickets: $countGeneral x $price2")
            }
            if (countVip > 0) {
                selectedTickets.add(SelectedTicket(event.name, "VIP PASS", countVip, price3))
                Log.d("BookingFlow", "Added VIP tickets: $countVip x $price3")
            }

            // Step 5: calculate total price
            val totalPrice = selectedTickets.sumOf { it.totalPrice }
            Log.d("BookingFlow", "Total price calculated: $totalPrice")

            // Step 6: pass data to OrderDetailsActivity
            val intent = Intent(this, OrderDetailsActivity::class.java)
            intent.putParcelableArrayListExtra("selectedTickets", selectedTickets)
            intent.putExtra("totalPrice", totalPrice)
            intent.putExtra("event", event)
            intent.putExtra("userId", currentUser.id) // important for order tracking
            Log.d("BookingFlow", "Starting OrderDetailsActivity with data: userId=${currentUser.id}, totalPrice=$totalPrice, tickets=${selectedTickets.size}")
            startActivity(intent)
        }


        setupTicketCounter(
            minusFirst, ticketsNumber, plusFirst, { countFirst = it },
            plusFilledIcon = R.drawable.ic_add_fill,
            plusUnfilledIcon = R.drawable.ic_add_no_fill,
            minusFilledIcon = R.drawable.ic_minus_fill,
            minusUnfilledIcon = R.drawable.ic_minus_no_fill
        )

        setupTicketCounter(
            minusGeneral, generalTicketsNumber, plusGeneral, { countGeneral = it },
            plusFilledIcon = R.drawable.ic_add_fill,
            plusUnfilledIcon = R.drawable.ic_add_no_fill,
            minusFilledIcon = R.drawable.ic_minus_fill,
            minusUnfilledIcon = R.drawable.ic_minus_no_fill
        )

        setupTicketCounter(
            minusVip, vipTicketsNumber, plusVip, { countVip = it },
            plusFilledIcon = R.drawable.ic_add_fill,
            plusUnfilledIcon = R.drawable.ic_add_no_fill,
            minusFilledIcon = R.drawable.ic_minus_fill,
            minusUnfilledIcon = R.drawable.ic_minus_no_fill
        )


    }

    // Update total tickets and price
    private fun updateTotals() {
        val totalTickets = countFirst + countGeneral + countVip
        val totalPrice = (countFirst * price1) + (countGeneral * price2) + (countVip * price3)

        Xtickets.text = "$totalTickets tickets selected"
        finalPrice.text = "₹%.2f".format(totalPrice)

        // Smooth fade-in/fade-out for bottom layout
        if (totalTickets > 0 && rvBottom.visibility == View.GONE) {
            rvBottom.alpha = 0f
            rvBottom.visibility = View.VISIBLE
            rvBottom.animate().alpha(1f).setDuration(200).start()
        } else if (totalTickets == 0 && rvBottom.visibility == View.VISIBLE) {
            rvBottom.animate().alpha(0f).setDuration(200).withEndAction {
                rvBottom.visibility = View.GONE
            }.start()
        }
    }


    // Generic setup function for increment/decrement buttons
    private fun setupTicketCounter(
        minusButton: ImageView,
        numberText: TextView,
        plusButton: ImageView,
        onCountChanged: (Int) -> Unit,
        plusFilledIcon: Int,
        plusUnfilledIcon: Int,
        minusFilledIcon: Int,
        minusUnfilledIcon: Int
    ) {
        var count = numberText.text.toString().toIntOrNull() ?: 0

        // Fetch padding values from resources
        val paddingFilled = resources.getDimensionPixelSize(R.dimen._1sdp)
        val paddingDefault = resources.getDimensionPixelSize(R.dimen._2sdp)

        fun updateIcons() {
            // Update minus icon and padding
            if (count > 0) {
                minusButton.setImageResource(minusFilledIcon)
                minusButton.setPadding(paddingFilled, paddingFilled, paddingFilled, paddingFilled)
            } else {
                minusButton.setImageResource(minusUnfilledIcon)
                minusButton.setPadding(paddingDefault, paddingDefault, paddingDefault, paddingDefault)
            }

            // Update plus icon (optional: same padding logic if needed)
            plusButton.setImageResource(if (count > 0) plusFilledIcon else plusUnfilledIcon)
        }

        plusButton.setOnClickListener {
            count++
            numberText.text = count.toString()
            onCountChanged(count)
            updateIcons()
            updateTotals()
        }

        minusButton.setOnClickListener {
            if (count > 0) {
                count--
                numberText.text = count.toString()
                onCountChanged(count)
                updateIcons()
                updateTotals()
            }
        }

        // Initialize icons and padding
        updateIcons()
    }

}

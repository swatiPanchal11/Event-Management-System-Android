package com.netratechnosys.eventhive.Activity

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.netratechnosys.eventhive.Adapter.TicketDetailsAdapter
import com.netratechnosys.eventhive.Model.GetEvent
import com.netratechnosys.eventhive.Model.SelectedTicket
import com.netratechnosys.eventhive.R
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

class TicketActivity : AppCompatActivity() {

    private lateinit var btnBack: ImageView
    private lateinit var txtTitle: TextView
    private lateinit var username: TextView
    private lateinit var time: TextView
    private lateinit var txtLocation: TextView
    private lateinit var txtDate: TextView
    private var tickets: ArrayList<SelectedTicket>? = null
    private lateinit var event: GetEvent
    private lateinit var recycleTickets: RecyclerView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_ticket)

        // Apply window insets for edge-to-edge
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        tickets = intent.getParcelableArrayListExtra("selectedTickets")

        // Get the event from intent
        event = intent.getParcelableExtra("event") ?: run {
            Log.e("TicketActivity", "No event passed!")
            finish()
            return
        }

        // Initialize views
        btnBack = findViewById(R.id.btnBack)
        txtTitle = findViewById(R.id.txtTitle)
        username = findViewById(R.id.username)
        time = findViewById(R.id.time)
        txtLocation = findViewById(R.id.txtLocation)
        txtDate = findViewById(R.id.txtDate)

        // Back button click
        btnBack.setOnClickListener {
            val intent = Intent(this, DashboardActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }

        recycleTickets = findViewById(R.id.recycleTickets)
        recycleTickets.layoutManager = LinearLayoutManager(this)
        tickets?.let {
            val adapter = TicketDetailsAdapter(it)
            recycleTickets.adapter = adapter
        }

        // Populate ticket details
        populateTicketDetails()
    }

    private fun populateTicketDetails() {
        Log.d("TicketActivity", "Displaying event: ${event.name}")

        // Event title
        txtTitle.text = event.name

        // Organizer / username
        username.text = event.organizer_name ?: "Organizer"

        // Location - last two parts only (e.g., "Mumbai, India")
        txtLocation.text = event.location?.split(",")?.map { it.trim() }?.takeLast(2)?.joinToString(", ") ?: "Unknown"

        // Date and time formatting
        event.start_date_time?.let { dateTimeString ->
            val dateTime = OffsetDateTime.parse(dateTimeString)

            val dateFormatter = DateTimeFormatter.ofPattern("EEE, dd MMM")
            txtDate.text = dateTime.format(dateFormatter)

            val timeFormatter = DateTimeFormatter.ofPattern("hh:mm a")
            time.text = dateTime.format(timeFormatter)
        } ?: run {
            txtDate.text = "Unknown"
            time.text = "Unknown"
        }
    }
}

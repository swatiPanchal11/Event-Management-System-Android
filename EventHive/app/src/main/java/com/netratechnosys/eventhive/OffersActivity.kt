package com.netratechnosys.eventhive

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.netratechnosys.eventhive.Adapter.CouponAdapter
import com.netratechnosys.eventhive.Database.SupabaseHolder
import com.netratechnosys.eventhive.Model.Coupon
import com.netratechnosys.eventhive.Model.CouponDto
import com.netratechnosys.eventhive.Model.SelectedTicket
import io.github.jan.supabase.postgrest.from
import kotlinx.coroutines.launch
import java.util.Objects.isNull

class OffersActivity : AppCompatActivity() {

    private lateinit var adapter: CouponAdapter
    private val TAG = "====OFFER===="
    private lateinit var btnBack: ImageView

    private lateinit var recyclerView: RecyclerView
    private lateinit var noRecords: TextView
    private var selectedTickets: ArrayList<SelectedTicket>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_offers)
        Log.d(TAG, "onCreate: OffersActivity started")

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // -----------------------------
        // Get selected tickets from intent
        // -----------------------------
        selectedTickets = intent.getParcelableArrayListExtra("selectedTickets")
        Log.d(TAG, "Selected tickets received: ${selectedTickets?.size ?: 0}")
        selectedTickets?.forEach {
            Log.d(TAG, "TicketType: '${it.ticketType}', Count: ${it.count}")
        }

        // -----------------------------
        // Initialize views
        // -----------------------------
        btnBack = findViewById(R.id.btnBack)
        btnBack.setOnClickListener { finish() }

        recyclerView = findViewById(R.id.rvCoupons)
        noRecords = findViewById(R.id.noRecords)
        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = CouponAdapter(emptyList()) { coupon ->
            // Handle coupon redeem click
            redeemCoupon(coupon)
        }
        recyclerView.adapter = adapter

        // -----------------------------
        // Check ticket eligibility
        // -----------------------------
        val eligibilityCounts = getEligibilityCounts(selectedTickets)
        Log.d(TAG, "Eligibility counts: VIP=${eligibilityCounts.vip}, General/EarlyBird=${eligibilityCounts.general}")

        if (!isEligible(eligibilityCounts)) {
            Log.d(TAG, "User NOT eligible for offers")
            noRecords.apply {
                text = "No offers available.\nAt least 2 general, or 1 VIP ticket to get exclusive offers."
                visibility = View.VISIBLE
            }
            recyclerView.visibility = View.GONE
        } else {
            Log.d(TAG, "User eligible for offers")
            noRecords.visibility = View.GONE
            recyclerView.visibility = View.VISIBLE

            // Fetch and display coupons
            lifecycleScope.launch {
                fetchAndDisplayCoupons()
            }
        }
    }

    // -----------------------------
    // Coupon redeem handler
    // -----------------------------
    private fun redeemCoupon(coupon: Coupon) {
        val resultIntent = Intent().apply {
            putExtra("discountAmount", coupon.discount)
            putExtra("promoCode", coupon.description)
        }
        setResult(RESULT_OK, resultIntent)
        finish() // close OffersActivity and return to OrderDetailsActivity
    }

    // -----------------------------
    // Data class to hold ticket counts
    // -----------------------------
    data class EligibilityCounts(val vip: Int, val general: Int)

    // -----------------------------
    // Calculate counts of eligible tickets
    // -----------------------------
    private fun getEligibilityCounts(tickets: List<SelectedTicket>?): EligibilityCounts {
        if (tickets.isNullOrEmpty()) return EligibilityCounts(0, 0)

        fun normalizeType(type: String): String {
            return when (type.trim().lowercase()) {
                "general", "general admission" -> "General"
                "earlybird", "early bird" -> "EarlyBird"
                "vip", "vip pass" -> "VIP"
                else -> type
            }
        }

        val vipCount = tickets.filter { normalizeType(it.ticketType) == "VIP" }.sumOf { it.count }
        val generalCount = tickets.filter {
            val t = normalizeType(it.ticketType)
            t == "General" || t == "EarlyBird"
        }.sumOf { it.count }

        return EligibilityCounts(vip = vipCount, general = generalCount)
    }

    // -----------------------------
    // Determine eligibility
    // -----------------------------
    private fun isEligible(counts: EligibilityCounts): Boolean {
        val eligible = counts.vip >= 1 || counts.general >= 2
        Log.d(TAG, "Eligibility check -> VIP: ${counts.vip}, General/EarlyBird: ${counts.general}, Eligible: $eligible")
        return eligible
    }

    // -----------------------------
    // Fetch coupons from Supabase
    // -----------------------------
    private suspend fun fetchAndDisplayCoupons() {
        try {
            val now = java.time.OffsetDateTime.now().toString()
            Log.d(TAG, "Fetching active coupons, filtering by current time: $now")

            val response = SupabaseHolder.client
                .from("coupons")
                .select {
                    filter {
                        or {
                            lte("valid_from", now)
                            isNull("valid_from")
                        }
                        or {
                            gte("valid_to", now)
                            isNull("valid_to")
                        }
                    }
                }
                .decodeList<CouponDto>()

            Log.d(TAG, "Fetched ${response.size} coupons from Supabase")

            val coupons = response.map {
                val discountText = if (it.discount_type == "percentage")
                    "${it.discount_amount.toInt()}%"
                else
                    "₹${it.discount_amount.toInt()}"

                Coupon(
                    discount = discountText,
                    description = it.code
                )
            }

            if (coupons.isEmpty()) {
                noRecords.apply {
                    text = "No offers available.\nAt least 2 general, or 1 VIP ticket to get exclusive offers."
                    visibility = View.VISIBLE
                }
                recyclerView.visibility = View.GONE
            } else {
                adapter.updateData(coupons)
                recyclerView.visibility = View.VISIBLE
                noRecords.visibility = View.GONE
            }

        } catch (e: Exception) {
            Log.e(TAG, "Error fetching coupons", e)
            noRecords.apply {
                text = "Failed to load offers.\nPlease try again later."
                visibility = View.VISIBLE
            }
            recyclerView.visibility = View.GONE
        }
    }
}

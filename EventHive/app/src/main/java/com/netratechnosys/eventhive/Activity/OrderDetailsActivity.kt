package com.netratechnosys.eventhive.Activity

import android.app.Dialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.renderscript.Allocation
import android.renderscript.Element
import android.renderscript.RenderScript
import android.renderscript.ScriptIntrinsicBlur
import android.util.Log
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.netratechnosys.eventhive.Adapter.SelectedTicketsAdapter
import com.netratechnosys.eventhive.Const
import com.netratechnosys.eventhive.Database.SupabaseHolder
import com.netratechnosys.eventhive.Model.GetEvent
import com.netratechnosys.eventhive.Model.SelectedTicket
import com.netratechnosys.eventhive.OffersActivity
import com.netratechnosys.eventhive.R
import com.razorpay.Checkout
import com.razorpay.PaymentResultListener
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.filter.FilterOperator
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.json.JSONObject
import java.time.OffsetDateTime
import java.util.UUID

class OrderDetailsActivity : AppCompatActivity(), PaymentResultListener {

    private lateinit var recycleTickets: RecyclerView
    private lateinit var rvViewAllOffers: RelativeLayout
    private lateinit var rvViewAllPaymentOffers: RelativeLayout
    private lateinit var btnCheckout: TextView
    private lateinit var subtotalPrice: TextView
    private lateinit var feesPrice: TextView
    private lateinit var btnBack: ImageView
    private lateinit var taxPrice: TextView
    private lateinit var feesPrice2: TextView
    private lateinit var discountPrice: TextView
    private lateinit var totalPrice: TextView
    private lateinit var finalPrice: TextView
    private lateinit var event: GetEvent
    private var tickets: ArrayList<SelectedTicket>? = null
    private lateinit var adapter: SelectedTicketsAdapter
    private lateinit var userId: String
    private var promoDiscount = 0.0
    private var appliedPromoCode: String? = null
    private val OFFERS_REQUEST_CODE = 1001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_order_details)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Bind UI
        subtotalPrice = findViewById(R.id.subtotalPrice)
        feesPrice = findViewById(R.id.feesPrice)
        taxPrice = findViewById(R.id.taxPrice)
        feesPrice2 = findViewById(R.id.feesPrice2)
        discountPrice = findViewById(R.id.discountPrice)
        totalPrice = findViewById(R.id.totalPrice)
        finalPrice = findViewById(R.id.finalPrice)
        rvViewAllOffers = findViewById(R.id.rvViewAllOffers)
        rvViewAllPaymentOffers = findViewById(R.id.rvViewAllPaymentOffers)
        userId = intent.getStringExtra("userId") ?: return
        event = intent.getParcelableExtra("event") ?: return
        tickets = intent.getParcelableArrayListExtra("selectedTickets")

        recycleTickets = findViewById(R.id.recycleTickets)
        btnCheckout = findViewById(R.id.btnCheckout)
        btnBack = findViewById(R.id.btnBack)

        btnBack.setOnClickListener { finish() }

        setupRecyclerView()

        // Offers click
        rvViewAllOffers.setOnClickListener {
            val intent = Intent(this, OffersActivity::class.java)
            intent.putParcelableArrayListExtra("selectedTickets", tickets)
            startActivityForResult(intent, OFFERS_REQUEST_CODE)
        }

        // Payment offers click triggers Razorpay directly
        rvViewAllPaymentOffers.setOnClickListener {
            startRazorpayPayment()
        }

        // Update payment summary
        updatePaymentSummary()
        Log.d("Checkout", "Initial Total price: ${totalPrice.text}")

        // Checkout button triggers Razorpay
        btnCheckout.setOnClickListener {
                startRazorpayPayment()
        }
    }

    // ---------------- Razorpay Integration ----------------

    private fun startRazorpayPayment() {
        val checkout = Checkout()
        checkout.setKeyID("rzp_test_VH2sKQbQS6rrdL") // Replace with your Razorpay key
        Checkout.preload(applicationContext)

        try {
            val amountStr = totalPrice.text.toString().replace("₹", "")
            val amountInPaise = (amountStr.toDouble() * 100).toInt()

            Log.d("Razorpay", "Starting payment for ₹$amountStr -> $amountInPaise paise")

            val options = JSONObject()
            options.put("name", "EventHive Tickets")
            options.put("description", "Event Tickets Payment")
            options.put("currency", "INR")
            options.put("amount", amountInPaise)

            val prefill = JSONObject()
            prefill.put("email", "test@example.com")
            prefill.put("contact", "9999999999")
            options.put("prefill", prefill)

            checkout.open(this, options)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error in payment: ${e.message}", Toast.LENGTH_SHORT).show()
            Log.e("Razorpay", "Exception: ${e.message}")
        }
    }

    override fun onPaymentSuccess(razorpayPaymentID: String) {
        Log.d("Razorpay", "Payment Successful: $razorpayPaymentID")
        Toast.makeText(this, "Payment Successful: $razorpayPaymentID", Toast.LENGTH_SHORT).show()

        // Handle DB insert with actual Razorpay ID
        handleCheckout(razorpayPaymentID)
    }

    override fun onPaymentError(code: Int, response: String?) {
        Log.e("Razorpay", "Payment failed: $response")
    }

    // ---------------- Activity Result for Offers ----------------

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == OFFERS_REQUEST_CODE && resultCode == RESULT_OK) {
            data?.let { intent ->
                val discountAmountStr = intent.getStringExtra("discountAmount") ?: "0"
                val promoCode = intent.getStringExtra("promoCode") ?: ""
                val discountAmount = parseDiscount(discountAmountStr)
                applyPromo(promoCode, discountAmount)
                Log.d("OffersResult", "Applied promo: $promoCode, discount: $discountAmount")
            }
        }
    }

    // ---------------- RecyclerView ----------------

    private fun setupRecyclerView() {
        recycleTickets.layoutManager = LinearLayoutManager(this)
        tickets?.let {
            adapter = SelectedTicketsAdapter(it)
            recycleTickets.adapter = adapter
        }
    }

    // ---------------- Payment Summary ----------------

    private fun parseDiscount(discountStr: String): Double {
        val subtotal = tickets?.sumOf { it.totalPrice ?: 0.0 } ?: 0.0
        return when {
            discountStr.endsWith("%") -> (subtotal * (discountStr.removeSuffix("%").toDoubleOrNull() ?: 0.0) / 100).coerceAtMost(subtotal)
            discountStr.startsWith("₹") -> (discountStr.removePrefix("₹").toDoubleOrNull() ?: 0.0).coerceAtMost(subtotal)
            else -> (discountStr.toDoubleOrNull() ?: 0.0).coerceAtMost(subtotal)
        }
    }

    private fun applyPromo(code: String, discountAmount: Double) {
        appliedPromoCode = code
        promoDiscount = discountAmount.coerceAtLeast(0.0)
        Log.d("Promo", "Applied: $code, Discount: $promoDiscount")
        updatePaymentSummary()
    }

    private fun updatePaymentSummary() {
        val ticketSubtotal = tickets?.sumOf { it.totalPrice ?: 0.0 } ?: 0.0
        val bookingFee = ticketSubtotal * 0.03
        val tax = ticketSubtotal * 0.05
        val otherFees = 50.0
        val discount = promoDiscount

        val postDiscountTotal = (ticketSubtotal + bookingFee + tax + otherFees - discount).coerceAtLeast(0.0)

        subtotalPrice.text = "₹%.2f".format(ticketSubtotal)
        feesPrice.text = "₹%.2f".format(bookingFee)
        taxPrice.text = "₹%.2f".format(tax)
        feesPrice2.text = "₹%.2f".format(otherFees)
        discountPrice.text = "₹%.2f".format(discount)
        totalPrice.text = "₹%.2f".format(postDiscountTotal)
        finalPrice.text = totalPrice.text

        Log.d("PaymentSummary", "Subtotal:$ticketSubtotal, Fees:$bookingFee, Tax:$tax, Other:$otherFees, Discount:$discount, Total:$postDiscountTotal")
    }

    // ---------------- Checkout and Database Insert ----------------

    private fun handleCheckout(razorpayPaymentID: String) {
        lifecycleScope.launch {
            handleCheckoutSuspend(razorpayPaymentID)
        }
    }

    private suspend fun handleCheckoutSuspend(razorpayPaymentID: String) {
        val selectedTickets = tickets
        if (selectedTickets.isNullOrEmpty()) {
            Log.w("Checkout", "No tickets selected!")
            Const(this@OrderDetailsActivity).ShowDialog("No tickets selected!")
            return
        }

        Log.d("Checkout", "Starting checkout for ${selectedTickets.size} tickets with payment ID $razorpayPaymentID")

        selectedTickets.forEach { ticket ->
            val count = ticket.count
            val pricePerTicket = ticket.pricePerTicket ?: 0.0
            val totalTicketPrice = count * pricePerTicket

            val ticketSubtotal = tickets?.sumOf { it.totalPrice ?: 0.0 } ?: 0.0
            val bookingFee = ticketSubtotal * 0.03
            val tax = ticketSubtotal * 0.05
            val otherFees = 50.0

            val proportionalShare = totalTicketPrice / ticketSubtotal
            val ticketFinalTotal = (proportionalShare * (ticketSubtotal + bookingFee + tax + otherFees - promoDiscount)).coerceAtLeast(0.0)

            val discount = Discount(
                coupon_code = appliedPromoCode,
                total_amount = ticketFinalTotal,
                price_per_ticket = pricePerTicket
            )

            val bookingDetails = BookingDetails(
                ticket_count = count,
                discount = discount
            )

            val transactionDetails = TransactionDetails(
                bank = null,
                method = "Razorpay",
                status = "success",
                paid_at = OffsetDateTime.now().toString(),
                signature = razorpayPaymentID,
                payment_id = razorpayPaymentID,
                wallet = null
            )

            // ✅ Lookup coupon UUID
            val couponUUID = if (!appliedPromoCode.isNullOrEmpty()) getCouponUUID(appliedPromoCode!!) else null

            val booking = Booking(
                id = generateUUID(),
                user_id = userId,
                event_id = event.id ?: 0,
                booking_timestamp = OffsetDateTime.now().toString(),
                booking_type = normalizeTicketType(ticket.ticketType),
                booking_details = bookingDetails,
                transaction = Transaction(
                    status = "success",
                    order_id = generateOrderId()
                ),
                transaction_details = transactionDetails,
                created_at = OffsetDateTime.now().toString(),
                updated_at = OffsetDateTime.now().toString(),
                coupon_id = couponUUID
            )

            Log.d("Checkout", "Prepared booking for ticket: ${ticket.ticketType}, Total: $ticketFinalTotal, CouponUUID: $couponUUID")

            saveBookingToDB(booking)
        }

        Log.d("Checkout", "All tickets processed. Showing checkout dialog.")
        showCheckoutDialog()
    }

    private fun saveBookingToDB(booking: Booking) {
        Const(this).SetProgress(true)
        lifecycleScope.launch {
            try {
                val response = SupabaseHolder.client
                    .from("bookings")
                    .insert(booking)

                if (response.data != null) {
                    Log.d("BookingDB", "Booking saved: ${booking.id}, Details: ${booking.booking_details}")
                } else {
                    Log.e("BookingDB", "Error saving booking: $response")
                }

            } catch (e: Exception) {
                Log.e("BookingDB", "Exception saving booking: ${booking.id}", e)
            } finally {
                Const(this@OrderDetailsActivity).SetProgress(false)
            }
        }
    }

    // Define a simple data class for decoding
    @Serializable
    data class CouponUUID(val id: String)

    suspend fun getCouponUUID(code: String): String? {
        return try {
            // Query only the "id" column with a filter inside the select block
            val couponRecord = SupabaseHolder.client
                .from("coupons")
                .select(columns = Columns.list("id")) {
                    filter {
                        eq("code", code)
                    }
                }
                .decodeSingle<CouponUUID>()

            Log.d("CouponLookup", "Found coupon UUID for code $code: ${couponRecord.id}")
            couponRecord.id

        } catch (e: Exception) {
            Log.e("CouponLookup", "Failed to fetch UUID for coupon '$code'", e)
            null
        }
    }

    // ---------------- Checkout Dialog ----------------

    private fun showCheckoutDialog() {
        Const(this).SetProgress(true)
        val dialog = Dialog(this, R.style.FullScreenDialogBlurTheme)
        dialog.setContentView(R.layout.dialog_checkout)

        dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val blurBackground = dialog.findViewById<ImageView>(R.id.blurBackground)
        val rootView = window?.decorView?.rootView
        rootView?.let {
            val bitmap = Bitmap.createBitmap(it.width, it.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            it.draw(canvas)
            blurBackground.setImageBitmap(blurBitmap(bitmap, 25f))
        }

        val btnViewTicket = dialog.findViewById<TextView>(R.id.btnViewTicket)
        val btnHome = dialog.findViewById<LinearLayout>(R.id.home)

        btnViewTicket.setOnClickListener {
            val intent = Intent(this, TicketActivity::class.java)
            intent.putExtra("event", event)
            intent.putParcelableArrayListExtra("selectedTickets", tickets)
            startActivity(intent)
            dialog.dismiss()
            finish()
        }

        btnHome.setOnClickListener {
            dialog.dismiss()
            val intent = Intent(this, DashboardActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }

        dialog.show()
        Const(this).SetProgress(false)
    }

    private fun blurBitmap(bitmap: Bitmap, radius: Float): Bitmap {
        val outputBitmap = Bitmap.createBitmap(bitmap)
        val renderScript = RenderScript.create(this)
        val input = Allocation.createFromBitmap(renderScript, bitmap)
        val output = Allocation.createFromBitmap(renderScript, outputBitmap)
        val script = ScriptIntrinsicBlur.create(renderScript, Element.U8_4(renderScript))
        script.setRadius(radius)
        script.setInput(input)
        script.forEach(output)
        output.copyTo(outputBitmap)
        renderScript.destroy()
        return outputBitmap
    }

    // ---------------- Helpers ----------------

    private fun generateUUID(): String = UUID.randomUUID().toString()
    private fun generateOrderId(): String = "ORD" + System.currentTimeMillis()
    private fun normalizeTicketType(ticketType: String): String {
        return when (ticketType.trim().lowercase()) {
            "early bird" -> "EarlyBird"
            "general admission", "general" -> "General"
            "vip" -> "VIP"
            else -> "General"
        }
    }

    // ---------------- Data Models ----------------

    @Serializable
    data class Discount(
        val coupon_code: String? = null,
        val total_amount: Double = 0.0,
        val price_per_ticket: Double = 0.0
    )

    @Serializable
    data class BookingDetails(
        val ticket_count: Int,
        val discount: Discount = Discount()
    )

    @Serializable
    data class Transaction(val status: String, val order_id: String)

    @Serializable
    data class TransactionDetails(
        val bank: String? = null,
        val method: String,
        val status: String,
        val wallet: String? = null,
        val paid_at: String,
        val signature: String,
        val payment_id: String
    )

    @Serializable
    data class Booking(
        val id: String,
        val user_id: String,
        val event_id: Int,
        val booking_timestamp: String,
        val booking_type: String,
        val booking_details: BookingDetails,
        val transaction: Transaction,
        val transaction_details: TransactionDetails,
        val created_at: String,
        val updated_at: String,
        val coupon_id: String? = null
    )
}

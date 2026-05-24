package com.netratechnosys.eventhive.Activity

import android.os.Bundle
import android.util.Log
import android.widget.Button
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.netratechnosys.eventhive.R
import com.razorpay.Checkout
import com.razorpay.PaymentResultListener
import org.json.JSONObject

class PaymentActivity : AppCompatActivity(), PaymentResultListener {

    private var amountToPay = 10 // in paise (₹0.10 for test fallback)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_payment)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Preload Razorpay Checkout
        Checkout.preload(applicationContext)

        val btnPayNow = findViewById<Button>(R.id.btnPayNow)
        btnPayNow.setOnClickListener {
            startPayment()
        }
    }

    private fun startPayment() {
        val checkout = Checkout()
        checkout.setKeyID("rzp_test_VH2sKQbQS6rrdL") // Replace with your Razorpay Test Key

        try {
            amountToPay = intent.getIntExtra("amountToPay", 100) // fallback 100 paise

            val options = JSONObject()
            options.put("name", "EventHive Tickets")
            options.put("description", "Event Tickets Payment")
            options.put("currency", "INR")
            options.put("amount", amountToPay) // Amount in paise

            val prefill = JSONObject()
            prefill.put("email", "test@example.com")
            prefill.put("contact", "9999999999")
            options.put("prefill", prefill)

            checkout.open(this, options)
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error in payment: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    // Called when payment is successful
    override fun onPaymentSuccess(razorpayPaymentID: String) {
        Toast.makeText(this, "Payment Successful: $razorpayPaymentID", Toast.LENGTH_SHORT).show()
        // Here you can call your Supabase backend to save transaction
        finish()
    }

    // Called when payment failed
    override fun onPaymentError(code: Int, response: String?) {
        Toast.makeText(this, "Payment failed: $response", Toast.LENGTH_SHORT).show()
        Log.d("pay","$response")
    }
}

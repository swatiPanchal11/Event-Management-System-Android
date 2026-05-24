package com.netratechnosys.adminhive.Activity

import android.app.DatePickerDialog
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.lifecycleScope
import com.netratechnosys.adminhive.Const
import com.netratechnosys.adminhive.Model.Coupon
import com.netratechnosys.adminhive.databinding.ActivityCreateCouponBinding
import com.netratechnosys.eventhive.Database.SupabaseHolder
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.OffsetDateTime
import java.util.Calendar

class CreateCouponActivity : AppCompatActivity() {
    private lateinit var binding: ActivityCreateCouponBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        binding = ActivityCreateCouponBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // ---------- MODE HANDLING ----------
        val mode = intent.getStringExtra("MODE") ?: "CREATE"
        val coupon: Coupon? = intent.getParcelableExtra("COUPON_DATA")

        if (mode == "EDIT" && coupon != null) {

            binding.heading.text = "Edit Coupon"
            // Button text
            binding.btnCreateCoupon.text = "Edit"

            // Coupon code
            binding.editCouponCode.setText(coupon.code)
            binding.editCouponCode.isEnabled = false

            // Discount amount
            binding.editDiscountAmount.setText(coupon.discount_amount.toString())

            // Discount type
            binding.txtDiscountType.text =
                if (coupon.discount_type.lowercase() == "percentage") "Percentage" else "Fixed"

            // ---------- Dates ----------
            val validFromDisplay = formatDateForDisplay(coupon.valid_from)
            val validToDisplay = formatDateForDisplay(coupon.valid_to)

            binding.txtValidFrom.text = validFromDisplay
            binding.txtValidFrom.tag = coupon.valid_from  // keep DB format

            binding.txtValidTo.text = validToDisplay
            binding.txtValidTo.tag = coupon.valid_to
        }
        else {
            binding.btnCreateCoupon.text = "Create"
        }

        // ---------- BACK ----------
        binding.btnBack.setOnClickListener { finish() }

        // ---------- DATE PICKERS ----------
        binding.rvValidFrom.setOnClickListener { showDatePickerStart() }
        binding.rvValidTo.setOnClickListener { showDatePickerEnd() }

        // ---------- DISCOUNT TYPE ----------
        binding.rvDiscountType.setOnClickListener {
            binding.llDiscountType.visibility =
                if (binding.llDiscountType.visibility == View.GONE) View.VISIBLE else View.GONE
        }

        binding.txtFixed.setOnClickListener {
            binding.txtDiscountType.text = "Fixed"
            binding.llDiscountType.visibility = View.GONE
        }

        binding.txtPercentage.setOnClickListener {
            binding.txtDiscountType.text = "Percentage"
            binding.llDiscountType.visibility = View.GONE
        }

        // ---------- CREATE / RECREATE ----------
        binding.btnCreateCoupon.setOnClickListener {
            if (!validateCouponInputs()) return@setOnClickListener

            val code = binding.editCouponCode.text.toString().trim()
            val discountAmount = binding.editDiscountAmount.text.toString().toDouble()
            val discountType = binding.txtDiscountType.text.toString().lowercase()
            val validFrom = binding.txtValidFrom.tag as String
            val validTo = binding.txtValidTo.tag as String

            lifecycleScope.launch(Dispatchers.IO) {

                withContext(Dispatchers.Main) {
                    Const(this@CreateCouponActivity).SetProgress(true)
                }

                try {
                    val resultCoupon: Coupon = if (mode == "EDIT" && coupon != null) {
                        // --------- UPDATE (EDIT) ---------
                        SupabaseHolder.client.postgrest["coupons"]
                            .update(
                                {
                                    set("discount_amount", discountAmount)
                                    set("discount_type", discountType)
                                    set("valid_from", validFrom)
                                    set("valid_to", validTo)
                                }
                            ) {
                                filter {
                                    eq("code", coupon.code)  // filter by coupon code
                                }
                                select() // return updated record
                            }
                            .decodeSingle<Coupon>()

                    } else {
                        // --------- CREATE ---------
                        SupabaseHolder.client.postgrest["coupons"]
                            .insert(
                                Coupon(
                                    code = code,
                                    discount_amount = discountAmount,
                                    discount_type = discountType,
                                    valid_from = validFrom,
                                    valid_to = validTo,
                                    max_usage_per_user = 1,
                                    max_total_usage = null
                                )
                            ) {
                                select() // return inserted record
                            }
                            .decodeSingle<Coupon>()
                    }

                    withContext(Dispatchers.Main) {
                        Const(this@CreateCouponActivity).SetProgress(false)
                        val action = if (mode == "EDIT") "updated" else "created"
                        Toast.makeText(
                            this@CreateCouponActivity,
                            "Coupon $action: ${resultCoupon.code}",
                            Toast.LENGTH_LONG
                        ).show()
                        finish()
                    }

                } catch (e: Exception) {
                    Log.e("CreateCoupon", "Operation failed", e)
                    withContext(Dispatchers.Main) {
                        Const(this@CreateCouponActivity).SetProgress(false)
                        Toast.makeText(
                            this@CreateCouponActivity,
                            e.localizedMessage ?: "Something went wrong",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }
    }

    private fun formatDateForDisplay(dbDate: String): String {
        return try {
            // Convert "2026-01-01 00:00:00+00" -> "2026-01-01T00:00:00+00:00"
            val normalized = dbDate
                .replace(" ", "T")      // replace space with T
                .let { if (it.endsWith("+00")) "$it:00" else it } // add seconds offset if missing

            val odt = OffsetDateTime.parse(normalized)  // parse ISO string
            "${odt.dayOfMonth}-${odt.monthValue}-${odt.year}"  // dd-M-yyyy format
        } catch (e: Exception) {
            dbDate // fallback
        }
    }

    private fun showDatePickerStart() {
        val c = Calendar.getInstance()
        DatePickerDialog(
            this,
            { _, y, m, d ->
                val display = "$d-${m + 1}-$y"
                binding.txtValidFrom.text = display
                val formattedForDb = String.format("%04d-%02d-%02d", y, m + 1, d)
                binding.txtValidFrom.tag = formattedForDb
            },
            c.get(Calendar.YEAR),
            c.get(Calendar.MONTH),
            c.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun showDatePickerEnd() {
        val c = Calendar.getInstance()
        DatePickerDialog(
            this,
            { _, y, m, d ->
                val display = "$d-${m + 1}-$y"
                binding.txtValidTo.text = display
                val formattedForDb = String.format("%04d-%02d-%02d", y, m + 1, d)
                binding.txtValidTo.tag = formattedForDb
            },
            c.get(Calendar.YEAR),
            c.get(Calendar.MONTH),
            c.get(Calendar.DAY_OF_MONTH)
        ).show()
    }



    private fun validateCouponInputs(): Boolean {
        val const = Const(this) // initialize your Const class

        val code = binding.editCouponCode.text.toString().trim()
        val discountAmountStr = binding.editDiscountAmount.text.toString().trim()
        val discountType = binding.txtDiscountType.text.toString()
        val validFromTag = binding.txtValidFrom.tag as? String
        val validToTag = binding.txtValidTo.tag as? String
        val startDate = validFromTag ?: ""
        val endDate = validToTag ?: ""

        // Coupon code required
        if (code.isEmpty()) {
            const.ShowDialog("Please enter coupon code")
            return false
        }

        // Discount type required
        if (discountType == "Select Discount Type") {
            const.ShowDialog("Please select discount type")
            return false
        }

        // Discount amount required & numeric
        val discountAmount = discountAmountStr.toDoubleOrNull()
        if (discountAmount == null || discountAmount <= 0) {
            const.ShowDialog("Please enter a discount amount")
            return false
        }

        // Start & End date required
        if (startDate.isEmpty()) {
            const.ShowDialog("Select start date")
            return false
        }

        if (endDate.isEmpty()) {
            const.ShowDialog("Select end date")
            return false
        }

        if (!validFromTag.isNullOrEmpty() && !validToTag.isNullOrEmpty()) {
            if (validFromTag > validToTag) {
                const.ShowDialog("Valid From date cannot be after Valid To date")
                return false
            }
        }

        return true
    }
}

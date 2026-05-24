package com.netratechnosys.adminhive.Fragment

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.netratechnosys.adminhive.Activity.CreateCouponActivity
import com.netratechnosys.adminhive.Adapter.CouponAdapter
import com.netratechnosys.adminhive.Model.Coupon
import com.netratechnosys.adminhive.R
import com.netratechnosys.eventhive.Database.SupabaseHolder
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

class CouponsFragment : Fragment() {

    private lateinit var tabActive: TextView
    private lateinit var tabExpired: TextView

    private lateinit var recycleActive: RecyclerView
    private lateinit var recycleExpire: RecyclerView

    private lateinit var activeCouponAdapter: CouponAdapter
    private lateinit var expireCouponAdapter: CouponAdapter

    private lateinit var btnManageCoupons: FloatingActionButton

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {

        val view = inflater.inflate(R.layout.fragment_coupons, container, false)

        // Initialize views
        tabActive = view.findViewById(R.id.tabActive)
        tabExpired = view.findViewById(R.id.tabExpired)
        recycleActive = view.findViewById(R.id.recycleActive)
        recycleExpire = view.findViewById(R.id.recycleExpire)
        btnManageCoupons = view.findViewById(R.id.btnManageCoupons)

        setupTabs()
        setupRecyclerViews()
        setupFab()
        startAutoRefresh()

        return view
    }

    private fun setupTabs() {
        tabActive.setOnClickListener { selectTab(isActive = true) }
        tabExpired.setOnClickListener { selectTab(isActive = false) }

        // Default tab selection
        selectTab(isActive = true)
    }

    private fun selectTab(isActive: Boolean) {
        val selectedTab = if (isActive) tabActive else tabExpired
        val unSelectedTab = if (isActive) tabExpired else tabActive

        selectedTab.setBackgroundResource(R.drawable.bg_tab_selected)
        unSelectedTab.setBackgroundResource(R.drawable.bg_tab_unselected)

        selectedTab.setTextColor(ContextCompat.getColor(requireContext(), R.color.white))
        unSelectedTab.setTextColor(ContextCompat.getColor(requireContext(), R.color.placeholder))

        // Show/hide RecyclerViews
        recycleActive.visibility = if (isActive) View.VISIBLE else View.GONE
        recycleExpire.visibility = if (isActive) View.GONE else View.VISIBLE
    }

    private fun setupFab() {
        btnManageCoupons.setOnClickListener {
            val intent = Intent(context, CreateCouponActivity::class.java)
            intent.putExtra("MODE", "CREATE")
            startActivity(intent)
        }
    }

    private fun setupRecyclerViews() {

        activeCouponAdapter = CouponAdapter(mutableListOf()) { coupon ->
            openEditCoupon(coupon)
        }

        expireCouponAdapter = CouponAdapter(mutableListOf()) { coupon ->
            openEditCoupon(coupon)
        }

        recycleActive.layoutManager = LinearLayoutManager(context)
        recycleActive.adapter = activeCouponAdapter

        recycleExpire.layoutManager = LinearLayoutManager(context)
        recycleExpire.adapter = expireCouponAdapter
    }

    private fun openEditCoupon(coupon: Coupon) {
        val intent = Intent(requireContext(), CreateCouponActivity::class.java)
        intent.putExtra("MODE", "EDIT")
        intent.putExtra("COUPON_DATA", coupon) // optional for prefilling later
        startActivity(intent)
    }


    private fun startAutoRefresh() {
        viewLifecycleOwner.lifecycleScope.launch {
            while (true) {
                fetchCoupons()   // refresh data
                kotlinx.coroutines.delay(1000)  // 1 second delay
            }
        }
    }

    private fun fetchCoupons() {
        lifecycleScope.launch(Dispatchers.IO) {
            try {
                Log.d("FetchCoupons", "Starting to fetch coupons from Supabase")

                // Fetch all coupons from Supabase
                val response = SupabaseHolder.client.postgrest["coupons"].select()
                val rawJson = response.data
                Log.d("FetchCoupons", "Raw JSON response: $rawJson")

                // Parse JSON into Coupon objects using Gson
                val listType = object : com.google.gson.reflect.TypeToken<List<Coupon>>() {}.type
                val coupons: List<Coupon> = com.google.gson.Gson().fromJson(rawJson, listType)
                Log.d("FetchCoupons", "Total mapped coupons: ${coupons.size}")

                val now = OffsetDateTime.now()

                // Separate active and expired coupons
                val activeCoupons = coupons.filter { coupon ->
                    try {
                        val expiry = OffsetDateTime.parse(coupon.valid_to, DateTimeFormatter.ISO_OFFSET_DATE_TIME)
                        val isActive = expiry.isAfter(now)
                        Log.d("FetchCoupons", "Coupon ${coupon.code} isActive: $isActive")
                        isActive
                    } catch (e: Exception) {
                        Log.e("FetchCoupons", "Error parsing date for ${coupon.code}: ${e.localizedMessage}")
                        true
                    }
                }

                val expiredCoupons = coupons.filter { coupon ->
                    try {
                        val expiry = OffsetDateTime.parse(coupon.valid_to, DateTimeFormatter.ISO_OFFSET_DATE_TIME)
                        val isExpired = expiry.isBefore(now)
                        Log.d("FetchCoupons", "Coupon ${coupon.code} isExpired: $isExpired")
                        isExpired
                    } catch (e: Exception) {
                        Log.e("FetchCoupons", "Error parsing date for ${coupon.code}: ${e.localizedMessage}")
                        false
                    }
                }

                Log.d("FetchCoupons", "Active coupons count: ${activeCoupons.size}")
                Log.d("FetchCoupons", "Expired coupons count: ${expiredCoupons.size}")

                // Update adapters on Main thread
                withContext(Dispatchers.Main) {
                    activeCouponAdapter.updateData(activeCoupons)
                    expireCouponAdapter.updateData(expiredCoupons)
                }

            } catch (e: Exception) {
                Log.e("FetchCoupons", "Exception: ${e.localizedMessage}", e)
                withContext(Dispatchers.Main) {
                    Toast.makeText(requireContext(), "Error fetching coupons: ${e.localizedMessage}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}

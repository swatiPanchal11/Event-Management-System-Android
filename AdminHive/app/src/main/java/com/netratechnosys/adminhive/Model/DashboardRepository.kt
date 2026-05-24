package com.netratechnosys.adminhive.Model

import android.util.Log
import com.netratechnosys.eventhive.Database.SupabaseHolder
import io.github.jan.supabase.postgrest.postgrest
import java.time.LocalDate
import java.time.OffsetDateTime

object DashboardRepository {

    private const val TAG = "DashboardRepo"

    // ------------------- TOTALS -------------------

    suspend fun getTotalBookingsCount(): Int =
        SupabaseHolder.client.postgrest
            .rpc("get_total_bookings")
            .decodeAs<Int>()

    suspend fun getTotalUsersCount(): Int =
        SupabaseHolder.client.postgrest
            .rpc("get_total_users")
            .decodeAs<Int>()

    suspend fun getTotalRevenue(): Float =
        SupabaseHolder.client.postgrest
            .rpc("get_total_revenue")
            .decodeAs<Double>()
            .toFloat()

    // ------------------- FILTERED DATA -------------------

    private val bookingsView = SupabaseHolder.client.postgrest["bookings_with_event"]

    // Helper function to check if booking is within date range
    private fun Booking.isWithinDateRange(startDate: String?, endDate: String?): Boolean {
        if (startDate.isNullOrEmpty() || endDate.isNullOrEmpty()) return true

        return try {
            val bookingDate = OffsetDateTime.parse(this.booking_timestamp).toLocalDate()
            val start = LocalDate.parse(startDate)
            val end = LocalDate.parse(endDate)

            val result = !bookingDate.isBefore(start) && !bookingDate.isAfter(end)
            Log.d(TAG, "Booking ${this.booking_timestamp}: withinDate=$result")
            result
        } catch (e: Exception) {
            Log.e(TAG, "Failed to parse booking timestamp: ${this.booking_timestamp}", e)
            false
        }
    }

    // Get filtered bookings count
    suspend fun getBookingsCountFiltered(
        startDate: String?,
        endDate: String?,
        eventType: String?
    ): Int {
        val bookings = bookingsView.select().decodeList<Booking>()
        Log.d(TAG, "Total bookings fetched: ${bookings.size}")

        val filtered = bookings.filter { booking ->
            val withinDate = booking.isWithinDateRange(startDate, endDate)
            val matchesEvent = eventType?.let { booking.event_type == it } ?: true
            Log.d(TAG, "Booking ${booking.booking_timestamp}: matchesEvent=$matchesEvent")
            withinDate && matchesEvent
        }

        Log.d(TAG, "Filtered bookings count: ${filtered.size}")
        return filtered.size
    }

    // Get filtered unique users count
    suspend fun getUsersCountFiltered(
        startDate: String?,
        endDate: String?,
        eventType: String?
    ): Int {
        val bookings = bookingsView.select().decodeList<Booking>()
        val filtered = bookings.filter { booking ->
            val withinDate = booking.isWithinDateRange(startDate, endDate)
            val matchesEvent = eventType?.let { booking.event_type == it } ?: true
            withinDate && matchesEvent
        }

        val uniqueUsers = filtered.map { it.user_id }.distinct()
        Log.d(TAG, "Filtered unique users count: ${uniqueUsers.size}")
        return uniqueUsers.size
    }

    // Get filtered revenue
    suspend fun getRevenueFiltered(
        startDate: String?,
        endDate: String?,
        eventType: String?
    ): Float {
        val bookings = bookingsView.select().decodeList<Booking>()
        val filtered = bookings.filter { booking ->
            val withinDate = booking.isWithinDateRange(startDate, endDate)
            val matchesEvent = eventType?.let { booking.event_type == it } ?: true
            withinDate && matchesEvent
        }

        val revenue = filtered.sumOf { it.booking_details?.total_amount ?: 0.0 }.toFloat()
        Log.d(TAG, "Filtered revenue: $revenue")
        return revenue
    }
}

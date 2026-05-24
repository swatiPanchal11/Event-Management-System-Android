package com.netratechnosys.adminhive.Model

import kotlinx.serialization.Serializable

@Serializable
data class BookingRealtime(
    val id: String,
    val user_id: String,
    val event_id: Int,
    val booking_timestamp: String,
    val booking_type: String? = null,

    val booking_details: BookingDetailsFlexible? = null, // ✅ crash proof

    val created_at: String? = null,
    val updated_at: String? = null
)

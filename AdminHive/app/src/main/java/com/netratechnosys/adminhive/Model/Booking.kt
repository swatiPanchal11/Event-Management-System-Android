package com.netratechnosys.adminhive.Model

import kotlinx.serialization.Serializable

@Serializable
data class Booking(
    val id: String,
    val user_id: String,
    val event_id: Int,
    val booking_timestamp: String,
    val booking_type: String,
    val booking_details: BookingDetails?,
    val transaction: Transaction?,
    val transaction_details: TransactionDetails?,
    val created_at: String?,
    val updated_at: String?,
    val event_type: String? = null // ⭐ DEFAULT VALUE
)

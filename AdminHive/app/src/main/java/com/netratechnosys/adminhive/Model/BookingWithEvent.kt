package com.netratechnosys.adminhive.Model

import kotlinx.serialization.Serializable

@Serializable
data class BookingWithEvent(
    val id: String,
    val user_id: String,
    val event_id: Int,
    val booking_timestamp: String,
    val booking_type: String,
    val event_type: String
)

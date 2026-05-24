package com.netratechnosys.eventhive.Model

import kotlinx.serialization.Serializable

@Serializable
data class BookingDetails(
    val discount: Discount? = null,
    val ticket_count: Int
)
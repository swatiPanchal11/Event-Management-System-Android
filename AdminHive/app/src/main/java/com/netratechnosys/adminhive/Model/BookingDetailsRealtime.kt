package com.netratechnosys.adminhive.Model

import kotlinx.serialization.Serializable

@Serializable
data class BookingDetailsRealtime(
    val ticket_type: String,
    val ticket_count: Int,
    val discount: DiscountRealtime? = null
)


package com.netratechnosys.adminhive.Model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class BookingDetails(
    @SerialName("total_amount")
    val total_amount: Double? = 0.0,

    @SerialName("ticket_count")
    val ticket_count: Int? = 0,

    @SerialName("price_per_ticket")
    val price_per_ticket: Double? = 0.0,

    @SerialName("discount")
    val discount: Discount? = null
)

package com.netratechnosys.eventhive.Model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class BookingWithEvent(
    val event_id: Int,
    @SerialName("add_event") val event: TicketEvent
)

package com.netratechnosys.eventhive.Model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable

@Serializable
@Parcelize
data class SelectedTicket(
    val title: String,       // Event name
    val ticketType: String,  // "EarlyBird", "General", "VIP"
    val count: Int,          // Number of tickets selected
    val pricePerTicket: Double
) : Parcelable {
    val totalPrice: Double
        get() = count * pricePerTicket
}

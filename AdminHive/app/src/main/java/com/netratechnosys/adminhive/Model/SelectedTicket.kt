package com.netratechnosys.adminhive.Model

import kotlinx.serialization.Serializable

@Serializable
data class SelectedTicket(
    val title: String,        // Ticket name (or booking_type from table)
    val ticketType: String,   // Booking type (EarlyBird, etc.)
    val count: Int,           // Number of tickets
    val totalPrice: Double    // Total price
)

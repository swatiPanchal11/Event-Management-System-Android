package com.netratechnosys.eventhive.Model

data class Tickets(
    val eventId: Int,
    val title: String,
    val date: String,
    val time: String,
    val imageUrl: String? = null
)

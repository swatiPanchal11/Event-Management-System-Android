package com.netratechnosys.adminhive.Model

import kotlinx.serialization.Serializable

@Serializable
data class BookedUser(
    val userId: String,
    val name: String,
    val email: String,
    val profileImageUrl: String? = null, // optional default
    val tickets: List<SelectedTicket>
)

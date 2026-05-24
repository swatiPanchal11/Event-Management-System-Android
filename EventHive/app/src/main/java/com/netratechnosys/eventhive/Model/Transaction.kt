package com.netratechnosys.eventhive.Model

import kotlinx.serialization.Serializable

@Serializable
data class Transaction(
    val status: String,
    val order_id: String
)

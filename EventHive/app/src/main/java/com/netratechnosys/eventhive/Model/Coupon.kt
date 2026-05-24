package com.netratechnosys.eventhive.Model

import kotlinx.serialization.Serializable

@Serializable
data class Coupon(
    val discount: String,   // ✅ MUST be String
    val description: String
)

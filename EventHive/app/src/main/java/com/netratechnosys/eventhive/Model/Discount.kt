package com.netratechnosys.eventhive.Model

import kotlinx.serialization.Serializable

@Serializable
data class Discount(
    val coupon_code: String? = null,
    val total_amount: Double? = null
)
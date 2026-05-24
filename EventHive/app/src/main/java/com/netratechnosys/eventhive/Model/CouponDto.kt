package com.netratechnosys.eventhive.Model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class CouponDto(
    val id: String,
    val code: String,
    val discount_amount: Double,
    val discount_type: String, // fixed | percentage
    val valid_from: String?,
    val valid_to: String?
)

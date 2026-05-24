package com.netratechnosys.adminhive.Model

import kotlinx.serialization.Serializable

@Serializable
data class DiscountRealtime(
    val coupon_code: String? = null,
    val total_amount: Double? = null
)
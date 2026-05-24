package com.netratechnosys.adminhive.Model

import kotlinx.serialization.Serializable

@Serializable
data class Discount(
    val total_amount: Double = 0.0
)
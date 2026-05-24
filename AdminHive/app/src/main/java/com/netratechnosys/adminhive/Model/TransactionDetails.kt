package com.netratechnosys.adminhive.Model

import kotlinx.serialization.Serializable

@Serializable
data class TransactionDetails(
    val bank: String? = null,
    val method: String? = null,
    val status: String? = null,
    val wallet: String? = null,   // ✅ default null
    val paid_at: String? = null,
    val signature: String? = null,
    val payment_id: String? = null
)

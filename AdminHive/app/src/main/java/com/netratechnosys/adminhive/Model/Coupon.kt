package com.netratechnosys.adminhive.Model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable

@Parcelize
@Serializable
data class Coupon(
    val id: String? = null,
    val code: String,
    val discount_amount: Double,
    val discount_type: String,
    val valid_from: String,
    val valid_to: String,
    val max_usage_per_user: Int? = null,
    val max_total_usage: Int? = null
): Parcelable
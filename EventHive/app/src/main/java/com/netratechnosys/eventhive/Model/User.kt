package com.netratechnosys.eventhive.Model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable

@Serializable
@Parcelize
data class User(
    val id: String? = null,
    val fname: String? = null,
    val lname: String? = null,
    val email: String? = null,
    val password: String? = null,
    val dob: String? = null,
    val profile_url: String? = null,   // ✅ add this
) : Parcelable

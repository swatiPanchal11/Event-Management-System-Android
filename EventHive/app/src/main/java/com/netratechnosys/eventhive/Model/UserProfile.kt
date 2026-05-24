package com.netratechnosys.eventhive.Model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable

@Serializable
@Parcelize
data class UserProfile(
    val id: String? = null,           // <-- Add this
    val fname: String? = null,
    val lname: String? = null,
    val email: String,
    val password: String?= null,
    val dob: String? = null,
    val profile_url: String? = null  // nullable!

) : Parcelable

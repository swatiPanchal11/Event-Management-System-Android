package com.netratechnosys.adminhive.Model

import kotlinx.serialization.Serializable

@Serializable
data class UserResponse(
    val id: String,
    val fname: String,
    val lname: String,
    val profile_url: String? = null
)

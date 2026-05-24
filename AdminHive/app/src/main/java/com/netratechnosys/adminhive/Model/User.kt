package com.netratechnosys.adminhive.Model

import kotlinx.serialization.Serializable

@Serializable
data class User(
    val id : String,
    val fname: String? = null,
    val lname: String? = null,
    val email: String,
    val password: String?=null,
    val dob: String? = null,
    val is_admin: Boolean? = false
)

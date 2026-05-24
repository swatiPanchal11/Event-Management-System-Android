package com.netratechnosys.eventhive.Model

import kotlinx.serialization.Serializable

@Serializable
data class CreateUser(
    val fname: String,
    val lname: String,
    val email: String,
    val password: String,
    val dob: String?,

)

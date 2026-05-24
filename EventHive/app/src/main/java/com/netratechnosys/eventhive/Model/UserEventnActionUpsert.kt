package com.netratechnosys.eventhive.Model

import kotlinx.serialization.Serializable

@Serializable
data class UserEventActionUpsert(
    val user_id: String,
    val event_id: Int,
    val is_save: Boolean? = null,
    val is_like: Boolean? = null,
    val rating: Float? = null
)

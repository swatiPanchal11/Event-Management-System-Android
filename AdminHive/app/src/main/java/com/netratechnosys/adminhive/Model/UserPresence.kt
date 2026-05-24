package com.netratechnosys.adminhive.Model

import kotlinx.serialization.Serializable

@Serializable
data class UserPresence(
    val id: String,
    val is_online: Boolean? = null,
    val is_typing: Boolean? = null,
    val last_seen: String? = null,
    val last_active_at: String? = null
)

package com.netratechnosys.eventhive.Model

import kotlinx.serialization.Serializable

@Serializable
data class UserPresence(
    val id: String?= null,
    val is_typing: Boolean? = false,
    val is_online: Boolean? = false,
    val last_active_at: String? = null,
    val last_seen: String? = null
)


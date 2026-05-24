package com.netratechnosys.eventhive.Model

import kotlinx.serialization.Serializable

@Serializable
data class UserPresenceUpdate(
    val last_active_at: String? = null,
    val is_online: Boolean?=true,
    val is_typing: Boolean? = null,
    val last_seen: String? = null
)

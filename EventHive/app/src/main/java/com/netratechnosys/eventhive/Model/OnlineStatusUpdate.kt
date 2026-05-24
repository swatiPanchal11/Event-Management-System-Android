package com.netratechnosys.eventhive.Model

import kotlinx.serialization.Serializable

@Serializable
data class OnlineStatusUpdate(
    val is_online: Boolean,
    val last_seen: String
)

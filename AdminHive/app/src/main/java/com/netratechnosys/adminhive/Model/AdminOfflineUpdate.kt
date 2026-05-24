package com.netratechnosys.adminhive.Model

import kotlinx.serialization.Serializable

@Serializable
data class AdminOfflineUpdate(
    val is_online: Boolean = false,
    val is_typing: Boolean = false,
    val last_seen: String
)

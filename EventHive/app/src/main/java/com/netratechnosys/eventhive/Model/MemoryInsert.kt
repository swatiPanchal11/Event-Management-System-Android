package com.netratechnosys.eventhive.Model

import kotlinx.serialization.Serializable

@Serializable
data class MemoryInsert(
    val user_id: String,
    val title: String,
    val image_url: String
)

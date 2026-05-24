package com.netratechnosys.eventhive.Model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MemoryModel(
    val id: String,

    @SerialName("user_id")
    val userId: String,

    val title: String = "",

    @SerialName("image_url")
    val imageUrl: String,

    @SerialName("created_at")
    val createdAt: String
)

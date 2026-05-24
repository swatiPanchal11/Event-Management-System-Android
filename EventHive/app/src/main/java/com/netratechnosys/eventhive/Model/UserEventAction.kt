package com.netratechnosys.eventhive.Model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@Parcelize
data class UserEventAction(
    val id: String? = null,                // UUID as String
    @SerialName("user_id")
    val userId: String,                    // UUID as String
    @SerialName("event_id")
    val eventId: Int,
    @SerialName("is_like")
    val isLike: Boolean? = false,
    @SerialName("is_save")
    val isSave: Boolean? = false,
    val rating: Float? = null,
    @SerialName("created_at")
    val createdAt: String? = null,         // OffsetDateTime as ISO String
    @SerialName("updated_at")
    val updatedAt: String? = null          // OffsetDateTime as ISO String
) : Parcelable

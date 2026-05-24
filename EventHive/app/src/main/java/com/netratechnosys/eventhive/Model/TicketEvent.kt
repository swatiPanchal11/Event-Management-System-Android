package com.netratechnosys.eventhive.Model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Parcelize
@Serializable
data class TicketEvent(
    val id: Int? = null,
    val name: String,
    val start_date_time: String,
    val end_date_time: String,
    val images: List<String> = emptyList()
) : Parcelable

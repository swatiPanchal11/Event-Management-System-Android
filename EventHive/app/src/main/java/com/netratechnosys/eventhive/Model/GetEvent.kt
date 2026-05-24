package com.netratechnosys.eventhive.Model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize
import kotlinx.serialization.Serializable

@Parcelize
@Serializable
data class GetEvent(
    val id: Int? = null,
    val name: String,
    val description: String,
    val price: Double,
    val start_date_time: String,      // "yyyy-MM-dd"
    val end_date_time: String,
    val location: String,
    val organizer_name: String,
    val event_type: String,
    val images: List<String>,   // list of image URLs (not Uri)
    var is_save: Boolean = false,
    var is_like: Boolean = false,
    var rating: Float? = null,
) : Parcelable

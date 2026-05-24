package com.netratechnosys.adminhive.Model

import kotlinx.serialization.Serializable

@Serializable
data class Event(
    val id: Int? = null,
    val name: String,
    val description: String,
    val price: Double,
    val start_date_time: String,
    val end_date_time: String,
    val location: String,
    val organizer_name: String,
    val event_type: String,
    val images: List<String>,
    var is_save: Boolean? = false,  // nullable to match JSON
    var is_like: Boolean? = false,  // nullable to match JSON
    var rating: Float? = null       // already nullable
)

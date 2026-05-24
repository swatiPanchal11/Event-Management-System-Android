package com.netratechnosys.eventhive.Model

data class HighlightItem(
    val image: Int,
    val title: String,
    val location: String,
    val rating: Float,    // e.g., 4.8
    val likes: Int ,    // e.g., 120 likes
    var isLiked: Boolean = false
)

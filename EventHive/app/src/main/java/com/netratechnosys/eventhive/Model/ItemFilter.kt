package com.netratechnosys.eventhive.Model

data class ItemFilter(
    val image: Int?,   // make it nullable
    val name: String,
    var isSelected: Boolean = false // track selection
)

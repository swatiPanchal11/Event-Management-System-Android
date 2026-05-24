package com.netratechnosys.eventhive.Model

import android.os.Parcelable
import kotlinx.parcelize.Parcelize

@Parcelize
data class Notification(
    val id: String? = null,           // <-- Add this
    val title: String,
    val message: String,
    val imageUrl: String? = null // optional image
): Parcelable

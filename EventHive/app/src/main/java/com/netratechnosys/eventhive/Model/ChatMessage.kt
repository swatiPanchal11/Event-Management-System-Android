package com.netratechnosys.eventhive.Model

import java.util.UUID

// Only text and image messages now
enum class MessageType {
    TEXT, IMAGE
}

data class ChatMessage(
    val id: UUID,
    val senderId: UUID,
    val messageText: String? = null,
    val messageImage: String? = null,
    val messageType: MessageType = MessageType.TEXT,
    val createdAt: String,
    val isRead: Boolean = false
)

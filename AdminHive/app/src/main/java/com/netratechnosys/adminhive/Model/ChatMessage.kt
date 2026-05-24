package com.netratechnosys.adminhive.Model

import java.util.UUID

enum class MessageType { TEXT, IMAGE }

data class ChatMessage(
    val id: UUID,
    val senderId: UUID,
    val messageText: String? = null,
    val messageImage: String? = null,
    val messageType: MessageType = MessageType.TEXT,
    val createdAt: String,
    val isRead: Boolean = false
)

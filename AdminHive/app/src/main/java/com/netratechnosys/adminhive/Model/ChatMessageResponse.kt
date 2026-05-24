package com.netratechnosys.adminhive.Model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class ChatMessageResponse(
    val id: String,
    val sender_id: String,
    val receiver_id: String,
    val message_text: String? = null,
    val message_image: String? = null,
    val message_type: String = "TEXT",
    val created_at: String,
    val is_read: Boolean = false
)

fun ChatMessageResponse.toChatMessage(): ChatMessage {
    return ChatMessage(
        id = UUID.fromString(id),
        senderId = UUID.fromString(sender_id),
        messageText = message_text,
        messageImage = message_image,
        messageType = if (message_type.equals("IMAGE", true)) MessageType.IMAGE else MessageType.TEXT,
        createdAt = created_at,
        isRead = is_read
    )
}

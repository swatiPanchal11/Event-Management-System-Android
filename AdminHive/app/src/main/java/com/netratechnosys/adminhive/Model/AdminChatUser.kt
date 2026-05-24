package com.netratechnosys.adminhive.Model

import java.util.UUID

data class AdminChatUser(
    val userId: UUID,
    val name: String,
    val profileUrl: String?,
    val lastMessage: String?,
    val lastMessageTime: String
)

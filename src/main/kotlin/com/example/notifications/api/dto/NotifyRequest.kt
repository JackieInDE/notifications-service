package com.example.notifications.api.dto

import java.util.UUID

data class NotifyRequest(
    val userId: UUID,
    val notificationType: String,
    val message: String
)

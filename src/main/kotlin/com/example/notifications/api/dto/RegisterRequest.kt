package com.example.notifications.api.dto

import java.util.UUID

data class RegisterRequest(
    val id: UUID,
    val notifications: List<String>
)

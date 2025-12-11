package com.example.notifications.domain

import jakarta.persistence.*
import java.util.UUID

@Entity
@Table(name = "user_notifications")
data class UserNotification(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "user_id", nullable = false)
    val userId: UUID,

    @Column(name = "notification_type", nullable = false)
    val notificationType: String
)

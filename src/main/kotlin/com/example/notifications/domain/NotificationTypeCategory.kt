package com.example.notifications.domain

import jakarta.persistence.*

@Entity
@Table(name = "notification_type_category")
data class NotificationTypeCategory(

    @Id
    @Column(name = "notification_type", nullable = false, unique = true)
    val notificationType: String,

    @Enumerated(EnumType.STRING)
    @Column(name = "category_code", nullable = false)
    val category: NotificationCategory
)

package com.example.notifications.domain

import jakarta.persistence.*
import java.util.UUID

@Entity
@Table(
    name = "user_category_subscription",
    uniqueConstraints = [UniqueConstraint(name = "uq_user_category", columnNames = ["user_id", "category_code"])]
)
data class UserCategorySubscription(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @Column(name = "user_id", nullable = false)
    val userId: UUID,

    @Enumerated(EnumType.STRING)
    @Column(name = "category_code", nullable = false)
    val category: NotificationCategory
)

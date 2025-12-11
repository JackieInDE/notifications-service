package com.example.notifications.repository

import com.example.notifications.domain.NotificationCategory
import com.example.notifications.domain.UserCategorySubscription
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface UserCategorySubscriptionRepository : JpaRepository<UserCategorySubscription, Long> {

    fun existsByUserIdAndCategory(userId: UUID, category: NotificationCategory): Boolean

    fun findByUserIdIn(userIds: Collection<UUID>): List<UserCategorySubscription>

    fun findByUserIdAndCategoryIn(userId: UUID, categories: Collection<NotificationCategory>): Collection<UserCategorySubscription>
}

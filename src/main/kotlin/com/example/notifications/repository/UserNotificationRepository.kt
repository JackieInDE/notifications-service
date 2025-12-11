package com.example.notifications.repository

import com.example.notifications.domain.UserNotification
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import java.util.UUID

interface UserNotificationRepository : JpaRepository<UserNotification, Long> {

    fun existsByUserIdAndNotificationType(userId: UUID, notificationType: String): Boolean

    fun findByUserIdAndNotificationTypeIn(userId: UUID, types: Collection<String>): Collection<UserNotification>

    fun findByUserIdIn(userIds: Collection<UUID>): List<UserNotification>

    // Initial load for keyset pagination
    @Query("SELECT DISTINCT u.userId FROM UserNotification u ORDER BY u.userId ASC")
    fun findDistinctUserIds(pageable: Pageable): List<UUID>

    // Cursor-based pagination (Seek Method) for performance stability
    @Query("SELECT DISTINCT u.userId FROM UserNotification u WHERE u.userId > :lastId ORDER BY u.userId ASC")
    fun findDistinctUserIdsAfter(lastId: UUID, pageable: Pageable): List<UUID>

}

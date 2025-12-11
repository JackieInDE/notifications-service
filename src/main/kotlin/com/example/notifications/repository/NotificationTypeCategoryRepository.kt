package com.example.notifications.repository

import com.example.notifications.domain.NotificationTypeCategory
import org.springframework.cache.annotation.Cacheable
import org.springframework.data.jpa.repository.JpaRepository


interface NotificationTypeCategoryRepository : JpaRepository<NotificationTypeCategory, String> {

    fun findByNotificationTypeIn(distinctTypes: Collection<String>): Collection<NotificationTypeCategory>

    @Cacheable("notificationTypeMappings", unless = "#result == null")
    fun findByNotificationType(notificationType: String): NotificationTypeCategory?
}


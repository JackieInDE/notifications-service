package com.example.notifications.service

import com.example.notifications.api.dto.NotifyRequest
import com.example.notifications.repository.NotificationTypeCategoryRepository
import com.example.notifications.repository.UserCategorySubscriptionRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class NotificationService(
    private val notificationTypeCategoryRepository: NotificationTypeCategoryRepository,
    private val userCategorySubscriptionRepository: UserCategorySubscriptionRepository
) {

    private val log = LoggerFactory.getLogger(NotificationService::class.java)

    @Transactional(readOnly = true)
    fun notify(request: NotifyRequest): Boolean {

        val mapping = notificationTypeCategoryRepository.findByNotificationType(request.notificationType)
        if (mapping == null) {
            log.warn("Unknown notification type {}", request.notificationType)
            return false
        }

        val categorySubscribed = userCategorySubscriptionRepository.existsByUserIdAndCategory(
            request.userId,
            mapping.category
        )
        if (categorySubscribed) {
            log.info(
                "Sending notification '{}' of type {} to user {} (category {})",
                request.message,
                request.notificationType,
                request.userId,
                mapping.category
            )

            // In a real system, publish to Kafka or send to push provider here.
            return true
        } else {

            // It's possible that the user's data hasn't been fully processed.
            // We need to follow the original notification logic here to ensure the normal operation of the business.

            return false
        }

    }

}

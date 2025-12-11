package com.example.notifications.service

import com.example.notifications.api.dto.RegisterRequest
import com.example.notifications.domain.UserCategorySubscription
import com.example.notifications.domain.UserNotification
import com.example.notifications.repository.NotificationTypeCategoryRepository
import com.example.notifications.repository.UserCategorySubscriptionRepository
import com.example.notifications.repository.UserNotificationRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class RegistrationService(
    private val notificationTypeCategoryRepository: NotificationTypeCategoryRepository,
    private val userCategorySubscriptionRepository: UserCategorySubscriptionRepository,
    private val userNotificationRepository: UserNotificationRepository
) {

    private val log = LoggerFactory.getLogger(RegistrationService::class.java)

    @Transactional
    fun register(request: RegisterRequest) {
        val userId = request.id


        val distinctTypes = request.notifications.distinct()
        if (distinctTypes.isEmpty()) return


        val typeMappings = notificationTypeCategoryRepository.findByNotificationTypeIn(distinctTypes)
            .associateBy { it.notificationType }


        val targetCategories = distinctTypes.mapNotNull { type ->
            val mapping = typeMappings[type]
            if (mapping == null) log.warn("Unknown type: $type")
            mapping?.category
        }.distinct()

        // Compatible with legacy logic: Write user_notifications by type
        var legacyAddedCount = 0
        val existingLegacyTypes = userNotificationRepository.findByUserIdAndNotificationTypeIn(userId, distinctTypes)
            .map { it.notificationType }
            .toSet()

        val newLegacyNotifications = distinctTypes
            .filter { it !in existingLegacyTypes }
            .map { type -> UserNotification(userId = userId, notificationType = type) }

        if (newLegacyNotifications.isNotEmpty()) {
            userNotificationRepository.saveAll(newLegacyNotifications)
            legacyAddedCount = newLegacyNotifications.size
        }


        var categoryAddedCount = 0
        if (targetCategories.isNotEmpty()) {

            val existingCategories =
                userCategorySubscriptionRepository.findByUserIdAndCategoryIn(userId, targetCategories)
                    .map { it.category }
                    .toSet()

            val newCategorySubscriptions = targetCategories
                .filter { it !in existingCategories }
                .map { category -> UserCategorySubscription(userId = userId, category = category) }

            if (newCategorySubscriptions.isNotEmpty()) {
                userCategorySubscriptionRepository.saveAll(newCategorySubscriptions)
                categoryAddedCount = newCategorySubscriptions.size
            }
        }

        log.info(
            "Registered user {}: added {} types, added {} categories",
            userId, legacyAddedCount, categoryAddedCount
        )
    }
}
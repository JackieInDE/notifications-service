package com.example.notifications.config

import com.example.notifications.domain.UserCategorySubscription
import com.example.notifications.repository.NotificationTypeCategoryRepository
import com.example.notifications.repository.UserCategorySubscriptionRepository
import com.example.notifications.repository.UserNotificationRepository
import org.slf4j.LoggerFactory
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Component
import java.util.*

@Component
@ConditionalOnProperty(name = ["app.backfill.enabled"], havingValue = "true")
class UserCategoryBackfillRunner(
    private val userNotificationRepository: UserNotificationRepository,
    private val notificationTypeCategoryRepository: NotificationTypeCategoryRepository,
    private val userCategorySubscriptionRepository: UserCategorySubscriptionRepository
) : ApplicationRunner {

    private val log = LoggerFactory.getLogger(UserCategoryBackfillRunner::class.java)

    override fun run(args: ApplicationArguments?) {
        log.info("Starting user-category backfill (notification-driven)...")

        val typeMap = notificationTypeCategoryRepository.findAll()
            .associateBy { it.notificationType }

        val pageSize = 1000
        var totalProcessedUsers = 0
        var lastSeenUserId: UUID? = null

        while (true) {
            // Optimization: Fetch distinct user IDs directly from notifications using Keyset Pagination (WHERE id > lastId).
            // This avoids deep pagination performance issues and skipping inactive users.
            val userIdsPage = if (lastSeenUserId == null) {
                userNotificationRepository.findDistinctUserIds(PageRequest.of(0, pageSize))
            } else {
                userNotificationRepository.findDistinctUserIdsAfter(lastSeenUserId, PageRequest.of(0, pageSize))
            }

            if (userIdsPage.isEmpty()) break

            val userIds = userIdsPage
            lastSeenUserId = userIds.last()

            // Batch fetch related data
            val notificationsByUser = userNotificationRepository.findByUserIdIn(userIds)
                .groupBy { it.userId }

            val existingSubsByUser = userCategorySubscriptionRepository.findByUserIdIn(userIds)
                .groupBy { it.userId }

            val newSubscriptions = mutableListOf<UserCategorySubscription>()

            userIds.forEach { userId ->
                val notifications = notificationsByUser[userId].orEmpty()
                if (notifications.isEmpty()) return@forEach

                val requiredCategories = notifications
                    .mapNotNull { notif -> typeMap[notif.notificationType]?.category }
                    .distinct()

                val existingCategories = existingSubsByUser[userId]
                    ?.map { it.category }
                    ?.toSet()
                    ?: emptySet()

                val categoriesToAdd = requiredCategories.filter { it !in existingCategories }

                categoriesToAdd.forEach { category ->
                    newSubscriptions.add(
                        UserCategorySubscription(userId = userId, category = category)
                    )
                }
            }

            if (newSubscriptions.isNotEmpty()) {
                userCategorySubscriptionRepository.saveAll(newSubscriptions)
                log.debug("Saved {} new subscriptions in this batch.", newSubscriptions.size)
            }

            totalProcessedUsers += userIds.size
            log.info("Processed {} users so far... Last UUID: {}", totalProcessedUsers, lastSeenUserId)
        }

        log.info("Backfill completed. Total active users processed: {}", totalProcessedUsers)
    }
}

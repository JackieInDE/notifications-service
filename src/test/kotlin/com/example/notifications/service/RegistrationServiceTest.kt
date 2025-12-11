package com.example.notifications.service

import com.example.notifications.api.dto.RegisterRequest
import com.example.notifications.domain.NotificationCategory
import com.example.notifications.domain.NotificationTypeCategory
import com.example.notifications.domain.UserCategorySubscription
import com.example.notifications.domain.UserNotification
import com.example.notifications.repository.NotificationTypeCategoryRepository
import com.example.notifications.repository.UserCategorySubscriptionRepository
import com.example.notifications.repository.UserNotificationRepository
import io.mockk.*
import io.mockk.impl.annotations.InjectMockKs
import io.mockk.impl.annotations.MockK
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.*

class RegistrationServiceTest {

    @MockK(relaxed = true)
    lateinit var notificationTypeCategoryRepository: NotificationTypeCategoryRepository
    @MockK(relaxed = true)
    lateinit var userCategorySubscriptionRepository: UserCategorySubscriptionRepository
    @MockK(relaxed = true)
    lateinit var userNotificationRepository: UserNotificationRepository

    @InjectMockKs
    lateinit var service: RegistrationService

    @BeforeEach
    fun setUp() = MockKAnnotations.init(this)

    @Test
    fun `register should save both legacy types and new category subscriptions`() {
        val userId = UUID.randomUUID()
        val type1 = "type1"
        val categoryA = NotificationCategory.A

        // 1. Mock Mappings
        every { notificationTypeCategoryRepository.findByNotificationTypeIn(listOf(type1)) } returns listOf(
            NotificationTypeCategory(notificationType = type1, category = categoryA)
        )

        // 2. Mock Legacy Check (Type1 does not exist)
        every { userNotificationRepository.findByUserIdAndNotificationTypeIn(userId, listOf(type1)) } returns emptyList()

        // 3. Mock Category Check (Category A does not exist)
        // Note: The service maps Enum to String (.name) for the query
        every { userCategorySubscriptionRepository.findByUserIdAndCategoryIn(userId, listOf(categoryA)) } returns emptyList()

        // When
        service.register(RegisterRequest(userId, listOf(type1)))

        // Then
        // Verify Legacy Save
        verify(exactly = 1) {
            userNotificationRepository.saveAll(match<List<UserNotification>> {
                it.size == 1 && it[0].notificationType == type1
            })
        }

        // Verify Category Save
        verify(exactly = 1) {
            userCategorySubscriptionRepository.saveAll(match<List<UserCategorySubscription>> {
                it.size == 1 && it[0].category == categoryA
            })
        }
    }

    @Test
    fun `register should handle duplicates (idempotency)`() {
        val userId = UUID.randomUUID()
        val type1 = "type1"
        val categoryA = NotificationCategory.A

        every { notificationTypeCategoryRepository.findByNotificationTypeIn(any()) } returns listOf(
            NotificationTypeCategory(notificationType = type1, category = categoryA)
        )

        // Legacy exists
        every { userNotificationRepository.findByUserIdAndNotificationTypeIn(any(), any()) } returns listOf(
            UserNotification(userId = userId, notificationType = type1)
        )

        // Category exists
        every { userCategorySubscriptionRepository.findByUserIdAndCategoryIn(any(), any()) } returns listOf(
            UserCategorySubscription(userId = userId, category = categoryA)
        )

        service.register(RegisterRequest(userId, listOf(type1)))

        // Verify NO saves occurred
        verify(exactly = 0) { userNotificationRepository.saveAll(any<List<UserNotification>>()) }
        verify(exactly = 0) { userCategorySubscriptionRepository.saveAll(any<List<UserCategorySubscription>>()) }
    }
}
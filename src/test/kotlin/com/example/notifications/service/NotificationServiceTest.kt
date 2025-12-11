package com.example.notifications.service

import com.example.notifications.api.dto.NotifyRequest
import com.example.notifications.domain.NotificationCategory
import com.example.notifications.domain.NotificationTypeCategory
import com.example.notifications.repository.NotificationTypeCategoryRepository
import com.example.notifications.repository.UserCategorySubscriptionRepository
import io.mockk.*
import io.mockk.impl.annotations.InjectMockKs
import io.mockk.impl.annotations.MockK
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.*

class NotificationServiceTest {

    @MockK
    lateinit var notificationTypeCategoryRepository: NotificationTypeCategoryRepository
    @MockK
    lateinit var userCategorySubscriptionRepository: UserCategorySubscriptionRepository

    @InjectMockKs
    lateinit var service: NotificationService

    @BeforeEach
    fun setUp() = MockKAnnotations.init(this)

    @Test
    fun `notify returns true when user is subscribed to category`() {
        val userId = UUID.randomUUID()
        val type = "type1"
        val category = NotificationCategory.A

        every { notificationTypeCategoryRepository.findByNotificationType(type) } returns
                NotificationTypeCategory(notificationType = type, category = category)

        every { userCategorySubscriptionRepository.existsByUserIdAndCategory(userId, category) } returns true

        val result = service.notify(NotifyRequest(userId, type, "msg"))

        assertTrue(result)
    }

    @Test
    fun `notify returns false when user is NOT subscribed to category (Legacy Fallback Missing)`() {
        val userId = UUID.randomUUID()
        val type = "type1"
        val category = NotificationCategory.A

        every { notificationTypeCategoryRepository.findByNotificationType(type) } returns
                NotificationTypeCategory(notificationType = type, category = category)

        // User NOT subscribed to new category
        every { userCategorySubscriptionRepository.existsByUserIdAndCategory(userId, category) } returns false

        // CODE REVIEW NOTE: The current implementation returns false here without checking legacy tables.
        // This test confirms that behavior.
        val result = service.notify(NotifyRequest(userId, type, "msg"))

        assertFalse(result)
    }

    @Test
    fun `notify returns false when type is unknown`() {
        every { notificationTypeCategoryRepository.findByNotificationType("unknown") } returns null
        val result = service.notify(NotifyRequest(UUID.randomUUID(), "unknown", "msg"))
        assertFalse(result)
    }
}
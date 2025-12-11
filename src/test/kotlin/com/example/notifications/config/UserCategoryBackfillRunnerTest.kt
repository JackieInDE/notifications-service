package com.example.notifications.config

import com.example.notifications.domain.NotificationCategory
import com.example.notifications.domain.NotificationTypeCategory
import com.example.notifications.domain.UserCategorySubscription
import com.example.notifications.domain.UserNotification
import com.example.notifications.repository.NotificationTypeCategoryRepository
import com.example.notifications.repository.UserCategorySubscriptionRepository
import com.example.notifications.repository.UserNotificationRepository
import io.mockk.MockKAnnotations
import io.mockk.every
import io.mockk.impl.annotations.InjectMockKs
import io.mockk.impl.annotations.MockK
import io.mockk.slot
import io.mockk.verify
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.*

class UserCategoryBackfillRunnerTest {

    @MockK
    lateinit var userNotificationRepository: UserNotificationRepository

    @MockK
    lateinit var notificationTypeCategoryRepository: NotificationTypeCategoryRepository

    @MockK
    lateinit var userCategorySubscriptionRepository: UserCategorySubscriptionRepository

    @InjectMockKs
    lateinit var runner: UserCategoryBackfillRunner

    @BeforeEach
    fun setUp() = MockKAnnotations.init(this)

    @Test
    fun `run should process users and backfill missing categories`() {
        // Given
        val userId = UUID.randomUUID()
        val type1 = "type1"
        val categoryA = NotificationCategory.A // Assuming Enum

        // 1. Mock Configuration
        every { notificationTypeCategoryRepository.findAll() } returns listOf(
            NotificationTypeCategory(notificationType = type1, category = categoryA)
        )

        // 2. Mock Pagination (Page 0 returns userId, Next call returns empty)
        every { userNotificationRepository.findDistinctUserIds(any()) } returns listOf(userId)
        every { userNotificationRepository.findDistinctUserIdsAfter(userId, any()) } returns emptyList()

        // 3. Mock Fetching Data
        every { userNotificationRepository.findByUserIdIn(listOf(userId)) } returns listOf(
            UserNotification(userId = userId, notificationType = type1)
        )
        // User has NO existing subscriptions
        every { userCategorySubscriptionRepository.findByUserIdIn(listOf(userId)) } returns emptyList()

        // 4. Mock Save
        val slot = slot<List<UserCategorySubscription>>()
        every { userCategorySubscriptionRepository.saveAll(capture(slot)) } returns emptyList()

        // When
        runner.run(null)

        // Then
        verify(exactly = 1) { userCategorySubscriptionRepository.saveAll(any<List<UserCategorySubscription>>()) }
        assert(slot.captured.size == 1)
        assert(slot.captured[0].userId == userId)
        assert(slot.captured[0].category == categoryA)
    }

    @Test
    fun `run should skip existing categories`() {
        // Given
        val userId = UUID.randomUUID()
        val type1 = "type1"
        val categoryA = NotificationCategory.A

        every { notificationTypeCategoryRepository.findAll() } returns listOf(
            NotificationTypeCategory(notificationType = type1, category = categoryA)
        )

        // Pagination setup
        every { userNotificationRepository.findDistinctUserIds(any()) } returns listOf(userId)
        every { userNotificationRepository.findDistinctUserIdsAfter(userId, any()) } returns emptyList()

        every { userNotificationRepository.findByUserIdIn(listOf(userId)) } returns listOf(
            UserNotification(userId = userId, notificationType = type1)
        )

        // User ALREADY has subscription to Category A
        every { userCategorySubscriptionRepository.findByUserIdIn(listOf(userId)) } returns listOf(
            UserCategorySubscription(userId = userId, category = categoryA)
        )

        // When
        runner.run(null)

        // Then
        verify(exactly = 0) { userCategorySubscriptionRepository.saveAll(any<List<UserCategorySubscription>>()) }
    }
}
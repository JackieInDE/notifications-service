package com.example.notifications

import com.example.notifications.api.dto.NotifyRequest
import com.example.notifications.api.dto.RegisterRequest
import com.example.notifications.config.UserCategoryBackfillRunner
import com.example.notifications.domain.NotificationCategory
import com.example.notifications.domain.NotificationTypeCategory
import com.example.notifications.repository.NotificationTypeCategoryRepository
import com.example.notifications.repository.UserCategorySubscriptionRepository
import com.example.notifications.repository.UserNotificationRepository
import com.example.notifications.service.NotificationService
import com.example.notifications.service.RegistrationService
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import org.springframework.transaction.annotation.Transactional
import java.util.*
import com.example.notifications.domain.UserNotification

@SpringBootTest(properties = ["app.backfill.enabled=true"])
@ActiveProfiles("test")
@Transactional
class IntegrationTest {

    @Autowired lateinit var registrationService: RegistrationService
    @Autowired lateinit var notificationService: NotificationService
    @Autowired lateinit var backfillRunner: UserCategoryBackfillRunner

    @Autowired lateinit var typeRepo: NotificationTypeCategoryRepository
    @Autowired lateinit var userNotificationRepo: UserNotificationRepository
    @Autowired lateinit var userCategoryRepo: UserCategorySubscriptionRepository

    @BeforeEach
    fun setupDict() {
        // 使用实际定义的枚举 A 和 B
        typeRepo.save(NotificationTypeCategory("type_news", NotificationCategory.A))
        typeRepo.save(NotificationTypeCategory("type_alert", NotificationCategory.B))
    }

    @Test
    fun `Full Flow - Register, Verify DB, and Notify`() {
        val userId = UUID.randomUUID()

        // 1. Register to "type_news" (Mapped to Category A)
        val req = RegisterRequest(userId, listOf("type_news"))
        registrationService.register(req)

        // 2. Verify DB (Dual Write)
        val legacy = userNotificationRepo.findByUserIdIn(listOf(userId))
        assertThat(legacy).hasSize(1)
        assertThat(legacy[0].notificationType).isEqualTo("type_news")

        val cats = userCategoryRepo.findByUserIdIn(listOf(userId))
        assertThat(cats).hasSize(1)
        assertThat(cats[0].category).isEqualTo(NotificationCategory.A)

        // 3. Notify
        val canNotify = notificationService.notify(NotifyRequest(userId, "type_news", "Hello"))
        assertThat(canNotify).isTrue()
    }

    @Test
    fun `Backfill Flow - Populate legacy data manually and run backfill`() {
        val userId = UUID.randomUUID()

        // 1. Insert Legacy Data: "type_alert" (Mapped to Category B)
        val rawLegacy = UserNotification(
            userId = userId,
            notificationType = "type_alert"
        )
        userNotificationRepo.save(rawLegacy)

        assertThat(userCategoryRepo.findByUserIdIn(listOf(userId))).isEmpty()

        // 2. Run Backfill
        backfillRunner.run(null)

        // 3. Verify Category table populated with Category B
        val cats = userCategoryRepo.findByUserIdIn(listOf(userId))
        assertThat(cats).hasSize(1)
        assertThat(cats[0].category).isEqualTo(NotificationCategory.B)
    }

    @Test
    fun `notify should not succeed for LEGACY user who has NOT been backfilled yet`() {
        val userId = UUID.randomUUID()
        val type = "type1"

        userNotificationRepo.save(UserNotification(
            userId = userId,
            notificationType = type
        ))


        assertThat(userCategoryRepo.findByUserIdIn(listOf(userId))).isEmpty()

        val result = notificationService.notify(NotifyRequest(userId, type, "Legacy Msg"))

        assertThat(result).isFalse()
    }
}
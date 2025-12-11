package com.example.notifications.api

import com.example.notifications.api.dto.NotifyRequest
import com.example.notifications.service.NotificationService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController

@RestController
class NotificationController(
    private val notificationService: NotificationService
) {

    @PostMapping("/notify")
    fun notify(@RequestBody request: NotifyRequest): ResponseEntity<String> {
        val sent = notificationService.notify(request)
        return if (sent) {
            ResponseEntity.ok("Notification sent")
        } else {
            ResponseEntity.status(204).body("User not subscribed to this category/type")
        }
    }
}

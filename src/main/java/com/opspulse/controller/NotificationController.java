package com.opspulse.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.opspulse.dto.*;
import com.opspulse.enums.NotificationStatus;
import com.opspulse.service.NotificationService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService
            notificationService;

    @GetMapping
    public ResponseEntity<List<NotificationResponse>>
            getAllNotifications() {

        return ResponseEntity.ok(
                notificationService.getAllNotifications());
    }

    @GetMapping("/{id}")
    public ResponseEntity<NotificationResponse>
            getNotification(@PathVariable Long id) {

        return ResponseEntity.ok(
                notificationService.getNotification(id));
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<List<NotificationResponse>>
            getByStatus(
                @PathVariable NotificationStatus status) {

        return ResponseEntity.ok(
                notificationService
                    .getNotificationsByStatus(status));
    }

    @GetMapping("/incident/{incidentId}")
    public ResponseEntity<List<NotificationResponse>>
            getIncidentNotifications(
                @PathVariable Long incidentId) {

        return ResponseEntity.ok(
                notificationService
                    .getIncidentNotifications(incidentId));
    }

    @GetMapping("/stats")
    public ResponseEntity<NotificationStatsResponse>
            getStats() {

        return ResponseEntity.ok(
                notificationService.getStats());
    }
}
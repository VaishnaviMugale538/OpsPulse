
package com.opspulse.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import com.opspulse.dto.*;
import com.opspulse.entity.*;
import com.opspulse.enums.NotificationStatus;
import com.opspulse.enums.UpdateType;
import com.opspulse.exception.ResourceNotFoundException;
import com.opspulse.repository.NotificationRepository;
import com.opspulse.websocket.RealtimePublisher;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;

    private final RealtimePublisher realtimePublisher;


    // Create notification when incident is created

    @Transactional(propagation = Propagation.MANDATORY)
    public void createNotification(Incident incident) {

        String recipient =
                incident.getRule().getOperationEmail();

        if (recipient == null || recipient.isBlank()) {

            log.warn(
                "Notification skipped for incident {}: no recipient",
                incident.getId());

            return;
        }

        String message =
                "OpsPulse Incident Alert\n\n"

                + "Incident ID: " + incident.getId()

                + "\nDevice: "
                + incident.getDevice().getDeviceId()

                + "\nLocation: "
                + incident.getDevice().getLocation()

                + "\nRule: "
                + incident.getRule().getName()

                + "\nDescription: "
                + incident.getDescription()

                + "\nStatus: "
                + incident.getStatus()

                + "\nCreated At: "
                + incident.getCreatedAt();

        Notification notification = new Notification();

        notification.setIncident(incident);

        notification.setRecipient(recipient);

        notification.setMessage(message);

        notification.setNotificationStatus(
                NotificationStatus.PENDING);

        Notification savedNotification =
                notificationRepository.save(notification);

        // Publish real-time notification queued update

        realtimePublisher.publish(
                "/topic/notifications",
                UpdateType.NOTIFICATION_QUEUED,
                savedNotification.getId().toString()
        );

        log.info(
            "Notification queued for incident: {}",
            incident.getId());
    }


    // Get all notifications

    @Transactional(readOnly = true)
    public List<NotificationResponse> getAllNotifications() {

        return notificationRepository
                .findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }


    // Get notification by ID

    @Transactional(readOnly = true)
    public NotificationResponse getNotification(Long id) {

        Notification notification =
                notificationRepository.findById(id)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Notification not found: " + id));

        return mapToResponse(notification);
    }


    // Filter by notification status

    @Transactional(readOnly = true)
    public List<NotificationResponse> getNotificationsByStatus(
            NotificationStatus status) {

        return notificationRepository
                .findByNotificationStatusOrderByCreatedAtDesc(status)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }


    // Get notifications for an incident

    @Transactional(readOnly = true)
    public List<NotificationResponse> getIncidentNotifications(
            Long incidentId) {

        return notificationRepository
                .findByIncident_IdOrderByCreatedAtDesc(incidentId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }


    // Notification statistics

    @Transactional(readOnly = true)
    public NotificationStatsResponse getStats() {

        return new NotificationStatsResponse(

            notificationRepository.count(),

            notificationRepository.countByNotificationStatus(
                    NotificationStatus.PENDING),

            notificationRepository.countByNotificationStatus(
                    NotificationStatus.SENT),

            notificationRepository.countByNotificationStatus(
                    NotificationStatus.FAILED)
        );
    }


    // Convert entity to DTO

    private NotificationResponse mapToResponse(
            Notification notification) {

        return new NotificationResponse(

            notification.getId(),

            notification.getIncident().getId(),

            notification.getIncident()
                    .getDevice().getDeviceId(),

            notification.getRecipient(),

            notification.getMessage(),

            notification.getNotificationStatus(),

            notification.getRetryCount(),

            notification.getCreatedAt(),

            notification.getSentAt(),

            notification.getNextRetryAt(),

            notification.getErrorMessage()
        );
    }
}


package com.opspulse.service;

import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.opspulse.entity.Notification;
import com.opspulse.enums.NotificationStatus;
import com.opspulse.enums.UpdateType;
import com.opspulse.repository.NotificationRepository;
import com.opspulse.websocket.RealtimePublisher;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationDeliveryService {

    private final NotificationRepository
            notificationRepository;

    private final JavaMailSender mailSender;

    private final RealtimePublisher realtimePublisher;

    @Value("${opspulse.notification.mode:LOG}")
    private String notificationMode;

    @Value("${opspulse.notification.max-retries:5}")
    private int maxRetries;

    @Value("${opspulse.notification.simulate-failure:false}")
    private boolean simulateFailure;

    @Value("${spring.mail.username:}")
    private String senderEmail;


    @Transactional
    public void deliverNotification(Long id) {

        Notification notification =
                notificationRepository
                    .findByIdForUpdate(id)
                    .orElse(null);

        if (notification == null) {

            return;
        }

        // Already delivered

        if (notification.getNotificationStatus()
                == NotificationStatus.SENT) {

            return;
        }

        // Maximum failed attempts reached

        if (notification.getRetryCount() >= maxRetries) {

            return;
        }

        // Check retry eligibility

        if (notification.getNotificationStatus()
                == NotificationStatus.FAILED
                && notification.getNextRetryAt() != null
                && notification.getNextRetryAt()
                    .isAfter(Instant.now())) {

            return;
        }

        // Simulate unavailable notification service

        if (simulateFailure) {

            throw new IllegalStateException(
                    "Simulated notification service failure");
        }

        if ("EMAIL".equalsIgnoreCase(notificationMode)) {

            sendEmail(notification);

        } else if ("LOG".equalsIgnoreCase(notificationMode)) {

            log.info(
                "SIMULATED NOTIFICATION: id={}, recipient={}, incident={}",
                notification.getId(),
                notification.getRecipient(),
                notification.getIncident().getId()
            );

        } else {

            throw new IllegalStateException(
                    "Unsupported notification mode: "
                    + notificationMode);
        }

        notification.setNotificationStatus(
                NotificationStatus.SENT);

        notification.setSentAt(Instant.now());

        notification.setErrorMessage(null);

        notification.setNextRetryAt(null);

        notificationRepository.save(notification);

        // Publish real-time notification sent update

        realtimePublisher.publish(
                "/topic/notifications",
                UpdateType.NOTIFICATION_SENT,
                notification.getId().toString()
        );

        log.info(
            "Notification completed: {}, mode: {}",
            id,
            notificationMode);
    }


    // Send email notification

    private void sendEmail(Notification notification) {

        if (senderEmail == null || senderEmail.isBlank()) {

            throw new IllegalStateException(
                    "Sender email is not configured");
        }

        SimpleMailMessage mail = new SimpleMailMessage();

        mail.setFrom(senderEmail);

        mail.setTo(notification.getRecipient());

        mail.setSubject(
                "[OpsPulse Alert] "
                + notification.getIncident().getTitle());

        mail.setText(notification.getMessage());

        mailSender.send(mail);
    }
}

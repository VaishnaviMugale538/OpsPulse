
package com.opspulse.service;

import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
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
public class NotificationFailureService {

    private final NotificationRepository
            notificationRepository;

    private final RealtimePublisher realtimePublisher;

    @Value("${opspulse.notification.max-retries:5}")
    private int maxRetries;


    @Transactional
    public void recordFailure(
            Long id, String errorMessage) {

        Notification notification =
                notificationRepository
                    .findByIdForUpdate(id)
                    .orElse(null);

        if (notification == null) {

            return;
        }

        // Do not overwrite successful notifications

        if (notification.getNotificationStatus()
                == NotificationStatus.SENT) {

            return;
        }

        // Maximum failed attempts reached

        if (notification.getRetryCount() >= maxRetries) {

            return;
        }

        int retryCount =
                notification.getRetryCount() + 1;

        notification.setRetryCount(retryCount);

        notification.setNotificationStatus(
                NotificationStatus.FAILED);

        notification.setErrorMessage(errorMessage);

        // Schedule next retry using exponential backoff

        if (retryCount < maxRetries) {

            long delaySeconds = Math.min(
                    300L,
                    5L * (1L << Math.min(retryCount - 1, 6)));

            notification.setNextRetryAt(
                    Instant.now().plusSeconds(delaySeconds));

            log.warn(
                "Notification {} failed. Attempt: {}. Retry in {} seconds",
                id,
                retryCount,
                delaySeconds
            );

        } else {

            notification.setNextRetryAt(null);

            log.error(
                "Notification {} reached maximum failed attempts",
                id);
        }

        notificationRepository.save(notification);

        // Publish real-time notification failed update

        realtimePublisher.publish(
                "/topic/notifications",
                UpdateType.NOTIFICATION_FAILED,
                notification.getId().toString()
        );
    }
}

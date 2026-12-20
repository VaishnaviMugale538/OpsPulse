
package com.opspulse.schedular;

import java.time.Instant;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.opspulse.entity.Notification;
import com.opspulse.enums.NotificationStatus;
import com.opspulse.repository.NotificationRepository;
import com.opspulse.service.NotificationDeliveryService;
import com.opspulse.service.NotificationFailureService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationScheduler {

    private final NotificationRepository
            notificationRepository;

    private final NotificationDeliveryService
            notificationDeliveryService;

    private final NotificationFailureService
            notificationFailureService;

    @Value("${opspulse.notification.enabled:true}")
    private boolean notificationEnabled;

    @Value("${opspulse.notification.max-retries:5}")
    private int maxRetries;

    @Scheduled(
        fixedDelayString =
            "${opspulse.notification.interval-ms:5000}"
    )
    public void processNotifications() {

        if (!notificationEnabled) {
            return;
        }

        // Retrieve pending notifications
        List<Notification> pendingNotifications =
                notificationRepository
                    .findTop50ByNotificationStatusOrderByCreatedAtAsc(
                        NotificationStatus.PENDING);

        for (Notification notification
                : pendingNotifications) {

            deliverSafely(notification.getId());
        }

        // Retrieve failed notifications ready for retry
        List<Notification> failedNotifications =
                notificationRepository
                    .findTop50ByNotificationStatusAndRetryCountLessThanAndNextRetryAtLessThanEqualOrderByNextRetryAtAsc(
                        NotificationStatus.FAILED,
                        maxRetries,
                        Instant.now());

        for (Notification notification
                : failedNotifications) {

            deliverSafely(notification.getId());
        }
    }

    private void deliverSafely(Long id) {

        try {

            notificationDeliveryService
                    .deliverNotification(id);

        } catch (Exception ex) {

            log.error(
                "Notification delivery failed: {}",
                id,
                ex);

            try {

                notificationFailureService
                        .recordFailure(
                            id,
                            ex.getMessage());

            } catch (Exception failureEx) {

                log.error(
                    "Unable to record notification failure: {}",
                    id,
                    failureEx);
            }
        }
    }
}

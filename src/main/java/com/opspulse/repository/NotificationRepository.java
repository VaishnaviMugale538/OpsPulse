package com.opspulse.repository;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.opspulse.entity.Notification;
import com.opspulse.enums.NotificationStatus;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
List<Notification>findTop50ByNotificationStatusAndRetryCountLessThanAndNextRetryAtLessThanEqualOrderByNextRetryAtAsc(NotificationStatus status, int retryCount,Instant currentTime);
long countByNotificationStatus(NotificationStatus status);
}

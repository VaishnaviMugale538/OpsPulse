
package com.opspulse.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.opspulse.entity.Notification;
import com.opspulse.enums.NotificationStatus;

import jakarta.persistence.LockModeType;

@Repository
public interface NotificationRepository
        extends JpaRepository<Notification, Long> {

    List<Notification>
    findTop50ByNotificationStatusOrderByCreatedAtAsc(
            NotificationStatus status);

    List<Notification>
    findTop50ByNotificationStatusAndRetryCountLessThanAndNextRetryAtLessThanEqualOrderByNextRetryAtAsc(
            NotificationStatus status,
            int retryCount,
            Instant currentTime);

    List<Notification>
    findAllByOrderByCreatedAtDesc();

    List<Notification>
    findByNotificationStatusOrderByCreatedAtDesc(
            NotificationStatus status);

    List<Notification>
    findByIncident_IdOrderByCreatedAtDesc(
            Long incidentId);

    long countByNotificationStatus(
            NotificationStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT n FROM Notification n WHERE n.id = :id")
    Optional<Notification> findByIdForUpdate(
            @Param("id") Long id);
}

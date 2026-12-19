package com.opspulse.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.opspulse.entity.Event;
import com.opspulse.enums.ProcessingStatus;



import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.opspulse.entity.Event;
import com.opspulse.enums.ProcessingStatus;
import java.time.Instant;

import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
@Repository
public interface EventRepository extends JpaRepository<Event, Long> {

    boolean existsByEventId(String eventId);

    Optional<Event> findByEventId(String eventId);

    List<Event> findTop50ByOrderByReceiveAtDesc();

    List<Event> findTop100ByProcessingStatusOrderByReceiveAtAsc(
            ProcessingStatus status);

    List<Event> findTop100ByProcessingStatusAndRetryCountLessThanOrderByReceiveAtAsc(
            ProcessingStatus status, int retryCount);
    List<Event> findTop50ByDevice_DeviceIdOrderByEventTimeStampDesc(
            String deviceId);
    long countByProcessingStatus(ProcessingStatus status);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Event e WHERE e.id = :id")
    Optional<Event> findByIdForUpdate(
            @Param("id") Long id);


    List<Event>
    findTop100ByProcessingStatusAndRetryCountLessThanAndNextRetryAtLessThanEqualOrderByNextRetryAtAsc(
            ProcessingStatus status,
            int retryCount,
            Instant currentTime);
}
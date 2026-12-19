package com.opspulse.entity;

import java.time.Instant;

import com.opspulse.enums.EventType;
import com.opspulse.enums.ProcessingStatus;

import jakarta.persistence.*;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "events", indexes = {
    @Index(name = "id_event_processing",
           columnList = "processing_status"),
    @Index(name = "idx_event_timeStamp",
           columnList = "event_time_stamp")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String eventId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "device_id")
    private Device device;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EventType eventType;

    @Column(name = "event_time_stamp", nullable = false)
    private Instant eventTimeStamp;

    private Instant receiveAt = Instant.now();

    @Column(columnDefinition = "TEXT", nullable = false)
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(name = "processing_status")
    private ProcessingStatus processingStatus =
            ProcessingStatus.PENDING;

    private int retryCount = 0;

    private Instant processedAt;

    @Column(columnDefinition = "TEXT")
    private String errorMessage;

    private Instant nextRetryAt;
}
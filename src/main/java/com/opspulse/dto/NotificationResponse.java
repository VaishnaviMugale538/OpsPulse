package com.opspulse.dto;

import java.time.Instant;

import com.opspulse.enums.NotificationStatus;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class NotificationResponse {

    private Long id;

    private Long incidentId;

    private String deviceId;

    private String recipient;

    private String message;

    private NotificationStatus status;

    private int retryCount;

    private Instant createdAt;

    private Instant sentAt;

    private Instant nextRetryAt;

    private String errorMessage;
}
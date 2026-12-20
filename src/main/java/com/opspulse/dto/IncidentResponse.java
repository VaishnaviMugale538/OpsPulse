package com.opspulse.dto;

import java.time.Instant;

import com.opspulse.enums.IncidentStatus;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class IncidentResponse {

    private Long id;

    private String deviceId;

    private String deviceName;

    private String location;

    private Long ruleId;

    private String ruleName;

    private String latestEventId;

    private String title;

    private String description;

    private IncidentStatus status;

    private int occurrenceCount;

    private Instant createdAt;

    private Instant lastOccurredAt;

    private Instant acknowledgedAt;

    private Instant resolvedAt;
}
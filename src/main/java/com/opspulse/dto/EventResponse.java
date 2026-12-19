package com.opspulse.dto;

import java.time.Instant;

import com.opspulse.enums.EventType;
import com.opspulse.enums.ProcessingStatus;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tools.jackson.databind.JsonNode;


@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EventResponse {

    private Long id;

    private String eventId;

    private String deviceId;

    private EventType eventType;

    private Instant eventTimestamp;

    private Instant receivedAt;

    private JsonNode payload;

    private ProcessingStatus processingStatus;

    private int retryCount;
}
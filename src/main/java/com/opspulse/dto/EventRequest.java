package com.opspulse.dto;

import java.time.Instant;

import com.opspulse.enums.EventType;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tools.jackson.databind.JsonNode;


@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EventRequest {

    @NotBlank(message = "Event ID is required")
    @Size(max = 100)
    private String eventId;

    @NotBlank(message = "Device ID is required")
    @Size(max = 100)
    private String deviceId;

    @NotNull(message = "Event type is required")
    private EventType eventType;

    @NotNull(message = "Timestamp is required")
    private Instant timestamp;

    @NotNull(message = "Payload is required")
    private JsonNode payload;
}
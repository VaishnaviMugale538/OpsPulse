package com.opspulse.dto;

import java.time.Instant;

import com.opspulse.enums.UpdateType;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RealtimeUpdate {

    private String topic;

    private UpdateType type;

    private String resourceId;

    private Instant timestamp;
}
package com.opspulse.dto;

import java.time.Instant;

import com.opspulse.enums.EventType;
import com.opspulse.enums.RuleType;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RuleResponse {

    private Long id;

    private String name;

    private String description;

    private RuleType ruleType;

    private Double threshold;

    private Long offlineDurationSeconds;

    private EventType targetEventType;

    private String operatorEmail;

    private boolean enabled;

    private Instant createdAt;
}
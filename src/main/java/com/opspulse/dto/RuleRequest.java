package com.opspulse.dto;

import com.opspulse.enums.EventType;
import com.opspulse.enums.RuleType;

import jakarta.validation.constraints.*;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RuleRequest {

    @NotBlank(message = "Rule name is required")
    @Size(max = 100)
    private String name;

    @Size(max = 255)
    private String description;

    @NotNull(message = "Rule type is required")
    private RuleType ruleType;

    private Double threshold;

    @Min(value = 5, message = "Minimum duration is 5 seconds")
    private Long offlineDurationSeconds;

    private EventType targetEventType;

    @Email(message = "Invalid operator email")
    @Size(max = 255)
    private String operatorEmail;

    private boolean enabled = true;
}
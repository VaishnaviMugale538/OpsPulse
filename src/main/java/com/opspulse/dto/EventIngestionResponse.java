package com.opspulse.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EventIngestionResponse {

    private String message;

    private boolean duplicate;

    private EventResponse event;
}
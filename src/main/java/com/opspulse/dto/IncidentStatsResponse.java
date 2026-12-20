package com.opspulse.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class IncidentStatsResponse {

    private long totalIncidents;

    private long openIncidents;

    private long acknowledgedIncidents;

    private long resolvedIncidents;
}
package com.opspulse.dto;

import java.time.Instant;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DashboardResponse {

    private long totalDevices;

    private long onlineDevices;

    private long offlineDevices;

    private long totalEvents;

    private long pendingEvents;

    private long processedEvents;

    private long failedEvents;

    private long enabledRules;

    private long totalIncidents;

    private long openIncidents;

    private long acknowledgedIncidents;

    private long resolvedIncidents;

    private long totalNotifications;

    private long pendingNotifications;

    private long sentNotifications;

    private long failedNotifications;

    private Instant timestamp;
}
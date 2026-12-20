package com.opspulse.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class NotificationStatsResponse {

    private long totalNotifications;

    private long pendingNotifications;

    private long sentNotifications;

    private long failedNotifications;
}
package com.opspulse.dto;

import java.time.Instant;

import com.opspulse.enums.DeviceStatus;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class DeviceResponse {
private Long id;
private String deviceId;
private String name;
private String location;
private DeviceStatus status;
private Instant lastSennAt;
private Instant lastEventTimestamp;
private Double latestTemperature;
private Instant  createdAt;

}

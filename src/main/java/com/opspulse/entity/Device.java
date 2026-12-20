package com.opspulse.entity;

import java.time.Instant;

import com.opspulse.enums.DeviceStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
@Entity
@Table(name="devices")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Device {
@Id
@GeneratedValue(strategy=GenerationType.IDENTITY)
private Long id;
@Column(nullable=false, unique=true)
private String deviceId;
@Column(nullable=false)
private String name;
private String location;
@Enumerated(EnumType.STRING)
private DeviceStatus status=DeviceStatus.OFFLINE;
private Instant lastSeenAt;
private Instant lastEventTimestamp;
private Double latestTemperature;
private Instant lastTemperatureTimestamp;
private Instant createdAt=Instant.now();
private Instant offlineSince;

private long connectionCycle = 0;
}



package com.opspulse.entity;

import java.time.Instant;

import com.opspulse.enums.NotificationStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
@Entity
@Table(name="notifications")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Notification {
	@Id
	@GeneratedValue(strategy=GenerationType.IDENTITY)
private Long id;
@ManyToOne(fetch=FetchType.LAZY, optional=false)
@JoinColumn(name="incident_id")
private Incident incident;
private String recipient;
@Column(columnDefinition="TEXT")
private String message;
@Enumerated(EnumType.STRING)
private NotificationStatus notificationStatus=NotificationStatus.PENDING;
private int retryCount=0;
private Instant createdAt=Instant.now();
private Instant sentAt;
private Instant nextRetryAt;
@Column(columnDefinition="TEXT")
private String errorMessage;

}

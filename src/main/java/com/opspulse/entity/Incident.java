package com.opspulse.entity;

import java.time.Instant;

import com.opspulse.enums.IncidentStatus;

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
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
@Entity
@Table(name="incidents")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Incident {
	@Id
	@GeneratedValue(strategy=GenerationType.IDENTITY)
	private Long id;
	@ManyToOne(fetch=FetchType.LAZY, optional=false)
	@JoinColumn(name="device_id")
	private  Device device;
	@ManyToOne(fetch=FetchType.LAZY,optional=false)
	@JoinColumn(name="rulle_id")
	private Rule rule;
	@ManyToOne(fetch=FetchType.LAZY)
	@JoinColumn(name="latest_event_id")
	private Event latestEvent;
	@Column(nullable=false)
	private String title;
	@Column(columnDefinition="TEXT")
	private String description;
	@Enumerated(EnumType.STRING)
	
	private IncidentStatus status=IncidentStatus.OPEN;
	@Column(unique=true)
    private String activeKey;
	
    private int occuranceCount =1;
    private Instant createdAt=Instant.now();
    private  Instant lastOccuredAt=Instant.now();
    private Instant acknowledgedAt;
    private Instant resolvedAt;
    @Version
    
    private Long version;
    private Long offlineConnectionCycle;

}

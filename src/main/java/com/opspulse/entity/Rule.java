package com.opspulse.entity;

import java.time.Instant;

import com.opspulse.enums.EventType;
import com.opspulse.enums.RuleType;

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
@Table(name="rules")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Rule {
	@Id
	@GeneratedValue(strategy=GenerationType.IDENTITY)
private Long id;
	@Column(nullable=false)
private String name;

private String description;
@Enumerated(EnumType.STRING)
@Column(nullable=false)
private RuleType ruleType;

private Double threshold;
private Long offLineDurationSeconds;
@Enumerated(EnumType.STRING)

private EventType targetEventType;
private String operationEmail;
private boolean enabled=true;
private Instant createdAt=Instant.now();

}

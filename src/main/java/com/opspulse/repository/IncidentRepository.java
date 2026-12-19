package com.opspulse.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.opspulse.entity.Incident;
import com.opspulse.enums.IncidentStatus;
@Repository
public interface IncidentRepository extends JpaRepository<Incident, Long> {
Optional<Incident>findByActiveKey(String Incident);
List<Incident>findByStatus(IncidentStatus status);
List<Incident>findByDevice_DeviceId(String deviceId);
List<Incident>findTop50ByOrderByCreatedAtDesc();
long countByStatus(IncidentStatus status);
}


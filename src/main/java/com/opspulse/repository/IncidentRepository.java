package com.opspulse.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.opspulse.entity.Incident;
import com.opspulse.enums.IncidentStatus;

import jakarta.persistence.LockModeType;

@Repository
public interface IncidentRepository
        extends JpaRepository<Incident, Long> {

    Optional<Incident> findByActiveKey(String activeKey);

    List<Incident> findByStatus(IncidentStatus status);

    List<Incident> findByDevice_DeviceId(String deviceId);

    List<Incident> findTop50ByOrderByCreatedAtDesc();

    long countByStatus(IncidentStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Incident i WHERE i.id = :id")
    Optional<Incident> findByIdForUpdate(
            @Param("id") Long id);

    List<Incident> findAllByOrderByCreatedAtDesc();

    List<Incident> findByStatusOrderByCreatedAtDesc(
            IncidentStatus status);

    List<Incident> findByDevice_DeviceIdOrderByCreatedAtDesc(
            String deviceId);
    boolean existsByDevice_IdAndRule_IdAndOfflineConnectionCycle(
            Long deviceId,
            Long ruleId,
            Long offlineConnectionCycle);
}
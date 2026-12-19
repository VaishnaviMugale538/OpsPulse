package com.opspulse.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.opspulse.entity.Device;
import com.opspulse.enums.DeviceStatus;

import jakarta.persistence.LockModeType;
@Repository
public interface DeviceRepository extends JpaRepository<Device, Long> {
Optional<Device>findByDeviceId(String deviceId);
boolean existsByDeviceId(String deviceId);
List<Device>findByStatus(DeviceStatus status);
long countByStatus(DeviceStatus status);
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("SELECT d FROM Device d WHERE d.deviceId = :deviceId")
Optional<Device> findByDeviceIdForUpdate(
        @Param("deviceId") String deviceId);
}

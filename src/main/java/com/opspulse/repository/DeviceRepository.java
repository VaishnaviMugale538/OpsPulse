package com.opspulse.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.opspulse.entity.Device;
import com.opspulse.enums.DeviceStatus;
@Repository
public interface DeviceRepository extends JpaRepository<Device, Long> {
Optional<Device>findByDeviceId(String deviceId);
boolean existsByDeviceId(String deviceId);
List<Device>findByStatus(DeviceStatus status);
long countByStatus(DeviceStatus status);
}

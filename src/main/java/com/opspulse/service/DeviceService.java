
package com.opspulse.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;

import com.opspulse.dto.*;
import com.opspulse.entity.Device;
import com.opspulse.enums.DeviceStatus;
import com.opspulse.enums.UpdateType;
import com.opspulse.exception.*;
import com.opspulse.repository.DeviceRepository;
import com.opspulse.websocket.RealtimePublisher;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class DeviceService {

    private final DeviceRepository deviceRepository;

    private final RealtimePublisher realtimePublisher;

    // Register a new device
    @Transactional
    public DeviceResponse registerDevice(
            DeviceRequest request) {

        String deviceId = request.getDeviceId().trim();

        if (deviceRepository.existsByDeviceId(deviceId)) {

            throw new DuplicateResourceException(
                    "Device already exists: " + deviceId);
        }

        Device device = new Device();

        device.setDeviceId(deviceId);
        device.setName(request.getName().trim());
        device.setLocation(request.getLocation().trim());
        device.setStatus(DeviceStatus.OFFLINE);

        Device savedDevice;

        try {

            savedDevice = deviceRepository.saveAndFlush(device);

        } catch (DataIntegrityViolationException ex) {

            throw new DuplicateResourceException(
                    "Device registration conflicts with existing data");
        }

        log.info("Device registered: {}", deviceId);

        // Publish real-time device registration update
        realtimePublisher.publish(
                "/topic/devices",
                UpdateType.DEVICE_REGISTERED,
                savedDevice.getDeviceId());

        return mapToResponse(savedDevice);
    }

    // Get all devices
    @Transactional(readOnly = true)
    public List<DeviceResponse> getAllDevices() {

        return deviceRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Get device by device ID
    @Transactional(readOnly = true)
    public DeviceResponse getDevice(String deviceId) {

        Device device = deviceRepository
                .findByDeviceId(deviceId)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Device not found: " + deviceId));

        return mapToResponse(device);
    }

    // Get devices by status
    @Transactional(readOnly = true)
    public List<DeviceResponse> getDevicesByStatus(
            DeviceStatus status) {

        return deviceRepository.findByStatus(status)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Get dashboard statistics
    @Transactional(readOnly = true)
    public DeviceStatsResponse getDeviceStats() {

        long total = deviceRepository.count();

        long online = deviceRepository.countByStatus(
                DeviceStatus.ONLINE);

        long offline = deviceRepository.countByStatus(
                DeviceStatus.OFFLINE);

        return new DeviceStatsResponse(
                total, online, offline);
    }

    // Convert Entity into DTO
    private DeviceResponse mapToResponse(Device device) {

        return new DeviceResponse(
                device.getId(),
                device.getDeviceId(),
                device.getName(),
                device.getLocation(),
                device.getStatus(),
                device.getLastSeenAt(),
                device.getLastEventTimestamp(),
                device.getLatestTemperature(),
                device.getCreatedAt()
        );
    }
}

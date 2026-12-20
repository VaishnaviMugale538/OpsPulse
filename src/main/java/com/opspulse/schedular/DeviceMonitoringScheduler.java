package com.opspulse.schedular;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.opspulse.entity.Device;
import com.opspulse.repository.DeviceRepository;
import com.opspulse.service.DeviceMonitoringService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class DeviceMonitoringScheduler {

    private final DeviceRepository deviceRepository;

    private final DeviceMonitoringService
            deviceMonitoringService;

    @Value("${opspulse.monitoring.enabled:true}")
    private boolean monitoringEnabled;

    @Scheduled(
        fixedDelayString =
            "${opspulse.monitoring.interval-ms:5000}"
    )
    public void monitorDevices() {

        if (!monitoringEnabled) {
            return;
        }

        List<Device> devices =
                deviceRepository.findAll();

        for (Device device : devices) {

            try {

                deviceMonitoringService.checkDevice(
                        device.getDeviceId());

            } catch (Exception ex) {

                log.error(
                    "Monitoring failed for device: {}",
                    device.getDeviceId(),
                    ex
                );
            }
        }
    }
}
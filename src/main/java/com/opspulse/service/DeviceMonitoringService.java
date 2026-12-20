
package com.opspulse.service;

import java.time.Instant;
import java.time.Duration;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.opspulse.entity.*;
import com.opspulse.enums.*;
import com.opspulse.enums.UpdateType;
import com.opspulse.repository.*;
import com.opspulse.websocket.RealtimePublisher;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class DeviceMonitoringService {

    private final DeviceRepository deviceRepository;

    private final RuleRepository ruleRepository;

    private final IncidentRepository incidentRepository;

    private final IncidentService incidentService;

    private final RealtimePublisher realtimePublisher;

    @Value("${opspulse.monitoring.offline-timeout-seconds:60}")
    private long offlineTimeoutSeconds;


    @Transactional
    public void checkDevice(String deviceId) {

        // Lock device to avoid conflict with incoming events

        Device device = deviceRepository
                .findByDeviceIdForUpdate(deviceId)
                .orElse(null);

        if (device == null) {

            return;
        }

        Instant now = Instant.now();

        // For devices that have never reported,
        // use registration time

        Instant lastActivity =
                device.getLastSeenAt() != null
                    ? device.getLastSeenAt()
                    : device.getCreatedAt();

        if (lastActivity == null) {

            return;
        }

        long inactiveSeconds = Duration.between(
                lastActivity, now).getSeconds();

        // Update device connection status

        if (inactiveSeconds >= offlineTimeoutSeconds
                && device.getStatus() == DeviceStatus.ONLINE) {

            device.setStatus(DeviceStatus.OFFLINE);

            device.setOfflineSince(now);

            deviceRepository.save(device);

            // Publish real-time device offline update

            realtimePublisher.publish(
                    "/topic/devices",
                    UpdateType.DEVICE_OFFLINE,
                    device.getDeviceId()
            );

            log.warn(
                "Device OFFLINE: {}, inactive for {} seconds",
                deviceId,
                inactiveSeconds
            );
        }

        // Record offline time for never-connected devices

        if (device.getStatus() == DeviceStatus.OFFLINE
                && device.getOfflineSince() == null
                && inactiveSeconds >= offlineTimeoutSeconds) {

            device.setOfflineSince(now);
        }

        // Evaluate all enabled offline rules

        List<Rule> offlineRules = ruleRepository
                .findByRuleTypeAndEnabledTrue(
                        RuleType.DEVICE_OFFLINE);

        for (Rule rule : offlineRules) {

            evaluateOfflineRule(
                    device,
                    rule,
                    inactiveSeconds);
        }
    }


    private void evaluateOfflineRule(
            Device device,
            Rule rule,
            long inactiveSeconds) {

        Long duration = rule.getOffLineDurationSeconds();

        if (duration == null || duration < 5) {

            return;
        }

        // Rule condition not satisfied

        if (inactiveSeconds < duration) {

            return;
        }

        // Check whether this outage was already reported

        boolean alreadyReported = incidentRepository
                .existsByDevice_IdAndRule_IdAndOfflineConnectionCycle(
                    device.getId(),
                    rule.getId(),
                    device.getConnectionCycle());

        if (alreadyReported) {

            return;
        }

        String description =
                "Device " + device.getDeviceId()
                + " has not reported for "
                + inactiveSeconds + " seconds. "
                + "Configured limit: "
                + duration + " seconds.";

        // Offline incidents have no incoming event

        Incident incident =
                incidentService.createOrUpdateIncident(
                        device,
                        rule,
                        null,
                        description);

        incident.setOfflineConnectionCycle(
                device.getConnectionCycle());

        incidentRepository.save(incident);

        log.warn(
            "Offline rule matched: {}, device: {}",
            rule.getName(),
            device.getDeviceId()
        );
    }
}

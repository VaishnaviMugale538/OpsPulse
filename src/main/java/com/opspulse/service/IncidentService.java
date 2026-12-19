package com.opspulse.service;

import java.time.Instant;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import com.opspulse.entity.*;
import com.opspulse.enums.IncidentStatus;
import com.opspulse.exception.ResourceNotFoundException;
import com.opspulse.repository.*;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class IncidentService {

    private final IncidentRepository incidentRepository;

    private final DeviceRepository deviceRepository;

    @Transactional(propagation = Propagation.MANDATORY)
    public Incident createOrUpdateIncident(
            Device device,
            Rule rule,
            Event event,
            String description) {

        // Serialize incident creation for the same device
        Device lockedDevice = deviceRepository
                .findByDeviceIdForUpdate(device.getDeviceId())
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Device not found"));

        String activeKey =
                lockedDevice.getDeviceId() + ":" + rule.getId();

        Optional<Incident> existingIncident =
                incidentRepository.findByActiveKey(activeKey);

        Instant now = Instant.now();

        // Update existing incident
        if (existingIncident.isPresent()) {

            Incident incident = existingIncident.get();

            incident.setOccuranceCount(
                    incident.getOccuranceCount() + 1);

            incident.setLastOccuredAt(now);

            if (event != null &&
                    (incident.getLatestEvent() == null ||
                     event.getEventTimeStamp().isAfter(
                        incident.getLatestEvent()
                                .getEventTimeStamp()))) {

                incident.setLatestEvent(event);
                incident.setDescription(description);
            }

            log.info(
                "Existing incident updated: {}, occurrences: {}",
                incident.getId(),
                incident.getOccuranceCount()
            );

            return incidentRepository.save(incident);
        }

        // Create new incident
        Incident incident = new Incident();

        incident.setDevice(lockedDevice);
        incident.setRule(rule);
        incident.setLatestEvent(event);
        incident.setTitle(rule.getName());
        incident.setDescription(description);
        incident.setStatus(IncidentStatus.OPEN);
        incident.setActiveKey(activeKey);
        incident.setOccuranceCount(1);
        incident.setCreatedAt(now);
        incident.setLastOccuredAt(now);

        Incident savedIncident =
                incidentRepository.saveAndFlush(incident);

        log.warn(
            "Incident created: {}, device: {}, rule: {}",
            savedIncident.getId(),
            lockedDevice.getDeviceId(),
            rule.getName()
        );

        return savedIncident;
    }
}

package com.opspulse.service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import com.opspulse.dto.IncidentResponse;
import com.opspulse.dto.IncidentStatsResponse;
import com.opspulse.entity.*;
import com.opspulse.enums.IncidentStatus;
import com.opspulse.enums.UpdateType;
import com.opspulse.exception.ResourceNotFoundException;
import com.opspulse.repository.*;
import com.opspulse.websocket.RealtimePublisher;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class IncidentService {

    private final IncidentRepository incidentRepository;

    private final DeviceRepository deviceRepository;

    private final NotificationService notificationService;

    private final RealtimePublisher realtimePublisher;


    // 1. Create or update incident

    @Transactional(propagation = Propagation.MANDATORY)
    public Incident createOrUpdateIncident(
            Device device,
            Rule rule,
            Event event,
            String description) {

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

            Incident updatedIncident =
                    incidentRepository.save(incident);

            // B. Publish incident updated

            realtimePublisher.publish(
                    "/topic/incidents",
                    UpdateType.INCIDENT_UPDATED,
                    updatedIncident.getId().toString()
            );

            return updatedIncident;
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

        // Queue notification

        notificationService.createNotification(savedIncident);

        // A. Publish incident created

        realtimePublisher.publish(
                "/topic/incidents",
                UpdateType.INCIDENT_CREATED,
                savedIncident.getId().toString()
        );

        log.warn(
            "Incident created: {}, device: {}, rule: {}",
            savedIncident.getId(),
            lockedDevice.getDeviceId(),
            rule.getName()
        );

        return savedIncident;
    }


    // 2. Get all incidents

    @Transactional(readOnly = true)
    public List<IncidentResponse> getAllIncidents() {

        return incidentRepository
                .findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }


    // 3. Find incident entity internally

    private Incident findIncidentEntity(Long id) {

        return incidentRepository.findById(id)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Incident not found: " + id));
    }


    // 4. Get incident by ID

    @Transactional(readOnly = true)
    public IncidentResponse getIncident(Long id) {

        return mapToResponse(findIncidentEntity(id));
    }


    // 5. Get incidents by status

    @Transactional(readOnly = true)
    public List<IncidentResponse> getIncidentsByStatus(
            IncidentStatus status) {

        return incidentRepository
                .findByStatusOrderByCreatedAtDesc(status)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }


    // 6. Get incidents belonging to a device

    @Transactional(readOnly = true)
    public List<IncidentResponse> getDeviceIncidents(
            String deviceId) {

        if (!deviceRepository.existsByDeviceId(deviceId)) {

            throw new ResourceNotFoundException(
                    "Device not found: " + deviceId);
        }

        return incidentRepository
                .findByDevice_DeviceIdOrderByCreatedAtDesc(
                        deviceId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }


    // 7. Acknowledge incident

    @Transactional
    public IncidentResponse acknowledgeIncident(Long id) {

        Incident incident = incidentRepository
                .findByIdForUpdate(id)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Incident not found: " + id));

        if (incident.getStatus() ==
                IncidentStatus.RESOLVED) {

            throw new IllegalStateException(
                    "Resolved incident cannot be acknowledged");
        }

        if (incident.getStatus() ==
                IncidentStatus.ACKNOWLEDEGED) {

            return mapToResponse(incident);
        }

        incident.setStatus(
                IncidentStatus.ACKNOWLEDEGED);

        incident.setAcknowledgedAt(Instant.now());

        Incident savedIncident =
                incidentRepository.save(incident);

        // C. Publish incident acknowledged

        realtimePublisher.publish(
                "/topic/incidents",
                UpdateType.INCIDENT_ACKNOWLEDGED,
                savedIncident.getId().toString()
        );

        log.info("Incident acknowledged: {}", id);

        return mapToResponse(savedIncident);
    }


    // 8. Resolve incident

    @Transactional
    public IncidentResponse resolveIncident(Long id) {

        Incident incident = incidentRepository
                .findByIdForUpdate(id)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Incident not found: " + id));

        if (incident.getStatus() ==
                IncidentStatus.RESOLVED) {

            return mapToResponse(incident);
        }

        incident.setStatus(IncidentStatus.RESOLVED);

        incident.setResolvedAt(Instant.now());

        // Allow future events to create a new incident

        incident.setActiveKey(null);

        Incident savedIncident =
                incidentRepository.save(incident);

        // D. Publish incident resolved

        realtimePublisher.publish(
                "/topic/incidents",
                UpdateType.INCIDENT_RESOLVED,
                savedIncident.getId().toString()
        );

        log.info("Incident resolved: {}", id);

        return mapToResponse(savedIncident);
    }


    // 9. Count all incidents

    @Transactional(readOnly = true)
    public long countIncidents() {

        return incidentRepository.count();
    }


    // 10. Count open incidents

    @Transactional(readOnly = true)
    public long countOpenIncidents() {

        return incidentRepository.countByStatus(
                IncidentStatus.OPEN);
    }


    // 11. Count acknowledged incidents

    @Transactional(readOnly = true)
    public long countAcknowledgedIncidents() {

        return incidentRepository.countByStatus(
                IncidentStatus.ACKNOWLEDEGED);
    }


    // 12. Count resolved incidents

    @Transactional(readOnly = true)
    public long countResolvedIncidents() {

        return incidentRepository.countByStatus(
                IncidentStatus.RESOLVED);
    }


    // 13. Get incident statistics

    @Transactional(readOnly = true)
    public IncidentStatsResponse getIncidentStats() {

        long total = incidentRepository.count();

        long open = incidentRepository.countByStatus(
                IncidentStatus.OPEN);

        long acknowledged = incidentRepository.countByStatus(
                IncidentStatus.ACKNOWLEDEGED);

        long resolved = incidentRepository.countByStatus(
                IncidentStatus.RESOLVED);

        return new IncidentStatsResponse(
                total,
                open,
                acknowledged,
                resolved
        );
    }


    // 14. Convert Incident entity into response DTO

    private IncidentResponse mapToResponse(
            Incident incident) {

        return new IncidentResponse(

                incident.getId(),

                incident.getDevice().getDeviceId(),

                incident.getDevice().getName(),

                incident.getDevice().getLocation(),

                incident.getRule().getId(),

                incident.getRule().getName(),

                incident.getLatestEvent() != null
                        ? incident.getLatestEvent().getEventId()
                        : null,

                incident.getTitle(),

                incident.getDescription(),

                incident.getStatus(),

                incident.getOccuranceCount(),

                incident.getCreatedAt(),

                incident.getLastOccuredAt(),

                incident.getAcknowledgedAt(),

                incident.getResolvedAt()
        );
    }
}

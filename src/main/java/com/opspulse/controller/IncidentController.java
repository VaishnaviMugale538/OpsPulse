package com.opspulse.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.opspulse.dto.IncidentResponse;
import com.opspulse.dto.IncidentStatsResponse;
import com.opspulse.enums.IncidentStatus;
import com.opspulse.service.IncidentService;

import lombok.RequiredArgsConstructor;



@RestController
@RequestMapping("/api/incidents")
@RequiredArgsConstructor
public class IncidentController {

    private final IncidentService incidentService;

    // Get all incidents
    @GetMapping
    public ResponseEntity<List<IncidentResponse>>
            getAllIncidents() {

        return ResponseEntity.ok(
                incidentService.getAllIncidents());
    }

    // Get incident by ID
    @GetMapping("/{id}")
    public ResponseEntity<IncidentResponse> getIncident(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                incidentService.getIncident(id));
    }

    // Filter incidents by status
    @GetMapping("/status/{status}")
    public ResponseEntity<List<IncidentResponse>>
            getByStatus(
                @PathVariable IncidentStatus status) {

        return ResponseEntity.ok(
                incidentService.getIncidentsByStatus(status));
    }

    // Get incidents by device
    @GetMapping("/device/{deviceId}")
    public ResponseEntity<List<IncidentResponse>>
            getDeviceIncidents(
                @PathVariable String deviceId) {

        return ResponseEntity.ok(
                incidentService.getDeviceIncidents(deviceId));
    }

    // Acknowledge incident
    @PatchMapping("/{id}/acknowledge")
    public ResponseEntity<IncidentResponse> acknowledge(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                incidentService.acknowledgeIncident(id));
    }

    // Resolve incident
    @PatchMapping("/{id}/resolve")
    public ResponseEntity<IncidentResponse> resolve(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                incidentService.resolveIncident(id));
    }

    // Get incident statistics
    @GetMapping("/stats")
    public ResponseEntity<IncidentStatsResponse> getStats() {

        return ResponseEntity.ok(
                incidentService.getIncidentStats());
    }
}
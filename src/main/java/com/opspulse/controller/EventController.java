package com.opspulse.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.opspulse.dto.*;
import com.opspulse.service.EventService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/events")
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;

    // Receive event
    @PostMapping
    public ResponseEntity<EventIngestionResponse> ingestEvent(
            @Valid @RequestBody EventRequest request) {

        EventIngestionResponse response =
                eventService.ingestEvent(request);

        if (response.isDuplicate()) {

            return ResponseEntity.ok(response);
        }

        return ResponseEntity
                .status(HttpStatus.ACCEPTED)
                .body(response);
    }

    // Get recent events
    @GetMapping
    public ResponseEntity<List<EventResponse>> getRecentEvents() {

        return ResponseEntity.ok(
                eventService.getRecentEvents());
    }

    // Get event by ID
    @GetMapping("/{eventId}")
    public ResponseEntity<EventResponse> getEvent(
            @PathVariable String eventId) {

        return ResponseEntity.ok(
                eventService.getEvent(eventId));
    }

    // Get device event history
    @GetMapping("/device/{deviceId}")
    public ResponseEntity<List<EventResponse>> getDeviceEvents(
            @PathVariable String deviceId) {

        return ResponseEntity.ok(
                eventService.getDeviceEvents(deviceId));
    }
}
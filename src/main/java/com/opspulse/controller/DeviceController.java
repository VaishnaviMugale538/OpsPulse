package com.opspulse.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.opspulse.dto.*;
import com.opspulse.enums.DeviceStatus;
import com.opspulse.service.DeviceService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/devices")
@RequiredArgsConstructor
public class DeviceController {

    private final DeviceService deviceService;

    // Register device
    @PostMapping
    public ResponseEntity<DeviceResponse> registerDevice(
            @Valid @RequestBody DeviceRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(deviceService.registerDevice(request));
    }

    // Get all devices
    @GetMapping
    public ResponseEntity<List<DeviceResponse>> getAllDevices() {

        return ResponseEntity.ok(
                deviceService.getAllDevices());
    }

    // Get single device
    @GetMapping("/{deviceId}")
    public ResponseEntity<DeviceResponse> getDevice(
            @PathVariable String deviceId) {

        return ResponseEntity.ok(
                deviceService.getDevice(deviceId));
    }

    // Filter devices by status
    @GetMapping("/status/{status}")
    public ResponseEntity<List<DeviceResponse>> getByStatus(
            @PathVariable DeviceStatus status) {

        return ResponseEntity.ok(
                deviceService.getDevicesByStatus(status));
    }

    // Get device statistics
    @GetMapping("/stats")
    public ResponseEntity<DeviceStatsResponse> getStats() {

        return ResponseEntity.ok(
                deviceService.getDeviceStats());
    }
}
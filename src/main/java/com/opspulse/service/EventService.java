package com.opspulse.service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import com.opspulse.dto.EventIngestionResponse;
import com.opspulse.dto.EventRequest;
import com.opspulse.dto.EventResponse;
import com.opspulse.entity.Device;
import com.opspulse.entity.Event;
import com.opspulse.enums.DeviceStatus;
import com.opspulse.enums.EventType;
import com.opspulse.enums.ProcessingStatus;
import com.opspulse.enums.UpdateType;
import com.opspulse.exception.DuplicateResourceException;
import com.opspulse.exception.InvalidPayloadException;
import com.opspulse.exception.ResourceNotFoundException;
import com.opspulse.repository.DeviceRepository;
import com.opspulse.repository.EventRepository;
import com.opspulse.websocket.RealtimePublisher;

import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
@Service
@RequiredArgsConstructor
@Slf4j
public class EventService {

    private final EventRepository eventRepository;

    private final DeviceRepository deviceRepository;

    private final ObjectMapper objectMapper;
    private final RealtimePublisher realtimePublisher;
    // Receive and store incoming events
    @Transactional
    public EventIngestionResponse ingestEvent(
            EventRequest request) {

        String eventId = request.getEventId().trim();
        String deviceId = request.getDeviceId().trim();

        validatePayload(request);

        // Lock device record to prevent concurrent updates
        Device device = deviceRepository
                .findByDeviceIdForUpdate(deviceId)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Device not found: " + deviceId));

        // Check whether event already exists
        Optional<Event> existingEvent =
                eventRepository.findByEventId(eventId);

        if (existingEvent.isPresent()) {

            Event existing = existingEvent.get();

            // Reject reuse of an event ID with different data
            if (!existing.getDevice().getId()
                    .equals(device.getId())
                    || existing.getEventType()
                        != request.getEventType()
                    || !existing.getEventTimeStamp()
                        .equals(request.getTimestamp())
                    || !readPayload(existing.getPayload())
                        .equals(request.getPayload())) {

                throw new DuplicateResourceException(
                    "Event ID already used with different data");
            }

            log.info("Duplicate event ignored: {}", eventId);

            return new EventIngestionResponse(
                    "Event already received",
                    true,
                    mapToResponse(existing));
        }

        Instant now = Instant.now();

        Event event = new Event();

        event.setEventId(eventId);
        event.setDevice(device);
        event.setEventType(request.getEventType());
        event.setEventTimeStamp(request.getTimestamp());
        event.setReceiveAt(now);
        event.setPayload(request.getPayload().toString());
        event.setProcessingStatus(ProcessingStatus.PENDING);

        Event savedEvent;

        try {

            savedEvent = eventRepository.saveAndFlush(event);

        } catch (DataIntegrityViolationException ex) {

            throw new DuplicateResourceException(
                    "Event conflicts with existing data");
        }

        // Update device information
        updateDevice(device, request, now);

        deviceRepository.save(device);
        
        realtimePublisher.publish(

                "/topic/events",

                UpdateType.EVENT_RECEIVED,

                savedEvent.getEventId()
        );

        realtimePublisher.publish(

                "/topic/devices",

                UpdateType.DEVICE_UPDATED,

                device.getDeviceId()
        );
        log.info("Event accepted: {}, device: {}, type: {}",
                eventId,
                deviceId,
                request.getEventType());

        return new EventIngestionResponse(
                "Event accepted for processing",
                false,
                mapToResponse(savedEvent));
    }


 // Update device status and latest readings
 private void updateDevice(
         Device device,
         EventRequest request,
         Instant receivedAt) {

     // Detect device reconnection
     if (device.getStatus() == DeviceStatus.OFFLINE) {

         device.setConnectionCycle(
                 device.getConnectionCycle() + 1);

         log.info("Device connected or reconnected: {}",
                 device.getDeviceId());

         // Publish real-time reconnection update
         realtimePublisher.publish(
                 "/topic/devices",
                 UpdateType.DEVICE_RECONNECTED,
                 device.getDeviceId()
         );
     }

     device.setStatus(DeviceStatus.ONLINE);

     device.setOfflineSince(null);

     device.setLastSeenAt(receivedAt);

     Instant eventTime = request.getTimestamp();

     // Update latest event timestamp
     if (device.getLastEventTimestamp() == null
             || eventTime.isAfter(
                 device.getLastEventTimestamp())) {

         device.setLastEventTimestamp(eventTime);
     }

     // Update only newer temperature readings
     if (request.getEventType() == EventType.TEMPERATURE) {

         if (device.getLastTemperatureTimestamp() == null
                 || eventTime.isAfter(
                     device.getLastTemperatureTimestamp())) {

             double temperature = request.getPayload()
                     .get("temperature").asDouble();

             device.setLatestTemperature(temperature);

             device.setLastTemperatureTimestamp(eventTime);

         } else {

             log.info("Historical temperature event: {}",
                     request.getEventId());
         }
     }
 }

    // Validate event payload
    private void validatePayload(EventRequest request) {

        JsonNode payload = request.getPayload();

        if (payload == null || !payload.isObject()) {

            throw new InvalidPayloadException(
                    "Payload must be a JSON object");
        }

        if (payload.toString().length() > 10000) {

            throw new InvalidPayloadException(
                    "Payload exceeds allowed size");
        }

        if (request.getTimestamp()
                .isAfter(Instant.now().plusSeconds(300))) {

            throw new InvalidPayloadException(
                    "Event timestamp is too far in the future");
        }

        switch (request.getEventType()) {

            case TEMPERATURE:

                JsonNode temperature =
                        payload.get("temperature");

                if (temperature == null
                        || !temperature.isNumber()
                        || !Double.isFinite(
                            temperature.asDouble())) {

                    throw new InvalidPayloadException(
                        "Temperature must be a valid number");
                }

                break;

            case HUMIDITY:

                JsonNode humidity = payload.get("humidity");

                if (humidity == null
                        || !humidity.isNumber()
                        || !Double.isFinite(humidity.asDouble())
                        || humidity.asDouble() < 0
                        || humidity.asDouble() > 100) {

                    throw new InvalidPayloadException(
                        "Humidity must be between 0 and 100");
                }

                break;

            case ERROR:

                JsonNode message = payload.get("message");

                if (message == null
                        || !message.isTextual()
                        || message.asText().isBlank()) {

                    throw new InvalidPayloadException(
                        "Error message is required");
                }

                break;

            case HEARTBEAT:

                // Empty JSON object is allowed
                break;
        }
    }

    // Get recent events
    @Transactional(readOnly = true)
    public List<EventResponse> getRecentEvents() {

        return eventRepository
                .findTop50ByOrderByReceiveAtDesc()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Get event by event ID
    @Transactional(readOnly = true)
    public EventResponse getEvent(String eventId) {

        Event event = eventRepository
                .findByEventId(eventId)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Event not found: " + eventId));

        return mapToResponse(event);
    }

    // Get events belonging to a device
    @Transactional(readOnly = true)
    public List<EventResponse> getDeviceEvents(
            String deviceId) {

        if (!deviceRepository.existsByDeviceId(deviceId)) {

            throw new ResourceNotFoundException(
                    "Device not found: " + deviceId);
        }

        return eventRepository
                .findTop50ByDevice_DeviceIdOrderByEventTimeStampDesc(
                        deviceId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Convert stored JSON string into JsonNode
    
    private JsonNode readPayload(String payload) {
        try {
            return objectMapper.readTree(payload);
        } catch (JacksonException ex) {
            throw new IllegalStateException(
                    "Stored event payload is invalid", ex);
        }
    }
    // Convert entity to response DTO
    private EventResponse mapToResponse(Event event) {

        return new EventResponse(
                event.getId(),
                event.getEventId(),
                event.getDevice().getDeviceId(),
                event.getEventType(),
                event.getEventTimeStamp(),
                event.getReceiveAt(),
                readPayload(event.getPayload()),
                event.getProcessingStatus(),
                event.getRetryCount());
    }
}
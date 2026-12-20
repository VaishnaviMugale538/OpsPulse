package com.opspulse.service;

import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.opspulse.entity.Event;
import com.opspulse.enums.ProcessingStatus;
import com.opspulse.enums.UpdateType;
import com.opspulse.exception.ResourceNotFoundException;
import com.opspulse.repository.EventRepository;
import com.opspulse.websocket.RealtimePublisher;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class EventProcessorService {

    private final EventRepository eventRepository;

    private final RuleEngineService ruleEngineService;
    private final RealtimePublisher realtimePublisher;
    @Value("${opspulse.processing.max-retries:5}")
    private int maxRetries;

    @Value("${opspulse.processing.simulate-failure:false}")
    private boolean simulateFailure;

    @Transactional
    public void processEvent(Long eventId) {

        Event event = eventRepository
                .findByIdForUpdate(eventId)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Event not found: " + eventId));

        // Avoid processing an already completed event
        if (event.getProcessingStatus()
                == ProcessingStatus.PROCCESSED) {

            return;
        }

        // Stop after maximum failed attempts
        if (event.getRetryCount() >= maxRetries) {

            return;
        }

        // Check whether failed event is ready for retry
        if (event.getProcessingStatus()
                == ProcessingStatus.FAILED
                && event.getNextRetryAt() != null
                && event.getNextRetryAt()
                        .isAfter(Instant.now())) {

            return;
        }

        log.info("Processing event: {}",
                event.getEventId());

        // Simulate failure for local testing
        if (simulateFailure) {

            throw new IllegalStateException(
                    "Simulated processing failure");
        }

        // Evaluate event against rules
        ruleEngineService.evaluateEvent(event);

        // Mark event as successfully processed
        event.setProcessingStatus(
                ProcessingStatus.PROCCESSED);

        event.setProcessedAt(Instant.now());

        event.setErrorMessage(null);

        event.setNextRetryAt(null);

        eventRepository.save(event);
        realtimePublisher.publish(

                "/topic/events",

                UpdateType.EVENT_PROCESSED,

                event.getEventId()
        );

        log.info("Event processed successfully: {}",
                event.getEventId());
    }
}
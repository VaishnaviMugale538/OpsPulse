package com.opspulse.schedular;

import java.time.Instant;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.opspulse.entity.Event;
import com.opspulse.enums.ProcessingStatus;
import com.opspulse.repository.EventRepository;
import com.opspulse.service.EventProcessorService;
import com.opspulse.service.EventFailureService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class EventProcessingScheduler {

    private final EventRepository eventRepository;

    private final EventProcessorService eventProcessorService;

    private final EventFailureService eventFailureService;

    @Value("${opspulse.processing.enabled:true}")
    private boolean processingEnabled;

    @Value("${opspulse.processing.max-retries:5}")
    private int maxRetries;

    @Scheduled(
        fixedDelayString =
            "${opspulse.processing.interval-ms:5000}"
    )
    public void processPendingEvents() {

        if (!processingEnabled) {
            return;
        }

        // Retrieve pending events
        List<Event> pendingEvents =
                eventRepository
                    .findTop100ByProcessingStatusOrderByReceiveAtAsc(
                        ProcessingStatus.PENDING);

        if (!pendingEvents.isEmpty()) {

            log.info("Processing {} pending events",
                    pendingEvents.size());
        }

        for (Event event : pendingEvents) {

            processSafely(event.getId());
        }

        // Retrieve failed events eligible for retry
        List<Event> failedEvents =
                eventRepository
                    .findTop100ByProcessingStatusAndRetryCountLessThanAndNextRetryAtLessThanEqualOrderByNextRetryAtAsc(
                        ProcessingStatus.FAILED,
                        maxRetries,
                        Instant.now());

        for (Event event : failedEvents) {

            processSafely(event.getId());
        }
    }

    private void processSafely(Long eventId) {

        try {

            eventProcessorService.processEvent(eventId);

        } catch (Exception ex) {

            log.error(
                "Processing failed for event ID: {}",
                eventId,
                ex
            );

            try {

                eventFailureService.recordFailure(
                        eventId,
                        ex.getMessage());

            } catch (Exception failureEx) {

                log.error(
                    "Could not record failure for event ID: {}",
                    eventId,
                    failureEx
                );
            }
        }
    }
}
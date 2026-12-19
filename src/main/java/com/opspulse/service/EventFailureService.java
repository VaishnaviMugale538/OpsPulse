package com.opspulse.service;

import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.opspulse.entity.Event;
import com.opspulse.enums.ProcessingStatus;
import com.opspulse.repository.EventRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class EventFailureService {

    private final EventRepository eventRepository;

    @Value("${opspulse.processing.max-retries:5}")
    private int maxRetries;

    @Transactional
    public void recordFailure(
            Long eventId,
            String errorMessage) {

        Event event = eventRepository
                .findByIdForUpdate(eventId)
                .orElse(null);

        if (event == null) {
            return;
        }

        // Do not overwrite a successful result
        if (event.getProcessingStatus()
                == ProcessingStatus.PROCCESSED) {

            return;
        }

        if (event.getRetryCount() >= maxRetries) {
            return;
        }

        int retryCount = event.getRetryCount() + 1;

        event.setRetryCount(retryCount);

        event.setProcessingStatus(
                ProcessingStatus.FAILED);

        event.setErrorMessage(errorMessage);

        if (retryCount < maxRetries) {

            long delaySeconds = Math.min(
                    300L,
                    5L * (1L << Math.min(retryCount - 1, 6)));

            event.setNextRetryAt(
                    Instant.now().plusSeconds(delaySeconds));

            log.warn(
                "Event {} failed. Attempt: {}. Retry in {} seconds",
                event.getEventId(),
                retryCount,
                delaySeconds
            );

        } else {

            event.setNextRetryAt(null);

            log.error(
                "Event {} reached maximum failed attempts",
                event.getEventId()
            );
        }

        eventRepository.save(event);
    }
}
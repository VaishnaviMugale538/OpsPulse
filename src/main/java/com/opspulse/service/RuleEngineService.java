package com.opspulse.service;

import org.springframework.stereotype.Service;

import com.opspulse.entity.Event;

import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
public class RuleEngineService {

    public void evaluateEvent(Event event) {

        log.info(
            "Evaluating event: {}, type: {}",
            event.getEventId(),
            event.getEventType()
        );

        // Actual rule evaluation will be
        // implemented in Step 7.
    }
}
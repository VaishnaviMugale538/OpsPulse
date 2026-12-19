package com.opspulse.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;

import com.opspulse.entity.Event;
import com.opspulse.entity.Rule;
import com.opspulse.enums.EventType;
import com.opspulse.repository.RuleRepository;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
@Slf4j
public class RuleEngineService {

    private final RuleRepository ruleRepository;

    private final IncidentService incidentService;

    private final ObjectMapper objectMapper;

    @Transactional(propagation = Propagation.MANDATORY)
    public void evaluateEvent(Event event) {

        List<Rule> rules =
                ruleRepository.findByEnabledTrue();

        JsonNode payload = readPayload(event.getPayload());

        log.info("Evaluating event: {}, enabled rules: {}",
                event.getEventId(),
                rules.size());

        for (Rule rule : rules) {

            switch (rule.getRuleType()) {

                case TEMPERATURE_THRESHOLD:

                    evaluateTemperatureRule(
                            event, rule, payload);

                    break;

                case EVENT_TYPE:

                    evaluateEventTypeRule(event, rule);

                    break;

                case DEVICE_OFFLINE:

                    // Offline rules will be evaluated
                    // by a scheduler in Step 9.

                    break;
            }
        }
    }

    // Temperature threshold evaluation
    private void evaluateTemperatureRule(
            Event event,
            Rule rule,
            JsonNode payload) {

        if (event.getEventType()
                != EventType.TEMPERATURE) {

            return;
        }

        double temperature =
                payload.get("temperature").asDouble();

        double threshold = rule.getThreshold();

        if (temperature > threshold) {

            String description =
                    "Temperature " + temperature
                    + "°C exceeded threshold "
                    + threshold + "°C";

            log.warn(
                "Rule matched: {}, event: {}, temperature: {}",
                rule.getName(),
                event.getEventId(),
                temperature
            );

            incidentService.createOrUpdateIncident(
                    event.getDevice(),
                    rule,
                    event,
                    description);

        } else {

            log.info(
                "Rule not matched: {}, temperature: {}, threshold: {}",
                rule.getName(),
                temperature,
                threshold
            );
        }
    }

    // Event type evaluation
    private void evaluateEventTypeRule(
            Event event, Rule rule) {

        if (event.getEventType()
                == rule.getTargetEventType()) {

            String description =
                    "Device generated event type: "
                    + event.getEventType()
                    + ", payload: "
                    + event.getPayload();

            log.warn(
                "Event type rule matched: {}, event: {}",
                rule.getName(),
                event.getEventId()
            );

            incidentService.createOrUpdateIncident(
                    event.getDevice(),
                    rule,
                    event,
                    description);

        } else {

            log.info(
                "Event type rule not matched: {}, event: {}",
                rule.getName(),
                event.getEventId()
            );
        }
    }

    // Parse stored JSON payload
    private JsonNode readPayload(String payload) {

        try {

            return objectMapper.readTree(payload);

        } catch (JacksonException ex) {

            throw new IllegalStateException(
                    "Stored event payload is invalid", ex);
        }
    }
}
package com.opspulse.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.opspulse.dto.*;
import com.opspulse.entity.Rule;
import com.opspulse.exception.*;
import com.opspulse.repository.RuleRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class RuleService {

    private final RuleRepository ruleRepository;

    // Create rule
    @Transactional
    public RuleResponse createRule(RuleRequest request) {

        validateRule(request);

        Rule rule = new Rule();

        updateFields(rule, request);

        Rule savedRule = ruleRepository.save(rule);

        log.info("Rule created: {}, type: {}",
                savedRule.getId(),
                savedRule.getRuleType());

        return mapToResponse(savedRule);
    }

    // Get all rules
    @Transactional(readOnly = true)
    public List<RuleResponse> getAllRules() {

        return ruleRepository.findAll()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    // Get rule by ID
    @Transactional(readOnly = true)
    public RuleResponse getRule(Long id) {

        return mapToResponse(findRule(id));
    }

    // Update rule
    @Transactional
    public RuleResponse updateRule(
            Long id, RuleRequest request) {

        validateRule(request);

        Rule rule = findRule(id);

        updateFields(rule, request);

        log.info("Rule updated: {}", id);

        return mapToResponse(ruleRepository.save(rule));
    }

    // Enable or disable rule
    @Transactional
    public RuleResponse updateRuleStatus(
            Long id, boolean enabled) {

        Rule rule = findRule(id);

        rule.setEnabled(enabled);

        log.info("Rule {} enabled: {}", id, enabled);

        return mapToResponse(ruleRepository.save(rule));
    }

    // Find rule
    private Rule findRule(Long id) {

        return ruleRepository.findById(id)
                .orElseThrow(() ->
                    new ResourceNotFoundException(
                        "Rule not found: " + id));
    }

    // Validate rule configuration
    private void validateRule(RuleRequest request) {

        switch (request.getRuleType()) {

            case TEMPERATURE_THRESHOLD:

                if (request.getThreshold() == null
                        || !Double.isFinite(
                            request.getThreshold())) {

                    throw new InvalidPayloadException(
                        "Valid temperature threshold is required");
                }

                break;

            case DEVICE_OFFLINE:

                if (request.getOfflineDurationSeconds() == null
                        || request.getOfflineDurationSeconds() < 5) {

                    throw new InvalidPayloadException(
                        "Offline duration must be at least 5 seconds");
                }

                break;

            case EVENT_TYPE:

                if (request.getTargetEventType() == null) {

                    throw new InvalidPayloadException(
                        "Target event type is required");
                }

                break;
        }
    }

    // Copy request fields into entity
    private void updateFields(
            Rule rule, RuleRequest request) {

        rule.setName(request.getName().trim());
        rule.setDescription(request.getDescription());
        rule.setRuleType(request.getRuleType());

        // Clear fields unrelated to the selected rule type
        rule.setThreshold(null);
        rule.setOffLineDurationSeconds(null);
        rule.setTargetEventType(null);

        switch (request.getRuleType()) {

            case TEMPERATURE_THRESHOLD:
                rule.setThreshold(request.getThreshold());
                break;

            case DEVICE_OFFLINE:
                rule.setOffLineDurationSeconds(
                        request.getOfflineDurationSeconds());
                break;

            case EVENT_TYPE:
                rule.setTargetEventType(
                        request.getTargetEventType());
                break;
        }

        rule.setOperationEmail(request.getOperatorEmail());
        rule.setEnabled(request.isEnabled());
    }

    // Convert entity to DTO
    private RuleResponse mapToResponse(Rule rule) {

        return new RuleResponse(
                rule.getId(),
                rule.getName(),
                rule.getDescription(),
                rule.getRuleType(),
                rule.getThreshold(),
                rule.getOffLineDurationSeconds(),
                rule.getTargetEventType(),
                rule.getOperationEmail(),
                rule.isEnabled(),
                rule.getCreatedAt()
        );
    }
}
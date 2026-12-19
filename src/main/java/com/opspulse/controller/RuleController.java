package com.opspulse.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.opspulse.dto.*;
import com.opspulse.service.RuleService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/rules")
@RequiredArgsConstructor
public class RuleController {

    private final RuleService ruleService;

    // Create rule
    @PostMapping
    public ResponseEntity<RuleResponse> createRule(
            @Valid @RequestBody RuleRequest request) {

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(ruleService.createRule(request));
    }

    // Get all rules
    @GetMapping
    public ResponseEntity<List<RuleResponse>> getAllRules() {

        return ResponseEntity.ok(
                ruleService.getAllRules());
    }

    // Get rule by ID
    @GetMapping("/{id}")
    public ResponseEntity<RuleResponse> getRule(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                ruleService.getRule(id));
    }

    // Update rule
    @PutMapping("/{id}")
    public ResponseEntity<RuleResponse> updateRule(
            @PathVariable Long id,
            @Valid @RequestBody RuleRequest request) {

        return ResponseEntity.ok(
                ruleService.updateRule(id, request));
    }

    // Enable or disable rule
    @PatchMapping("/{id}/status")
    public ResponseEntity<RuleResponse> updateStatus(
            @PathVariable Long id,
            @RequestParam boolean enabled) {

        return ResponseEntity.ok(
                ruleService.updateRuleStatus(id, enabled));
    }
}
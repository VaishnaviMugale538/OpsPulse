package com.opspulse.dto;

import java.time.Instant;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.opspulse.dto.DashboardResponse;
import com.opspulse.enums.*;
import com.opspulse.repository.*;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final DeviceRepository deviceRepository;

    private final EventRepository eventRepository;

    private final RuleRepository ruleRepository;

    private final IncidentRepository incidentRepository;

    private final NotificationRepository notificationRepository;

    @Transactional(readOnly = true)
    public DashboardResponse getDashboardStats() {

        DashboardResponse response =
                new DashboardResponse();

        // Device statistics

        response.setTotalDevices(
                deviceRepository.count());

        response.setOnlineDevices(
                deviceRepository.countByStatus(
                    DeviceStatus.ONLINE));

        response.setOfflineDevices(
                deviceRepository.countByStatus(
                    DeviceStatus.OFFLINE));

        // Event statistics

        response.setTotalEvents(
                eventRepository.count());

        response.setPendingEvents(
                eventRepository.countByProcessingStatus(
                    ProcessingStatus.PENDING));

        response.setProcessedEvents(
                eventRepository.countByProcessingStatus(
                    ProcessingStatus.PROCCESSED));

        response.setFailedEvents(
                eventRepository.countByProcessingStatus(
                    ProcessingStatus.FAILED));

        // Rule statistics

        response.setEnabledRules(
                ruleRepository.countByEnabledTrue());

        // Incident statistics

        response.setTotalIncidents(
                incidentRepository.count());

        response.setOpenIncidents(
                incidentRepository.countByStatus(
                    IncidentStatus.OPEN));

        response.setAcknowledgedIncidents(
                incidentRepository.countByStatus(
                    IncidentStatus.ACKNOWLEDEGED));

        response.setResolvedIncidents(
                incidentRepository.countByStatus(
                    IncidentStatus.RESOLVED));

        // Notification statistics

        response.setTotalNotifications(
                notificationRepository.count());

        response.setPendingNotifications(
                notificationRepository.countByNotificationStatus(
                    NotificationStatus.PENDING));

        response.setSentNotifications(
                notificationRepository.countByNotificationStatus(
                    NotificationStatus.SENT));

        response.setFailedNotifications(
                notificationRepository.countByNotificationStatus(
                    NotificationStatus.FAILED));

        response.setTimestamp(Instant.now());

        return response;
    }
}
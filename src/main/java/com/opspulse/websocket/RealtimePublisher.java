package com.opspulse.websocket;

import java.time.Instant;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import com.opspulse.dto.RealtimeUpdate;
import com.opspulse.enums.UpdateType;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class RealtimePublisher {

    private final ApplicationEventPublisher
            applicationEventPublisher;

    public void publish(
            String topic,
            UpdateType type,
            String resourceId) {

        RealtimeUpdate update = new RealtimeUpdate(

                topic,

                type,

                resourceId,

                Instant.now()
        );

        applicationEventPublisher.publishEvent(update);
    }
}
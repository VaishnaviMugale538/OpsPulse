package com.opspulse.websocket;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import com.opspulse.dto.RealtimeUpdate;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class RealtimeUpdateListener {

    private final SimpMessagingTemplate messagingTemplate;

    @TransactionalEventListener(
        phase = TransactionPhase.AFTER_COMMIT
    )
    public void handleUpdate(RealtimeUpdate update) {

        try {

            messagingTemplate.convertAndSend(

                    update.getTopic(),

                    update
            );

            // Notify dashboard to refresh statistics
            messagingTemplate.convertAndSend(

                    "/topic/dashboard",

                    update
            );

            log.debug(
                "WebSocket update published: {}, resource: {}",
                update.getType(),
                update.getResourceId()
            );

        } catch (Exception ex) {

            log.error(
                "WebSocket broadcast failed: {}",
                update.getResourceId(),
                ex
            );
        }
    }
}
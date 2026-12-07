package com.sentineltwin.service;

import com.sentineltwin.dto.AlertDtos.RealtimeMessage;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Service
public class RealtimePublisher {

    public static final String ALERT_TOPIC = "/topic/alerts";
    public static final String ROOM_TOPIC = "/topic/rooms";

    private final SimpMessagingTemplate messagingTemplate;

    public RealtimePublisher(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void publishAfterCommit(RealtimeMessage message) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    send(message);
                }
            });
        } else {
            send(message);
        }
    }

    private void send(RealtimeMessage message) {
        messagingTemplate.convertAndSend(ALERT_TOPIC, message);
        if (message.room() != null) {
            messagingTemplate.convertAndSend(ROOM_TOPIC, message);
        }
    }
}

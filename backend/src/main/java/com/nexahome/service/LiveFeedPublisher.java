package com.nexahome.service;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

// Sends updates to /topic/homes/{homeId}/{readings|devices|alerts}
@Component
public class LiveFeedPublisher {
    private final SimpMessagingTemplate messaging;

    public LiveFeedPublisher(SimpMessagingTemplate messaging) {
        this.messaging = messaging;
    }

    public void publishReading(String homeId, Object payload) {
        publish(homeId, "readings", payload);
    }

    public void publishDeviceStatus(String homeId, Object payload) {
        publish(homeId, "devices", payload);
    }

    public void publishAlert(String homeId, Object payload) {
        publish(homeId, "alerts", payload);
    }

    public void publishToUser(String userId, Object payload) {
        messaging.convertAndSend("/topic/users/" + userId + "/readings", payload);
    }

    private void publish(String homeId, String channel, Object payload) {
        messaging.convertAndSend("/topic/homes/" + homeId + "/" + channel, payload);
    }
}

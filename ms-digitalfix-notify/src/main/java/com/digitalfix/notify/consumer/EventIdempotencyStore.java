package com.digitalfix.notify.consumer;

import org.springframework.stereotype.Component;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class EventIdempotencyStore {
    private final Set<String> processed = ConcurrentHashMap.newKeySet();

    public boolean alreadyProcessed(String eventId) {
        return eventId != null && processed.contains(eventId);
    }

    public void markProcessed(String eventId) {
        if (eventId != null) {
            processed.add(eventId);
        }
    }
}

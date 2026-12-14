package com.nexahome.observer;

import com.nexahome.dto.SensorReading;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class SensorHubTest {
    private SensorReading sample() {
        return new SensorReading("h1", "d1", "r1", "temperature", 23, "C", Instant.now());
    }

    @Test
    void attachIsIdempotentAndDetachStopsNotifications() {
        SensorHub hub = new SensorHub();
        AtomicInteger calls = new AtomicInteger();
        SensorObserver observer = ignored -> calls.incrementAndGet();
        hub.attach(observer);
        hub.attach(observer);
        hub.notifyObservers(sample());
        assertEquals(1, calls.get());
        hub.detach(observer);
        hub.notifyObservers(sample());
        assertEquals(1, calls.get());
    }

    @Test
    void oneFailingObserverDoesNotPreventOtherObservers() {
        SensorHub hub = new SensorHub();
        AtomicInteger calls = new AtomicInteger();
        hub.attach(ignored -> { throw new IllegalStateException("test failure"); });
        hub.attach(ignored -> calls.incrementAndGet());
        assertDoesNotThrow(() -> hub.notifyObservers(sample()));
        assertEquals(1, calls.get());
    }

    @Test
    void rejectsNullObserverAndReading() {
        SensorHub hub = new SensorHub();
        assertThrows(NullPointerException.class, () -> hub.attach(null));
        assertThrows(NullPointerException.class, () -> hub.notifyObservers(null));
    }
}


package com.nexahome.observer;

import com.nexahome.dto.SensorReading;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class SensorHub implements SensorSubject {
    private static final Logger log = LoggerFactory.getLogger(SensorHub.class);

    private final List<SensorObserver> observers =
            new CopyOnWriteArrayList<>();

    @Override
    public void attach(SensorObserver observer) {

        Objects.requireNonNull(
                observer,
                "Observer cannot be null"
        );

        if (!observers.contains(observer)) {
            observers.add(observer);
        }
    }

    @Override
    public void detach(SensorObserver observer) {

        if (observer != null) {
            observers.remove(observer);
        }
    }

    @Override
    public void notifyObservers(SensorReading reading) {

        Objects.requireNonNull(
                reading,
                "Sensor reading cannot be null"
        );

        for (SensorObserver observer : observers) {

            try {
                observer.onReading(reading);

            } catch (RuntimeException e) {
                log.error("Sensor observer {} failed", observer.getClass().getName(), e);
            }
        }
    }
}

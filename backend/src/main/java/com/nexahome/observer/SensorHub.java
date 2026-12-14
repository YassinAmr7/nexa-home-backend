
package com.nexahome.observer;

import com.nexahome.dto.SensorReading;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class SensorHub implements SensorSubject {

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

                System.err.println(
                        "Observer failed: " + e.getMessage()
                );
            }
        }
    }
}

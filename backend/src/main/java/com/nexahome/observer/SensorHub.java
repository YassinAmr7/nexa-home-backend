package com.nexahome.observer;

import com.nexahome.dto.SensorReading;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class SensorHub implements SensorSubject {
    private final List<SensorObserver> observers = new CopyOnWriteArrayList<>();

    @Override
    public void attach(SensorObserver observer) {
        observers.add(observer);
    }

    @Override
    public void detach(SensorObserver observer) {
        observers.remove(observer);
    }

    @Override
    public void notifyObservers(SensorReading reading) {
        for (SensorObserver o : observers) {
            try {
                o.onReading(reading);
            } catch (RuntimeException e) {
                System.err.println("Observer failed: " + e.getMessage());
            }
        }
    }
}
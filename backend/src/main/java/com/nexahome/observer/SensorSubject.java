package com.nexahome.observer;

import com.nexahome.dto.SensorReading;

// Observer pattern (Basma)
public interface SensorSubject {
    void attach(SensorObserver observer);

    void detach(SensorObserver observer);

    void notifyObservers(SensorReading reading);
}

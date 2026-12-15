package com.nexahome.observer;

import com.nexahome.dto.SensorReading;

// Observer pattern (Basma)
public interface SensorObserver {
    void onReading(SensorReading reading);
}

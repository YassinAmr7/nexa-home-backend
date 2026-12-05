package com.nexahome.vendor;

// Simulated ThermaCore AC SDK - temperatures in tenths of a degree
public class ThermaCoreUnit {
    private final String serial;
    private boolean active;
    private int targetCelsiusX10 = 240;
    private int ambientCelsiusX10 = 260;

    public ThermaCoreUnit(String serial) {
        this.serial = serial;
    }

    public void activate(boolean on) {
        active = on;
    }

    public boolean isActive() {
        return active;
    }

    public void setTargetCelsiusX10(int value) {
        if (value < 160 || value > 300) {
            throw new IllegalArgumentException("ThermaCore target must be 160-300 (16.0-30.0 C), got " + value);
        }
        targetCelsiusX10 = value;
    }

    public int getTargetCelsiusX10() {
        return targetCelsiusX10;
    }

    public int pollTemp() {
        return ambientCelsiusX10;
    }

    public int getPowerDrawWatts() {
        if (!active) {
            return 2;
        }
        return ambientCelsiusX10 > targetCelsiusX10 ? 1100 : 180;
    }

    public String getSerial() {
        return serial;
    }

    public void simulateAmbientX10(int value) {
        ambientCelsiusX10 = value;
    }
}

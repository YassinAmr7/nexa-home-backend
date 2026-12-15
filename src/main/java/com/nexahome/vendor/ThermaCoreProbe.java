package com.nexahome.vendor;

// Simulated ThermaCore temperature probe SDK
public class ThermaCoreProbe {
    private final String serial;
    private boolean awake = true;
    private int ambientCelsiusX10 = 250;

    public ThermaCoreProbe(String serial) {
        this.serial = serial;
    }

    public void wake() {
        awake = true;
    }

    public void sleep() {
        awake = false;
    }

    public boolean isAwake() {
        return awake;
    }

    public int pollTemp() {
        return ambientCelsiusX10;
    }

    public String getSerial() {
        return serial;
    }

    public void simulateAmbientX10(int value) {
        ambientCelsiusX10 = value;
    }
}

package com.nexahome.vendor;

// Simulated VoltHome temperature/humidity sensor SDK - meter reads milliwatts
public class VoltHomeSensorApi {
    private static final long METER_MILLIWATTS = 300;

    private final String serial;
    private boolean running = true;
    private double tempC = 24.0;
    private double humidity = 45.0;

    public VoltHomeSensorApi(String serial) {
        this.serial = serial;
    }

    public void start() {
        running = true;
    }

    public void stop() {
        running = false;
    }

    public boolean isRunning() {
        return running;
    }

    public double getTempC() {
        return tempC;
    }

    public double getHumidity() {
        return humidity;
    }

    public long readMeter() {
        return METER_MILLIWATTS;
    }

    public String getSerial() {
        return serial;
    }

    public void simulateTempC(double value) {
        tempC = value;
    }

    public void simulateHumidity(double value) {
        humidity = value;
    }
}

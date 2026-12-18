package com.nexahome.vendor;

// Simulated VoltHome bulb SDK - brightness is 0.0-1.0, meter reads milliwatts
public class VoltHomeBulbApi {
    private static final long STANDBY_MILLIWATTS = 300;

    private final String serial;
    private final long ratedMilliwatts;
    private boolean on;
    private double dim = 1.0;

    public VoltHomeBulbApi(String serial, long ratedMilliwatts) {
        this.serial = serial;
        this.ratedMilliwatts = ratedMilliwatts;
    }

    public void switchOn() {
        on = true;
    }

    public void switchOff() {
        on = false;
    }

    public boolean isOn() {
        return on;
    }

    public void setDim(double value) {
        if (value < 0 || value > 1) {
            throw new IllegalArgumentException("VoltHome dim must be 0.0-1.0, got " + value);
        }
        dim = value;
    }

    public double getDim() {
        return dim;
    }

    public long readMeter() {
        return on ? Math.round(ratedMilliwatts * dim) : STANDBY_MILLIWATTS;
    }

    public long getRatedMilliwatts() {
        return ratedMilliwatts;
    }

    public String getSerial() {
        return serial;
    }
}

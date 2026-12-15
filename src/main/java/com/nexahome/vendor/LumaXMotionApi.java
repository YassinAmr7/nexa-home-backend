package com.nexahome.vendor;

// Simulated LumaX motion sensor SDK
public class LumaXMotionApi {
    private final String serial;
    private boolean armed = true;
    private boolean motion;
    private int batteryByte = 255;

    public LumaXMotionApi(String serial) {
        this.serial = serial;
    }

    public void arm() {
        armed = true;
    }

    public void disarm() {
        armed = false;
        motion = false;
    }

    public boolean isArmed() {
        return armed;
    }

    public boolean motionDetected() {
        return armed && motion;
    }

    public int getBatteryByte() {
        return batteryByte;
    }

    public String getSerial() {
        return serial;
    }

    public void simulateMotion(boolean detected) {
        motion = detected;
    }

    public void simulateBatteryByte(int value) {
        batteryByte = Math.max(0, Math.min(255, value));
    }
}

package com.nexahome.exception;

public class DeviceUnavailableException extends ConflictException {
    public DeviceUnavailableException(String deviceName, String reason) {
        super("DEVICE_UNAVAILABLE", deviceName + ": " + reason);
    }
}

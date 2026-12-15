package com.nexahome.command;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.enums.DeviceStatus;

/** Turns one device off and remembers whether it was on. */
public class TurnOffCommand implements DeviceCommand {
    private final ManagedDevice device;
    private boolean wasOn;

    public TurnOffCommand(ManagedDevice device) { this.device = device; }

    @Override
    public void execute() {
        wasOn = device.getStatus() == DeviceStatus.ONLINE;
        device.turnOff();
    }

    @Override
    public void undo() {
        if (wasOn && device.getStatus() == DeviceStatus.OFF) device.turnOn();
    }

    @Override
    public String describe() { return "turn off " + device.getName(); }
}

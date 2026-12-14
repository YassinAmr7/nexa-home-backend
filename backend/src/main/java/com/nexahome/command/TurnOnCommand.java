package com.nexahome.command;

import com.nexahome.adapter.ManagedDevice;
import com.nexahome.enums.DeviceStatus;

public class TurnOnCommand implements DeviceCommand {
    private final ManagedDevice device;
    private boolean wasOff;

    public TurnOnCommand(ManagedDevice device) { this.device = device; }

    @Override
    public void execute() {
        wasOff = device.getStatus() == DeviceStatus.OFF;
        device.turnOn();
    }

    @Override
    public void undo() {
        if (wasOff && device.getStatus() == DeviceStatus.ONLINE) device.turnOff();
    }

    @Override
    public String describe() { return "turn on " + device.getName(); }
}

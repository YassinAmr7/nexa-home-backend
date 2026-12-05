package com.nexahome.proxy;

import com.nexahome.command.DeviceCommand;

// Proxy pattern subject (Adam)
public interface DeviceController {
    void execute(String userId, DeviceCommand command, String deviceId);
}

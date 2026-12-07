package com.nexahome.proxy;

import java.util.Collection;

import com.nexahome.command.DeviceCommand;

// Proxy pattern subject (Adam)
public interface DeviceController {
    void execute(String userId, DeviceCommand command, String deviceId);

    void executeAll(String userId, DeviceCommand command, Collection<String> deviceIds);
}

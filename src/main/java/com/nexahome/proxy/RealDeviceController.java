package com.nexahome.proxy;

import java.util.Collection;

import com.nexahome.command.DeviceCommand;

// Proxy pattern real subject (Adam)
class RealDeviceController implements DeviceController {
    @Override
    public void execute(String userId, DeviceCommand command, String deviceId) {
        command.execute();
    }

    @Override
    public void executeAll(String userId, DeviceCommand command, Collection<String> deviceIds) {
        command.execute();
    }
}

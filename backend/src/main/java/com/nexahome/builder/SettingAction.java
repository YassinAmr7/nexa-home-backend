package com.nexahome.builder;

import com.nexahome.service.DeviceRegistry;

public class SettingAction implements RuleAction{
        private final DeviceRegistry devices;
        private final String deviceId;
        private final String key;
        private final Object value;

        public SettingAction(DeviceRegistry devices, String deviceId, String key, Object value) {
            this.devices = devices;
            this.deviceId = deviceId;
            this.key = key;
            this.value = value;
        }

        @Override
        public void execute() {
            devices.require(deviceId).applySetting(key, value);
        }

}

package com.nexahome.builder;
import com.nexahome.service.DeviceRegistry;
import com.nexahome.adapter.SmartDevice;

public class StateCondition implements ICondition{
    private final DeviceRegistry devices;
    private final String deviceId;
    private final String metric;
    private final Operator operator;
    private final double value;

    public StateCondition(DeviceRegistry devices, String deviceId, String metric, Operator operator, double value) {
        this.devices = devices;
        this.deviceId = deviceId;
        this.metric = metric;
        this.operator = operator;
        this.value = value;
    }

    @Override
    public boolean isMet() {
        SmartDevice device = devices.require(deviceId);
        Object reading = device.getReadings().get(metric);
        if (!(reading instanceof Number n)) {
            return false;
        }
        return operator.test(n.doubleValue(), value);
    }
}

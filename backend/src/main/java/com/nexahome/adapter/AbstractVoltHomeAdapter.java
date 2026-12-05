package com.nexahome.adapter;

import java.util.Map;

import com.nexahome.enums.DeviceKind;
import com.nexahome.enums.Vendor;
import com.nexahome.factory.DeviceSpec;
import com.nexahome.vendor.VoltHomeClient;

// Shared code for VoltHome devices (JSON commands, mW -> W)
abstract class AbstractVoltHomeAdapter extends AbstractDeviceAdapter {
    protected final VoltHomeClient client;

    protected AbstractVoltHomeAdapter(DeviceSpec spec, DeviceKind kind, VoltHomeClient client) {
        super(spec, Vendor.VOLTHOME, kind);
        this.client = client;
    }

    @Override
    protected void vendorTurnOn() {
        command("{\"cmd\":\"relay\",\"state\":\"on\"}");
    }

    @Override
    protected void vendorTurnOff() {
        command("{\"cmd\":\"relay\",\"state\":\"off\"}");
    }

    @Override
    protected boolean isVendorOn() {
        return status().relayOn();
    }

    @Override
    protected double vendorPowerWatts() {
        return client.readMeter() / 1000.0;
    }

    protected VoltHomeStatus status() {
        return command("{\"cmd\":\"status\"}");
    }

    protected VoltHomeStatus command(String json) {
        return VoltHomeStatus.parse(client.send(json)).orThrow();
    }

    @Override
    protected Map<String, String> vendorSnapshot() {
        return Map.of();
    }

    @Override
    protected void vendorRestore(Map<String, String> settings) {
    }
}

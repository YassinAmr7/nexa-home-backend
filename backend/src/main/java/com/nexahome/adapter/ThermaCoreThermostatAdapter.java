package com.nexahome.adapter;

import java.util.Map;

import com.nexahome.enums.DeviceKind;
import com.nexahome.enums.Vendor;
import com.nexahome.factory.DeviceSpec;
import com.nexahome.vendor.ThermaCoreUnit;

// Adapter: ThermaCoreUnit, setpoint C <-> tenths of a degree
public class ThermaCoreThermostatAdapter extends AbstractDeviceAdapter {
    private final ThermaCoreUnit unit;

    public ThermaCoreThermostatAdapter(DeviceSpec spec, ThermaCoreUnit unit) {
        super(spec, Vendor.THERMACORE, DeviceKind.CLIMATE);
        this.unit = unit;
        initStatusFromVendor();
    }

    @Override
    protected void vendorTurnOn() {
        unit.activate(true);
    }

    @Override
    protected void vendorTurnOff() {
        unit.activate(false);
    }

    @Override
    protected boolean isVendorOn() {
        return unit.isActive();
    }

    @Override
    protected void vendorApplySetting(String key, Object value) {
        if (!"setpoint".equals(key)) {
            throw unsupportedSetting(key);
        }
        double celsius = toDouble(key, value);
        if (celsius < 16 || celsius > 30) {
            throw new IllegalArgumentException("setpoint must be between 16 and 30 C");
        }
        unit.setTargetCelsiusX10((int) Math.round(celsius * 10));
    }

    @Override
    protected Map<String, Object> vendorReadings() {
        return Map.of("setpoint", unit.getTargetCelsiusX10() / 10.0, "temperature", unit.pollTemp() / 10.0);
    }

    @Override
    protected double vendorPowerWatts() {
        return unit.getPowerDrawWatts();
    }

    @Override
    protected Map<String, String> vendorSnapshot() {
        return Map.of("setpoint", Double.toString(unit.getTargetCelsiusX10() / 10.0));
    }

    @Override
    protected void vendorRestore(Map<String, String> settings) {
        if (settings.containsKey("setpoint")) {
            unit.setTargetCelsiusX10((int) Math.round(Double.parseDouble(settings.get("setpoint")) * 10));
        }
    }

    @Override
    protected void vendorInject(String metric, double value) {
        if ("temperature".equals(metric)) {
            unit.simulateAmbientX10((int) Math.round(value * 10));
        } else {
            super.vendorInject(metric, value);
        }
    }
}

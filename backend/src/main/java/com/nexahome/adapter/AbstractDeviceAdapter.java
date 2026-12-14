package com.nexahome.adapter;

import java.util.LinkedHashMap;
import java.util.Map;

import com.nexahome.enums.DeviceKind;
import com.nexahome.enums.DeviceStatus;
import com.nexahome.enums.Vendor;
import com.nexahome.factory.DeviceSpec;
import com.nexahome.state.DeviceContext;
import com.nexahome.state.DeviceState;
import com.nexahome.state.OffState;

// Base class for all adapters. Subclasses only implement the vendor* methods.
public abstract class AbstractDeviceAdapter implements ManagedDevice, DeviceContext {
    private final String id;
    private final String homeId;
    private final String name;
    private final String roomId;
    private final Vendor vendor;
    private final DeviceKind kind;

    private DeviceState state = OffState.INSTANCE;
    private String statusMessage = "";
    private DeviceChangeListener listener = d -> { };

    protected AbstractDeviceAdapter(DeviceSpec spec, Vendor vendor, DeviceKind kind) {
        this.id = spec.id();
        this.homeId = spec.homeId();
        this.name = spec.name();
        this.roomId = spec.roomId();
        this.vendor = vendor;
        this.kind = kind;
    }

    protected abstract void vendorTurnOn();

    protected abstract void vendorTurnOff();

    protected abstract boolean isVendorOn();

    protected abstract void vendorApplySetting(String key, Object value);

    protected abstract Map<String, Object> vendorReadings();

    protected abstract double vendorPowerWatts();

    protected abstract Map<String, String> vendorSnapshot();

    protected abstract void vendorRestore(Map<String, String> settings);

    protected void vendorInject(String metric, double value) {
        throw new IllegalArgumentException(name + " has no simulated metric '" + metric + "'");
    }

    protected final void initStatusFromVendor() {
        state = DeviceState.forPower(isVendorOn());
    }

    @Override
    public synchronized void turnOn() {
        state.turnOn(this);
    }

    @Override
    public synchronized void turnOff() {
        state.turnOff(this);
    }

    @Override
    public synchronized void applySetting(String key, Object value) {
        state.applySetting(this, key, value);
    }

    @Override
    public synchronized Map<String, Object> getReadings() {
        Map<String, Object> readings = new LinkedHashMap<>();
        if (!state.isReachable()) {
            return readings;
        }
        readings.put("on", isVendorOn());
        readings.put("powerW", round1(vendorPowerWatts()));
        readings.putAll(vendorReadings());
        return readings;
    }

    @Override
    public synchronized double getCurrentPowerWatts() {
        return state.isReachable() ? vendorPowerWatts() : 0.0;
    }

    @Override
    public synchronized void reportFault(String reason) {
        state.reportFault(this, reason);
    }

    @Override
    public synchronized void goOffline() {
        state.goOffline(this);
    }

    @Override
    public synchronized void reconnect() {
        state.reconnect(this);
    }

    // ---- DeviceContext: the operations the states are allowed to use ----

    @Override
    public String deviceName() {
        return name;
    }

    @Override
    public String statusMessage() {
        return statusMessage;
    }

    @Override
    public boolean isPoweredOn() {
        return isVendorOn();
    }

    @Override
    public void powerOn() {
        vendorTurnOn();
    }

    @Override
    public void powerOff() {
        vendorTurnOff();
    }

    @Override
    public void applyVendorSetting(String key, Object value) {
        vendorApplySetting(key, value);
    }

    @Override
    public void transitionTo(DeviceState next, String message) {
        state = next;
        statusMessage = message;
        fireChange();
    }

    @Override
    public void notifyChanged() {
        fireChange();
    }

    @Override
    public synchronized void injectReading(String metric, double value) {
        vendorInject(metric, value);
    }

    @Override
    public synchronized Map<String, String> snapshotSettings() {
        Map<String, String> snapshot = new LinkedHashMap<>(vendorSnapshot());
        snapshot.put("on", Boolean.toString(isVendorOn()));
        return snapshot;
    }

    @Override
    public synchronized void restore(Map<String, String> settings, DeviceStatus savedStatus, String savedMessage) {
        vendorRestore(settings);
        if (settings.containsKey("on")) {
            if (Boolean.parseBoolean(settings.get("on"))) {
                vendorTurnOn();
            } else {
                vendorTurnOff();
            }
        }
        state = DeviceState.forStatus(savedStatus, isVendorOn());
        boolean broken = savedStatus == DeviceStatus.FAULT || savedStatus == DeviceStatus.OFFLINE;
        statusMessage = broken && savedMessage != null ? savedMessage : "";
    }

    @Override
    public void setChangeListener(DeviceChangeListener listener) {
        this.listener = listener == null ? d -> { } : listener;
    }

    protected final void fireChange() {
        listener.onDeviceChanged(this);
    }

    protected static int toInt(String key, Object value) {
        if (value instanceof Number n) {
            return (int) Math.round(n.doubleValue());
        }
        try {
            return (int) Math.round(Double.parseDouble(String.valueOf(value)));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("'" + key + "' must be a number, got " + value);
        }
    }

    protected static double toDouble(String key, Object value) {
        if (value instanceof Number n) {
            return n.doubleValue();
        }
        try {
            return Double.parseDouble(String.valueOf(value));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("'" + key + "' must be a number, got " + value);
        }
    }

    protected final IllegalArgumentException unsupportedSetting(String key) {
        return new IllegalArgumentException(name + " (" + vendor.getDisplayName() + " " + kind
                + ") has no setting '" + key + "'");
    }

    protected static double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public String getHomeId() {
        return homeId;
    }

    @Override
    public String getName() {
        return name;
    }

    @Override
    public String getRoomId() {
        return roomId;
    }

    @Override
    public DeviceKind getKind() {
        return kind;
    }

    @Override
    public String getVendor() {
        return vendor.name();
    }

    @Override
    public synchronized DeviceStatus getStatus() {
        return state.status();
    }

    @Override
    public synchronized String getStatusMessage() {
        return statusMessage;
    }
}

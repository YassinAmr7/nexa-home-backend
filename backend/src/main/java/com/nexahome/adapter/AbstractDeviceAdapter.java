package com.nexahome.adapter;

import java.util.LinkedHashMap;
import java.util.Map;

import com.nexahome.enums.DeviceKind;
import com.nexahome.enums.DeviceStatus;
import com.nexahome.enums.Vendor;
import com.nexahome.exception.DeviceUnavailableException;
import com.nexahome.factory.DeviceSpec;

// Base class for all adapters. Subclasses only implement the vendor* methods.
public abstract class AbstractDeviceAdapter implements ManagedDevice {
    private final String id;
    private final String homeId;
    private final String name;
    private final String roomId;
    private final Vendor vendor;
    private final DeviceKind kind;

    private DeviceStatus status = DeviceStatus.OFF;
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
        status = isVendorOn() ? DeviceStatus.ONLINE : DeviceStatus.OFF;
    }

    // TODO (Sorour): replace the status switches with the State pattern
    @Override
    public synchronized void turnOn() {
        switch (status) {
            case FAULT -> throw new DeviceUnavailableException(name, statusMessage);
            case OFFLINE -> throw new DeviceUnavailableException(name, "unreachable");
            default -> {
                vendorTurnOn();
                changeStatus(DeviceStatus.ONLINE, "");
            }
        }
    }

    @Override
    public synchronized void turnOff() {
        switch (status) {
            case OFFLINE -> throw new DeviceUnavailableException(name, "unreachable");
            case FAULT -> {
                vendorTurnOff();
                fireChange();
            }
            default -> {
                vendorTurnOff();
                changeStatus(DeviceStatus.OFF, "");
            }
        }
    }

    @Override
    public synchronized void applySetting(String key, Object value) {
        if (status == DeviceStatus.FAULT) {
            throw new DeviceUnavailableException(name, statusMessage);
        }
        if (status == DeviceStatus.OFFLINE) {
            throw new DeviceUnavailableException(name, "unreachable");
        }
        vendorApplySetting(key, value);

        if (isVendorOn() != (status == DeviceStatus.ONLINE)) {
            status = isVendorOn() ? DeviceStatus.ONLINE : DeviceStatus.OFF;
        }
        fireChange();
    }

    @Override
    public synchronized Map<String, Object> getReadings() {
        Map<String, Object> readings = new LinkedHashMap<>();
        if (status == DeviceStatus.OFFLINE) {
            return readings;
        }
        readings.put("on", isVendorOn());
        readings.put("powerW", round1(vendorPowerWatts()));
        readings.putAll(vendorReadings());
        return readings;
    }

    @Override
    public synchronized double getCurrentPowerWatts() {
        return status == DeviceStatus.OFFLINE ? 0.0 : vendorPowerWatts();
    }

    @Override
    public synchronized void reportFault(String reason) {
        changeStatus(DeviceStatus.FAULT, "needs attention: " + reason);
    }

    @Override
    public synchronized void goOffline() {
        changeStatus(DeviceStatus.OFFLINE, "unreachable");
    }

    @Override
    public synchronized void reconnect() {
        changeStatus(isVendorOn() ? DeviceStatus.ONLINE : DeviceStatus.OFF, "");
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
        if (savedStatus == DeviceStatus.FAULT || savedStatus == DeviceStatus.OFFLINE) {
            status = savedStatus;
            statusMessage = savedMessage == null ? "" : savedMessage;
        } else {
            initStatusFromVendor();
            statusMessage = "";
        }
    }

    @Override
    public void setChangeListener(DeviceChangeListener listener) {
        this.listener = listener == null ? d -> { } : listener;
    }

    protected final void changeStatus(DeviceStatus newStatus, String message) {
        status = newStatus;
        statusMessage = message;
        fireChange();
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
        return status;
    }

    @Override
    public synchronized String getStatusMessage() {
        return statusMessage;
    }
}

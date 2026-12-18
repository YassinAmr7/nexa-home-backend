package com.nexahome.vendor;

// Simulated VoltHome plug SDK - meter reads milliwatts
public class VoltHomePlugApi {
    private static final long STANDBY_MILLIWATTS = 500;

    private final String serial;
    private final long loadMilliwatts;
    private boolean relayClosed;

    public VoltHomePlugApi(String serial, long loadMilliwatts) {
        this.serial = serial;
        this.loadMilliwatts = loadMilliwatts;
    }

    public void closeRelay() {
        relayClosed = true;
    }

    public void openRelay() {
        relayClosed = false;
    }

    public boolean isRelayClosed() {
        return relayClosed;
    }

    public long readMeter() {
        return relayClosed ? loadMilliwatts : STANDBY_MILLIWATTS;
    }

    public long getLoadMilliwatts() {
        return loadMilliwatts;
    }

    public String getSerial() {
        return serial;
    }
}

package com.nexahome.enums;

public enum Vendor {
    LUMAX("LumaX"),
    VOLTHOME("VoltHome"),
    THERMACORE("ThermaCore");

    private final String displayName;

    Vendor(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}

package com.nexahome.factory;

import java.util.Map;

public record DeviceSpec(String id, String homeId, String name, String roomId, Map<String, String> params) {
    public DeviceSpec {
        params = params == null ? Map.of() : Map.copyOf(params);
    }

    public double param(String key, double defaultValue) {
        String v = params.get(key);
        return v == null ? defaultValue : Double.parseDouble(v);
    }

    public String serial(String prefix) {
        String compact = id.replace("-", "").toUpperCase();
        return prefix + "-" + compact.substring(Math.max(0, compact.length() - 8));
    }
}

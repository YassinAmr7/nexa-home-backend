package com.nexahome.adapter;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Parses the JSON replies from VoltHomeClient
record VoltHomeStatus(boolean ok, String error, boolean relayOn, double dim, double tempC, double humidity) {
    private static final Pattern OK = Pattern.compile("\"ok\"\\s*:\\s*(true|false)");
    private static final Pattern ERROR = Pattern.compile("\"error\"\\s*:\\s*\"([^\"]*)\"");
    private static final Pattern RELAY = Pattern.compile("\"relay\"\\s*:\\s*\"(on|off)\"");
    private static final Pattern DIM = Pattern.compile("\"dim\"\\s*:\\s*([0-9.]+)");
    private static final Pattern TEMP = Pattern.compile("\"tempC\"\\s*:\\s*(-?[0-9.]+)");
    private static final Pattern HUMIDITY = Pattern.compile("\"humidity\"\\s*:\\s*([0-9.]+)");

    static VoltHomeStatus parse(String json) {
        return new VoltHomeStatus(
                "true".equals(find(OK, json)),
                find(ERROR, json),
                "on".equals(find(RELAY, json)),
                number(DIM, json),
                number(TEMP, json),
                number(HUMIDITY, json));
    }

    VoltHomeStatus orThrow() {
        if (!ok) {
            throw new IllegalArgumentException("VoltHome rejected the command: " + error);
        }
        return this;
    }

    private static String find(Pattern p, String json) {
        Matcher m = p.matcher(json);
        return m.find() ? m.group(1) : null;
    }

    private static double number(Pattern p, String json) {
        String v = find(p, json);
        return v == null ? 0.0 : Double.parseDouble(v);
    }
}

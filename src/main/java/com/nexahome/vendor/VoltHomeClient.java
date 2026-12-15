package com.nexahome.vendor;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// Simulated VoltHome SDK - takes JSON commands, meter reads milliwatts
public class VoltHomeClient {
    public enum Model { PLUG, BULB, ENV_SENSOR }

    private static final Pattern CMD = Pattern.compile("\"cmd\"\\s*:\\s*\"(\\w+)\"");
    private static final Pattern STATE = Pattern.compile("\"state\"\\s*:\\s*\"(\\w+)\"");
    private static final Pattern VALUE = Pattern.compile("\"value\"\\s*:\\s*([0-9.]+)");

    private final String serial;
    private final Model model;
    private final long loadMilliwatts;
    private boolean relayOn;
    private double dim = 1.0;
    private double tempC = 24.0;
    private double humidity = 45.0;

    public VoltHomeClient(String serial, Model model, long loadMilliwatts) {
        this.serial = serial;
        this.model = model;
        this.loadMilliwatts = loadMilliwatts;
        this.relayOn = model == Model.ENV_SENSOR;
    }

    public String send(String jsonCommand) {
        String cmd = find(CMD, jsonCommand);
        switch (cmd == null ? "" : cmd) {
            case "relay" -> {
                relayOn = "on".equals(find(STATE, jsonCommand));
                return status();
            }
            case "dim" -> {
                if (model != Model.BULB) {
                    return "{\"ok\":false,\"error\":\"dim not supported by " + model + "\"}";
                }
                String v = find(VALUE, jsonCommand);
                double value = v == null ? -1 : Double.parseDouble(v);
                if (value < 0 || value > 1) {
                    return "{\"ok\":false,\"error\":\"dim value must be 0.0-1.0\"}";
                }
                dim = value;
                return status();
            }
            case "status" -> {
                return status();
            }
            default -> {
                return "{\"ok\":false,\"error\":\"unknown cmd\"}";
            }
        }
    }

    public long readMeter() {
        return switch (model) {
            case ENV_SENSOR -> 300;
            case PLUG -> relayOn ? loadMilliwatts : 500;
            case BULB -> relayOn ? Math.round(loadMilliwatts * dim) : 300;
        };
    }

    public String getSerial() {
        return serial;
    }

    public Model getModel() {
        return model;
    }

    public long getLoadMilliwatts() {
        return loadMilliwatts;
    }

    public void simulateEnvironment(Double newTempC, Double newHumidity) {
        if (newTempC != null) {
            tempC = newTempC;
        }
        if (newHumidity != null) {
            humidity = newHumidity;
        }
    }

    private String status() {
        return String.format(Locale.ROOT,
                "{\"ok\":true,\"model\":\"%s\",\"relay\":\"%s\",\"dim\":%.2f,\"tempC\":%.1f,\"humidity\":%.1f}",
                model, relayOn ? "on" : "off", dim, tempC, humidity);
    }

    private static String find(Pattern p, String json) {
        Matcher m = p.matcher(json);
        return m.find() ? m.group(1) : null;
    }
}

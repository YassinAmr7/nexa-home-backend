package com.nexahome.entity;

import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

@Embeddable
public class SceneStep {
    public enum Action { ON, OFF, SET }

    private String deviceId;
    @Enumerated(EnumType.STRING) private Action action;
    private String settingKey;
    private String settingValue;

    protected SceneStep() { }

    public SceneStep(String deviceId, Action action, String settingKey, String settingValue) {
        this.deviceId = deviceId;
        this.action = action;
        this.settingKey = settingKey;
        this.settingValue = settingValue;
    }

    public String getDeviceId() { return deviceId; }
    public Action getAction() { return action; }
    public String getSettingKey() { return settingKey; }
    public String getSettingValue() { return settingValue; }
}

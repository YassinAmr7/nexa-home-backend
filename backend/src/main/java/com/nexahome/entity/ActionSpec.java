package com.nexahome.entity;

import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.NotBlank;

@Embeddable
public class ActionSpec {
    @NotBlank
    private String type;
    @NotBlank
    private String deviceId;
    private String settingKey;
    private Double settingValue;

    public ActionSpec() {}

    public ActionSpec(String type, String deviceId, String settingKey, Double settingValue) {
        this.type = type;
        this.deviceId = deviceId;
        this.settingKey = settingKey;
        this.settingValue = settingValue;
    }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getDeviceId() { return deviceId; }
    public void setDeviceId(String deviceId) { this.deviceId = deviceId; }
    public String getSettingKey() { return settingKey; }
    public void setSettingKey(String settingKey) { this.settingKey = settingKey; }
    public Double getSettingValue() { return settingValue; }
    public void setSettingValue(Double settingValue) { this.settingValue = settingValue; }
}
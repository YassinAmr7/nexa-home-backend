package com.nexahome.vendor;

// Simulated LumaX bulb SDK
public class LumaXBulbApi {
    private static final float STANDBY_WATTS = 0.4f;

    private final String serial;
    private final float ratedWatts;
    private boolean lit;
    private int levelPercent = 100;

    public LumaXBulbApi(String serial, float ratedWatts) {
        this.serial = serial;
        this.ratedWatts = ratedWatts;
    }

    public void powerOn() {
        lit = true;
    }

    public void powerOff() {
        lit = false;
    }

    public void setLevelPercent(int percent) {
        if (percent < 1 || percent > 100) {
            throw new IllegalArgumentException("LumaX level must be 1-100, got " + percent);
        }
        levelPercent = percent;
    }

    public int getLevelPercent() {
        return levelPercent;
    }

    public boolean isLit() {
        return lit;
    }

    public float getLoadWatts() {
        return lit ? ratedWatts * levelPercent / 100f : STANDBY_WATTS;
    }

    public float getRatedWatts() {
        return ratedWatts;
    }

    public String getSerial() {
        return serial;
    }
}

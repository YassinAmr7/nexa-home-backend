package com.nexahome.builder;

import java.util.function.Supplier;

public class HomeModeCondition implements ICondition {
    private final Supplier<String> currentMode;
    private final String expectedMode;

    public HomeModeCondition(Supplier<String> currentMode, String expectedMode) {
        this.currentMode = currentMode;
        this.expectedMode = expectedMode;
    }

    @Override
    public boolean isMet() {
        return expectedMode.equalsIgnoreCase(currentMode.get());
    }
}
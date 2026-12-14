package com.nexahome.enums;

public enum Operator {
    GREATER_THAN, LESS_THAN, EQUALS;

    public boolean test(double actual, double expected) {
        if (!Double.isFinite(actual) || !Double.isFinite(expected)) return false;
        return switch (this) {
            case GREATER_THAN -> actual > expected;
            case LESS_THAN    -> actual < expected;
            case EQUALS       -> actual == expected;
        };
    }
}

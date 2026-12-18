package com.nexahome.builder;

public interface IAction {
    void execute();

    default String describe() {
        return "run action";
    }
}

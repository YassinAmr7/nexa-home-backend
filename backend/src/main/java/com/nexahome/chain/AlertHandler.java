package com.nexahome.chain;

import com.nexahome.entity.Alert;

// Chain of Responsibility: an alert goes along the chain until a handler takes it
public abstract class AlertHandler {
    private AlertHandler next;

    public AlertHandler setNext(AlertHandler next) {
        this.next = next;
        return next;
    }

    public void handle(Alert alert) {
        if (canHandle(alert)) {
            process(alert);
        } else if (next != null) {
            next.handle(alert);
        }
    }

    protected abstract boolean canHandle(Alert alert);

    protected abstract void process(Alert alert);
}

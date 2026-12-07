package com.nexahome.proxy;

import com.nexahome.exception.ForbiddenException;

public class AccessDeniedException extends ForbiddenException {
    public AccessDeniedException(String reason) {
        super("ACCESS_DENIED", "Access denied (Proxy): " + reason);
    }
}

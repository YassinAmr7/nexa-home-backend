package com.nexahome.util;

import org.springframework.security.oauth2.jwt.Jwt;

public final class CurrentUser {
    private CurrentUser() {
    }

    public static String id(Jwt jwt) {
        return jwt.getSubject();
    }
}

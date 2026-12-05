package com.nexahome.exception;

import org.springframework.http.HttpStatus;

import com.nexahome.enums.DeviceKind;
import com.nexahome.enums.Vendor;

public class UnsupportedDeviceException extends ApiException {
    public UnsupportedDeviceException(Vendor vendor, DeviceKind kind) {
        super(HttpStatus.BAD_REQUEST, "UNSUPPORTED_DEVICE",
                vendor.getDisplayName() + " does not offer a " + kind.name().toLowerCase() + " device");
    }
}

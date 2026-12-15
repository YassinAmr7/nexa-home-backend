package com.nexahome.proxy;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.nexahome.service.DeviceRegistry;
import com.nexahome.service.HouseholdService;

@Configuration
public class ProxyConfig {
    @Bean
    public Clock clock(@Value("${nexa.timezone:Africa/Cairo}") String zone) {
        return Clock.system(ZoneId.of(zone));
    }

    @Bean
    public DeviceController deviceController(DeviceRegistry devices, HouseholdService households, Clock clock) {
        return new DeviceControlProxy(new RealDeviceController(), devices, households, clock);
    }
}

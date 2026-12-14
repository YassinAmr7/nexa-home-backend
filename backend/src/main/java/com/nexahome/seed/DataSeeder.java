package com.nexahome.seed;

import static com.nexahome.seed.SeedIds.*;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Map;
import java.util.Set;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.nexahome.entity.GuestPermission;
import com.nexahome.entity.Household;
import com.nexahome.entity.Membership;
import com.nexahome.entity.User;
import com.nexahome.enums.DeviceKind;
import com.nexahome.enums.Role;
import com.nexahome.enums.Vendor;
import com.nexahome.repository.HouseholdRepository;
import com.nexahome.repository.MembershipRepository;
import com.nexahome.repository.UserRepository;
import com.nexahome.service.DeviceRegistry;
import com.nexahome.dto.RuleDtos.RuleRequest;
import com.nexahome.dto.RuleDtos.TriggerBody;
import com.nexahome.entity.ActionSpec;
import com.nexahome.service.RuleService;

@Component
@Order(1)
@ConditionalOnProperty(name = "nexa.seed.enabled", havingValue = "true")
public class DataSeeder implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository users;
    private final HouseholdRepository households;
    private final MembershipRepository memberships;
    private final DeviceRegistry devices;
    private final PasswordEncoder passwordEncoder;
    private final RuleService ruleService;


    public DataSeeder(UserRepository users, HouseholdRepository households, MembershipRepository memberships,
                      DeviceRegistry devices, PasswordEncoder passwordEncoder,RuleService ruleService) {
        this.users = users;
        this.households = households;
        this.memberships = memberships;
        this.devices = devices;
        this.passwordEncoder = passwordEncoder;
        this.ruleService = ruleService;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (households.existsById(HOME)) {
            return;
        }
        String hash = passwordEncoder.encode(SEED_PASSWORD);
        User omar = users.save(new User(USER_OMAR, "Omar", "omar@nexa.home", hash));
        User mona = users.save(new User(USER_MONA, "Mona", "mona@nexa.home", hash));
        User cleaner = users.save(new User(USER_CLEANER, "Cleaner", "cleaner@nexa.home", hash));

        Household home = households.save(new Household(HOME, "Maadi Apartment"));
        memberships.save(new Membership(omar, home, Role.OWNER));
        memberships.save(new Membership(mona, home, Role.MEMBER));

        devices.register(LIVING_CEILING_LIGHT, HOME, Vendor.LUMAX, DeviceKind.LIGHT, "Living Ceiling Light", ROOM_LIVING,
                Map.of("ratedWatts", "12"));
        devices.register(LIVING_FLOOR_LAMP, HOME, Vendor.VOLTHOME, DeviceKind.LIGHT, "Living Floor Lamp", ROOM_LIVING,
                Map.of("ratedWatts", "8"));
        devices.register(LIVING_TV_PLUG, HOME, Vendor.VOLTHOME, DeviceKind.POWER, "TV Plug", ROOM_LIVING,
                Map.of("loadWatts", "120"));
        devices.register(LIVING_AC, HOME, Vendor.THERMACORE, DeviceKind.CLIMATE, "Living Room AC", ROOM_LIVING, Map.of());
        devices.register(LIVING_TEMP_SENSOR, HOME, Vendor.THERMACORE, DeviceKind.SENSOR, "Living Temperature Probe",
                ROOM_LIVING, Map.of());

        devices.register(KITCHEN_LIGHT, HOME, Vendor.LUMAX, DeviceKind.LIGHT, "Kitchen Light", ROOM_KITCHEN,
                Map.of("ratedWatts", "10"));
        devices.register(KITCHEN_FRIDGE_PLUG, HOME, Vendor.VOLTHOME, DeviceKind.POWER, "Fridge Plug", ROOM_KITCHEN,
                Map.of("loadWatts", "150"));
        devices.register(KITCHEN_MOTION, HOME, Vendor.LUMAX, DeviceKind.SENSOR, "Kitchen Motion Sensor", ROOM_KITCHEN,
                Map.of());

        devices.register(BEDROOM_LAMP, HOME, Vendor.LUMAX, DeviceKind.LIGHT, "Bedroom Lamp", ROOM_BEDROOM,
                Map.of("ratedWatts", "7"));
        devices.register(BEDROOM_AC, HOME, Vendor.THERMACORE, DeviceKind.CLIMATE, "Bedroom AC", ROOM_BEDROOM, Map.of());
        devices.register(BEDROOM_SENSOR, HOME, Vendor.VOLTHOME, DeviceKind.SENSOR, "Bedroom Climate Sensor",
                ROOM_BEDROOM, Map.of());

        devices.require(LIVING_CEILING_LIGHT).turnOn();
        devices.require(LIVING_CEILING_LIGHT).applySetting("brightness", 80);
        devices.require(LIVING_TV_PLUG).turnOn();
        devices.require(LIVING_AC).turnOn();
        devices.require(KITCHEN_FRIDGE_PLUG).turnOn();
        devices.require(KITCHEN_LIGHT).turnOn();
        devices.require(BEDROOM_LAMP).turnOn();
        // bedroom AC starts broken for the fault/alert demo
        devices.require(BEDROOM_AC).reportFault("compressor not responding");

        Membership cleanerMembership = new Membership(cleaner, home, Role.GUEST);
        GuestPermission permission = new GuestPermission(cleanerMembership);
        permission.update(Set.of(ROOM_KITCHEN, ROOM_LIVING),
                Set.of(KITCHEN_LIGHT, LIVING_CEILING_LIGHT, LIVING_FLOOR_LAMP),
                Set.of(DayOfWeek.SATURDAY), LocalTime.of(10, 0), LocalTime.of(14, 0));
        cleanerMembership.setGuestPermission(permission);
        memberships.save(cleanerMembership);

        // demo rule: cool the living room when it gets hot
        ruleService.create(USER_OMAR, HOME, new RuleRequest(
                "Cool the living room",
                new TriggerBody(LIVING_TEMP_SENSOR, "temperature", "GREATER_THAN", 26.0),
                List.of(),
                List.of(new ActionSpec("ON", LIVING_AC, null, null),
                        new ActionSpec("SETTING", LIVING_AC, "setpoint", 22.0)),
                60L,
                true));

        log.info("Seeded demo household '{}' with 3 users and {} devices (password: {})",
                home.getName(), devices.listByHome(HOME).size(), SEED_PASSWORD);
    }
}
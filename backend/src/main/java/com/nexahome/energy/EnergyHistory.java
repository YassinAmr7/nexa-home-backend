package com.nexahome.energy;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.nexahome.dto.EnergyDtos.DailyKwhDto;
import com.nexahome.entity.DailyEnergy;
import com.nexahome.entity.Household;
import com.nexahome.enums.Role;
import com.nexahome.repository.DailyEnergyRepository;
import com.nexahome.repository.HouseholdRepository;
import com.nexahome.service.HomeTreeBuilder;
import com.nexahome.service.HouseholdService;

// Adds up what each home consumes, one total per day
@Service
public class EnergyHistory {
    private static final int MAX_DAYS = 90;

    private final DailyEnergyRepository days;
    private final HouseholdRepository homes;
    private final HomeTreeBuilder tree;
    private final HouseholdService households;
    private final double tariffPerKwh;
    private final long sampleSeconds;

    public EnergyHistory(DailyEnergyRepository days, HouseholdRepository homes, HomeTreeBuilder tree,
                         HouseholdService households,
                         @Value("${nexa.energy.tariff-egp-per-kwh:1.68}") double tariffPerKwh,
                         @Value("${nexa.energy.sample-ms:60000}") long sampleMs) {
        this.days = days;
        this.homes = homes;
        this.tree = tree;
        this.households = households;
        this.tariffPerKwh = tariffPerKwh;
        this.sampleSeconds = sampleMs / 1000;
    }

    @Scheduled(initialDelayString = "${nexa.energy.sample-ms:60000}", fixedDelayString = "${nexa.energy.sample-ms:60000}")
    public void sampleAllHomes() {
        LocalDate today = LocalDate.now();
        for (Household home : homes.findAll()) {
            record(home.getId(), today, tree.build(home.getId()).get(home.getId()).powerWatts(), sampleSeconds);
        }
    }

    // watts drawn for the given number of seconds, added to that day's total
    public synchronized void record(String homeId, LocalDate day, double watts, long seconds) {
        DailyEnergy total = days.findByHomeIdAndDay(homeId, day).orElseGet(() -> new DailyEnergy(homeId, day));
        total.add(watts * seconds / 3_600_000.0);
        days.save(total);
    }

    // the last N days up to today, oldest first, with 0 for days without data
    public List<DailyKwhDto> lastDays(String userId, String homeId, int count) {
        households.requireRole(userId, homeId, Role.OWNER, Role.MEMBER);
        if (count < 1 || count > MAX_DAYS) {
            throw new IllegalArgumentException("days must be between 1 and " + MAX_DAYS);
        }
        LocalDate today = LocalDate.now();
        LocalDate first = today.minusDays(count - 1L);
        Map<LocalDate, Double> saved = new HashMap<>();
        days.findByHomeIdAndDayBetween(homeId, first, today).forEach(d -> saved.put(d.getDay(), d.getKwh()));
        return IntStream.range(0, count)
                .mapToObj(first::plusDays)
                .map(day -> {
                    double kwh = saved.getOrDefault(day, 0.0);
                    return new DailyKwhDto(day, round(kwh), round(kwh * tariffPerKwh));
                })
                .toList();
    }

    private static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}

package com.nexahome.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.nexahome.entity.DailyEnergy;

public interface DailyEnergyRepository extends JpaRepository<DailyEnergy, String> {
    List<DailyEnergy> findByHomeId(String homeId);

    Optional<DailyEnergy> findByHomeIdAndDay(String homeId, LocalDate day);

    List<DailyEnergy> findByHomeIdAndDayBetween(String homeId, LocalDate from, LocalDate to);
}

package com.nexahome.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.nexahome.entity.Household;

public interface HouseholdRepository extends JpaRepository<Household, String> {
}

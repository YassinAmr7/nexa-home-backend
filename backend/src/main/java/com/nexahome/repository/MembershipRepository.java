package com.nexahome.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.nexahome.entity.Membership;
import com.nexahome.enums.Role;

public interface MembershipRepository extends JpaRepository<Membership, String> {
    Optional<Membership> findByUserIdAndHouseholdId(String userId, String householdId);

    List<Membership> findByUserId(String userId);

    List<Membership> findByHouseholdId(String householdId);

    long countByHouseholdId(String householdId);

    long countByHouseholdIdAndRole(String householdId, Role role);
}

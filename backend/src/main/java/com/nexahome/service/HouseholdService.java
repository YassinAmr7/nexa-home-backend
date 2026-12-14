package com.nexahome.service;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.nexahome.dto.AccessProfile;
import com.nexahome.dto.HouseholdDtos.GuestPermissionDto;
import com.nexahome.dto.HouseholdDtos.HouseholdDetail;
import com.nexahome.dto.HouseholdDtos.HouseholdSummary;
import com.nexahome.dto.HouseholdDtos.MemberDto;
import com.nexahome.entity.GuestPermission;
import com.nexahome.entity.Household;
import com.nexahome.entity.Membership;
import com.nexahome.entity.User;
import com.nexahome.enums.Role;
import com.nexahome.exception.ApiException;
import com.nexahome.exception.ConflictException;
import com.nexahome.exception.ForbiddenException;
import com.nexahome.exception.NotFoundException;
import com.nexahome.repository.HouseholdRepository;
import com.nexahome.repository.MembershipRepository;
import com.nexahome.repository.UserRepository;

@Service
public class HouseholdService {
    private final HouseholdRepository households;
    private final MembershipRepository memberships;
    private final UserRepository users;

    public HouseholdService(HouseholdRepository households, MembershipRepository memberships, UserRepository users) {
        this.households = households;
        this.memberships = memberships;
        this.users = users;
    }

    @Transactional(readOnly = true)
    public Role requireMember(String userId, String householdId) {
        return findMembership(userId, householdId).getRole();
    }

    @Transactional(readOnly = true)
    public Role requireRole(String userId, String householdId, Role... allowed) {
        Role role = requireMember(userId, householdId);
        if (!Set.of(allowed).contains(role)) {
            throw new ForbiddenException("Your role (" + role + ") cannot do this in this household");
        }
        return role;
    }

    // used by the DeviceControlProxy
    @Transactional(readOnly = true)
    public Optional<AccessProfile> findAccessProfile(String userId, String householdId) {
        return memberships.findByUserIdAndHouseholdId(userId, householdId).map(m -> {
            GuestPermission p = m.getGuestPermission();
            if (p == null) {
                return new AccessProfile(userId, householdId, m.getRole(), Set.of(), Set.of(), Set.of(), null, null);
            }
            return new AccessProfile(userId, householdId, m.getRole(), Set.copyOf(p.getRoomIds()),
                    Set.copyOf(p.getDeviceIds()), Set.copyOf(p.getDays()), p.getWindowStart(), p.getWindowEnd());
        });
    }

    @Transactional
    public HouseholdSummary create(String userId, String name) {
        User owner = users.findById(userId).orElseThrow(() -> new NotFoundException("User", userId));
        Household household = households.save(new Household(null, name.trim()));
        memberships.save(new Membership(owner, household, Role.OWNER));
        return new HouseholdSummary(household.getId(), household.getName(), Role.OWNER, 1);
    }

    @Transactional
    public HouseholdSummary rename(String userId, String householdId, String name) {
        requireRole(userId, householdId, Role.OWNER);
        Household household = households.findById(householdId)
                .orElseThrow(() -> new NotFoundException("Household", householdId));
        household.rename(name.trim());
        return new HouseholdSummary(householdId, household.getName(), Role.OWNER,
                memberships.countByHouseholdId(householdId));
    }

    @Transactional(readOnly = true)
    public List<HouseholdSummary> listForUser(String userId) {
        return memberships.findByUserId(userId).stream()
                .map(m -> new HouseholdSummary(m.getHousehold().getId(), m.getHousehold().getName(), m.getRole(),
                        memberships.countByHouseholdId(m.getHousehold().getId())))
                .sorted(Comparator.comparing(HouseholdSummary::name))
                .toList();
    }

    @Transactional(readOnly = true)
    public HouseholdDetail get(String userId, String householdId) {
        Membership mine = findMembership(userId, householdId);
        List<MemberDto> members = memberships.findByHouseholdId(householdId).stream()
                .sorted(Comparator.comparing(Membership::getRole).thenComparing(m -> m.getUser().getName()))
                .map(HouseholdService::toMemberDto)
                .toList();
        return new HouseholdDetail(householdId, mine.getHousehold().getName(), mine.getRole(), members);
    }

    @Transactional
    public MemberDto invite(String userId, String householdId, String email, Role role) {
        requireRole(userId, householdId, Role.OWNER);
        User invitee = users.findByEmail(email.toLowerCase())
                .orElseThrow(() -> new NotFoundException("Account with email", email));
        if (memberships.findByUserIdAndHouseholdId(invitee.getId(), householdId).isPresent()) {
            throw new ConflictException("ALREADY_MEMBER", invitee.getName() + " is already in this household");
        }
        Household household = households.findById(householdId)
                .orElseThrow(() -> new NotFoundException("Household", householdId));
        Membership m = new Membership(invitee, household, role);
        if (role == Role.GUEST) {
            m.setGuestPermission(new GuestPermission(m));
        }
        return toMemberDto(memberships.save(m));
    }

    @Transactional
    public MemberDto changeRole(String userId, String householdId, String targetUserId, Role newRole) {
        requireRole(userId, householdId, Role.OWNER);
        Membership target = findMembership(targetUserId, householdId);
        guardLastOwner(target, newRole);
        target.changeRole(newRole);
        if (newRole == Role.GUEST && target.getGuestPermission() == null) {
            target.setGuestPermission(new GuestPermission(target));
        }
        return toMemberDto(target);
    }

    @Transactional
    public MemberDto setGuestPermissions(String userId, String householdId, String targetUserId, GuestPermissionDto dto) {
        requireRole(userId, householdId, Role.OWNER);
        Membership target = findMembership(targetUserId, householdId);
        if (target.getRole() != Role.GUEST) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "NOT_A_GUEST",
                    "Permissions can only be set for guests; " + target.getUser().getName() + " is " + target.getRole());
        }
        if ((dto.from() == null) != (dto.to() == null)) {
            throw new IllegalArgumentException("Give both 'from' and 'to', or neither");
        }
        GuestPermission p = target.getGuestPermission();
        if (p == null) {
            p = new GuestPermission(target);
            target.setGuestPermission(p);
        }
        p.update(dto.roomIds(), dto.deviceIds(), dto.days(), dto.from(), dto.to());
        return toMemberDto(target);
    }

    @Transactional
    public void removeMember(String userId, String householdId, String targetUserId) {
        requireRole(userId, householdId, Role.OWNER);
        Membership target = findMembership(targetUserId, householdId);
        guardLastOwner(target, null);
        memberships.delete(target);
    }

    private Membership findMembership(String userId, String householdId) {
        if (!households.existsById(householdId)) {
            throw new NotFoundException("Household", householdId);
        }
        return memberships.findByUserIdAndHouseholdId(userId, householdId)
                .orElseThrow(() -> new ForbiddenException("You are not a member of this household"));
    }

    // a household must always keep at least one owner
    private void guardLastOwner(Membership target, Role newRole) {
        boolean losingOwner = target.getRole() == Role.OWNER && newRole != Role.OWNER;
        if (losingOwner && memberships.countByHouseholdIdAndRole(target.getHousehold().getId(), Role.OWNER) <= 1) {
            throw new ConflictException("LAST_OWNER", "A household needs at least one owner");
        }
    }

    private static MemberDto toMemberDto(Membership m) {
        GuestPermission p = m.getGuestPermission();
        GuestPermissionDto perms = p == null ? null
                : new GuestPermissionDto(Set.copyOf(p.getRoomIds()), Set.copyOf(p.getDeviceIds()),
                        Set.copyOf(p.getDays()), p.getWindowStart(), p.getWindowEnd());
        User u = m.getUser();
        return new MemberDto(u.getId(), u.getName(), u.getEmail(), m.getRole(), perms);
    }
}

package com.nexahome.entity;

import java.util.UUID;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import com.nexahome.enums.Role;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "household_id"}))
public class Membership {
    @Id
    private String id;

    @ManyToOne(optional = false)
    private User user;

    @ManyToOne(optional = false)
    private Household household;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @OneToOne(mappedBy = "membership", cascade = CascadeType.ALL, orphanRemoval = true)
    private GuestPermission guestPermission;

    protected Membership() {
    }

    public Membership(User user, Household household, Role role) {
        this.id = UUID.randomUUID().toString();
        this.user = user;
        this.household = household;
        this.role = role;
    }

    public String getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public Household getHousehold() {
        return household;
    }

    public Role getRole() {
        return role;
    }

    public void changeRole(Role role) {
        this.role = role;
        if (role != Role.GUEST) {
            this.guestPermission = null;
        }
    }

    public GuestPermission getGuestPermission() {
        return guestPermission;
    }

    public void setGuestPermission(GuestPermission guestPermission) {
        this.guestPermission = guestPermission;
    }
}

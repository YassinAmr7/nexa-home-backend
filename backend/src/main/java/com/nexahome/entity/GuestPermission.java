package com.nexahome.entity;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToOne;

// deviceIds empty = any device in roomIds, days empty = every day, null times = all day
@Entity
public class GuestPermission {
    @Id
    private String id;

    @OneToOne(optional = false)
    private Membership membership;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "guest_permission_room")
    @Column(name = "room_id")
    private Set<String> roomIds = new HashSet<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "guest_permission_device")
    @Column(name = "device_id")
    private Set<String> deviceIds = new HashSet<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "guest_permission_day")
    @Enumerated(EnumType.STRING)
    @Column(name = "day_of_week")
    private Set<DayOfWeek> days = new HashSet<>();

    private LocalTime windowStart;

    private LocalTime windowEnd;

    protected GuestPermission() {
    }

    public GuestPermission(Membership membership) {
        this.id = UUID.randomUUID().toString();
        this.membership = membership;
    }

    public void update(Set<String> roomIds, Set<String> deviceIds, Set<DayOfWeek> days,
                       LocalTime windowStart, LocalTime windowEnd) {
        this.roomIds = new HashSet<>(roomIds);
        this.deviceIds = new HashSet<>(deviceIds);
        this.days = new HashSet<>(days);
        this.windowStart = windowStart;
        this.windowEnd = windowEnd;
    }

    public String getId() {
        return id;
    }

    public Membership getMembership() {
        return membership;
    }

    public Set<String> getRoomIds() {
        return roomIds;
    }

    public Set<String> getDeviceIds() {
        return deviceIds;
    }

    public Set<DayOfWeek> getDays() {
        return days;
    }

    public LocalTime getWindowStart() {
        return windowStart;
    }

    public LocalTime getWindowEnd() {
        return windowEnd;
    }
}

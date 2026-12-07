package com.sentineltwin.entity;

import com.sentineltwin.enums.OccupancyStatus;
import com.sentineltwin.enums.RoomType;
import com.sentineltwin.enums.SecurityStatus;
import com.sentineltwin.enums.SensitivityLevel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "rooms")
public class Room extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "floor_id", nullable = false)
    private Floor floor;

    @Column(nullable = false, unique = true, length = 32)
    private String code;

    @Column(nullable = false, length = 120)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private RoomType roomType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private SensitivityLevel sensitivityLevel;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private OccupancyStatus occupancyStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private SecurityStatus securityStatus;

    @Column(nullable = false)
    private boolean restricted;

    @Column(name = "layout_x", nullable = false)
    private double layoutX;

    @Column(name = "layout_z", nullable = false)
    private double layoutZ;

    @Column(name = "layout_width", nullable = false)
    private double layoutWidth;

    @Column(name = "layout_depth", nullable = false)
    private double layoutDepth;

    public Floor getFloor() {
        return floor;
    }

    public void setFloor(Floor floor) {
        this.floor = floor;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public RoomType getRoomType() {
        return roomType;
    }

    public void setRoomType(RoomType roomType) {
        this.roomType = roomType;
    }

    public SensitivityLevel getSensitivityLevel() {
        return sensitivityLevel;
    }

    public void setSensitivityLevel(SensitivityLevel sensitivityLevel) {
        this.sensitivityLevel = sensitivityLevel;
    }

    public OccupancyStatus getOccupancyStatus() {
        return occupancyStatus;
    }

    public void setOccupancyStatus(OccupancyStatus occupancyStatus) {
        this.occupancyStatus = occupancyStatus;
    }

    public SecurityStatus getSecurityStatus() {
        return securityStatus;
    }

    public void setSecurityStatus(SecurityStatus securityStatus) {
        this.securityStatus = securityStatus;
    }

    public boolean isRestricted() {
        return restricted;
    }

    public void setRestricted(boolean restricted) {
        this.restricted = restricted;
    }

    public double getLayoutX() {
        return layoutX;
    }

    public void setLayoutX(double layoutX) {
        this.layoutX = layoutX;
    }

    public double getLayoutZ() {
        return layoutZ;
    }

    public void setLayoutZ(double layoutZ) {
        this.layoutZ = layoutZ;
    }

    public double getLayoutWidth() {
        return layoutWidth;
    }

    public void setLayoutWidth(double layoutWidth) {
        this.layoutWidth = layoutWidth;
    }

    public double getLayoutDepth() {
        return layoutDepth;
    }

    public void setLayoutDepth(double layoutDepth) {
        this.layoutDepth = layoutDepth;
    }
}

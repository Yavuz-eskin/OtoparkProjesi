package com.otopark.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class ParkingSlot {
    @Id
    private String id;
    private boolean isOccupied;

    public ParkingSlot() {
    }

    public ParkingSlot(String id) {
        this.id = id;
        this.isOccupied = false;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public boolean isOccupied() {
        return isOccupied;
    }

    public void setOccupied(boolean occupied) {
        isOccupied = occupied;
    }
}

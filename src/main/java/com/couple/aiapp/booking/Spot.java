package com.couple.aiapp.booking;

/**
 * 钓位：钓台的库存单位。
 */
public class Spot {

    private final int number;
    private SpotStatus status;

    public Spot(int number) {
        this.number = number;
        this.status = SpotStatus.FREE;
    }

    public int getNumber() {
        return number;
    }

    public SpotStatus getStatus() {
        return status;
    }

    public void setStatus(SpotStatus status) {
        this.status = status;
    }
}

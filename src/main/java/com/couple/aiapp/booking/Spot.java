package com.couple.aiapp.booking;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 钓位：钓台的库存单位，映射数据库表 {@code spot}。
 */
@Entity
@Table(name = "spot")
public class Spot {

    @Id
    @Column(name = "number")
    private int number;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private SpotStatus status;

    /** JPA 需要无参构造器。 */
    protected Spot() {
    }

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

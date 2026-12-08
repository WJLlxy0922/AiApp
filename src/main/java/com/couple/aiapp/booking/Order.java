package com.couple.aiapp.booking;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 订单：顾客预订一个钓位的记录。
 */
public class Order {

    private final String id;
    private final int spotNumber;
    private final String customerName;
    private final String phone;
    private final LocalDate date;
    private final LocalDateTime createdAt;
    private OrderStatus status;

    public Order(String id, int spotNumber, String customerName, String phone,
                 LocalDate date, LocalDateTime createdAt) {
        this.id = id;
        this.spotNumber = spotNumber;
        this.customerName = customerName;
        this.phone = phone;
        this.date = date;
        this.createdAt = createdAt;
        this.status = OrderStatus.BOOKED;
    }

    public String getId() {
        return id;
    }

    public int getSpotNumber() {
        return spotNumber;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getPhone() {
        return phone;
    }

    public LocalDate getDate() {
        return date;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }
}

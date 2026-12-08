package com.couple.aiapp.booking;

import java.time.LocalDate;
import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * 订单：顾客预订一个钓位的记录，映射数据库表 {@code booking_order}。
 *
 * <ul>
 *     <li>{@code id}      内部自增主键；</li>
 *     <li>{@code orderNo} 对外订单号（如 D20261208-001），顾客凭此查询/取消。</li>
 * </ul>
 */
@Entity
@Table(name = "booking_order")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_no", nullable = false, unique = true, length = 32)
    private String orderNo;

    @Column(name = "spot_number", nullable = false)
    private int spotNumber;

    @Column(name = "customer_name", nullable = false, length = 64)
    private String customerName;

    @Column(name = "phone", nullable = false, length = 32)
    private String phone;

    @Column(name = "booking_date", nullable = false)
    private LocalDate bookingDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 16)
    private OrderStatus status;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    /** JPA 需要无参构造器。 */
    protected Order() {
    }

    public Order(String orderNo, int spotNumber, String customerName, String phone,
                 LocalDate bookingDate, LocalDateTime createdAt) {
        this.orderNo = orderNo;
        this.spotNumber = spotNumber;
        this.customerName = customerName;
        this.phone = phone;
        this.bookingDate = bookingDate;
        this.createdAt = createdAt;
        this.status = OrderStatus.BOOKED;
    }

    public Long getId() {
        return id;
    }

    public String getOrderNo() {
        return orderNo;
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

    public LocalDate getBookingDate() {
        return bookingDate;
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

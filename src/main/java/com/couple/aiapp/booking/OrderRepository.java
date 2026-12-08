package com.couple.aiapp.booking;

import java.time.LocalDate;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 订单仓库。
 */
public interface OrderRepository extends JpaRepository<Order, Long> {

    Optional<Order> findByOrderNo(String orderNo);

    long countByBookingDate(LocalDate bookingDate);
}

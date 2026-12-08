package com.couple.aiapp.booking;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 钓位仓库。
 */
public interface SpotRepository extends JpaRepository<Spot, Integer> {

    List<Spot> findByStatusOrderByNumberAsc(SpotStatus status);
}

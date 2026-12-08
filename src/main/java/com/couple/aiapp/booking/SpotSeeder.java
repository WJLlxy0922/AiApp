package com.couple.aiapp.booking;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * 启动时补种钓位：若钓位表为空，则写入初始 12 个空闲钓位。
 *
 * <p>要求数据库表已存在（表结构由你手动执行 SQL 创建），本类只负责补数据，不改 schema。</p>
 */
@Component
public class SpotSeeder implements CommandLineRunner {

    private static final int TOTAL_SPOTS = 12;

    private final SpotRepository spotRepository;

    public SpotSeeder(SpotRepository spotRepository) {
        this.spotRepository = spotRepository;
    }

    @Override
    public void run(String... args) {
        if (spotRepository.count() == 0) {
            for (int i = 1; i <= TOTAL_SPOTS; i++) {
                spotRepository.save(new Spot(i));
            }
        }
    }
}

package com.freshmart.order.runner;

import com.freshmart.order.entity.Inventory;
import com.freshmart.order.mapper.InventoryMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 启动时将 MySQL 库存数据预加载到 Redis。
 */
@Slf4j
@Component
@RequiredArgsConstructor
@Order(1)
public class InventoryPreloadRunner implements CommandLineRunner {

    private final InventoryMapper inventoryMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    static final String INVENTORY_KEY_PREFIX = "inventory:";

    @Override
    public void run(String... args) {
        log.info("========== 预热库存数据到 Redis ==========");
        long start = System.currentTimeMillis();

        List<Inventory> list = inventoryMapper.selectList(null);
        if (list.isEmpty()) {
            log.warn("库存表无数据，跳过预热");
            return;
        }

        for (Inventory inv : list) {
            Map<String, Object> data = new HashMap<>();
            data.put("stock", inv.getStock());
            data.put("version", inv.getVersion());
            redisTemplate.opsForHash().putAll(INVENTORY_KEY_PREFIX + inv.getProductId(), data);
        }

        log.info("========== 库存预热完成: {} 条, 耗时 {} ms ==========",
                list.size(), System.currentTimeMillis() - start);
    }
}

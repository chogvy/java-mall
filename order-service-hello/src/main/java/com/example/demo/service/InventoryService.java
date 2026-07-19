package com.example.demo.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.demo.entity.Inventory;
import com.example.demo.mapper.InventoryMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryService {

    private final InventoryMapper inventoryMapper;

    /**
     * 扣减库存（乐观锁）。返回 true 表示扣减成功，false 表示库存不足或并发冲突。
     */
    public boolean deductStock(Long productId, Integer quantity) {
        Inventory inventory = inventoryMapper.selectOne(
                new LambdaQueryWrapper<Inventory>()
                        .eq(Inventory::getProductId, productId)
        );

        if (inventory == null) {
            log.error("商品不存在，productId：{}", productId);
            return false;
        }

        if (inventory.getStock() < quantity) {
            log.warn("库存不足，productId：{}，当前库存：{}，需求数量：{}",
                    productId, inventory.getStock(), quantity);
            return false;
        }

        int rows = inventoryMapper.deductStock(productId, quantity, inventory.getVersion());
        if (rows > 0) {
            log.info("库存扣减成功，productId：{}，扣减数量：{}，剩余库存：{}",
                    productId, quantity, inventory.getStock() - quantity);
            return true;
        }

        log.warn("库存扣减失败（乐观锁冲突或库存不足），productId：{}，version：{}",
                productId, inventory.getVersion());
        return false;
    }

    public Inventory getByProductId(Long productId) {
        return inventoryMapper.selectOne(
                new LambdaQueryWrapper<Inventory>()
                        .eq(Inventory::getProductId, productId)
        );
    }
}
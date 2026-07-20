package com.freshmart.order.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.freshmart.common.ThreadPoolUtil;

import java.util.Collections;
import java.util.List;
import com.freshmart.order.dto.OrderDTO;
import com.freshmart.order.entity.Inventory;
import com.freshmart.order.entity.Order;
import com.freshmart.order.entity.TransactionMessage;
import com.freshmart.order.mapper.InventoryMapper;
import com.freshmart.order.mapper.OrderMapper;
import com.freshmart.order.mapper.TransactionMessageMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 订单事务服务 — 基于 Redis 原子扣减库存，异步刷新到 MySQL。
 *
 * 流程:
 * 1. Redis Lua 脚本原子校验库存 + 版本号 + 扣减
 * 2. 创建订单 + 记录事务消息（MySQL）
 * 3. 异步将最新库存 refresh 到 MySQL
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TransactionMessageService {

    private final OrderMapper orderMapper;
    private final InventoryMapper inventoryMapper;
    private final TransactionMessageMapper transactionMessageMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    private static final String INVENTORY_KEY = "inventory:";

    /** Lua 脚本: 原子校验 + 扣减库存 */
    private static final String DEDUCT_SCRIPT =
            "local key = KEYS[1] " +
            "local qty = tonumber(ARGV[1]) " +
            "local ver = tonumber(ARGV[2]) " +
            "local stock = tonumber(redis.call('HGET', key, 'stock') or '-1') " +
            "local version = tonumber(redis.call('HGET', key, 'version') or '-1') " +
            "if stock < 0 then return {-2, '库存数据不存在'} end " +
            "if stock < qty then return {-1, '库存不足'} end " +
            "if version ~= ver then return {0, '版本冲突'} end " +
            "redis.call('HINCRBY', key, 'stock', -qty) " +
            "redis.call('HINCRBY', key, 'version', 1) " +
            "return {1, stock - qty}";

    private final DefaultRedisScript<List> deductScript = new DefaultRedisScript<>(DEDUCT_SCRIPT, List.class);

    /**
     * 下单本地事务 — Redis 原子扣库存 + MySQL 写订单 + 异步刷新库存
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean processOrderCreation(com.freshmart.order.dto.TransactionMessageDTO messageDTO, OrderDTO orderDTO) {
        // 1. 幂等检查
        Long count = transactionMessageMapper.selectCount(
                new LambdaQueryWrapper<TransactionMessage>()
                        .eq(TransactionMessage::getTransactionId, messageDTO.getTransactionId()));
        if (count > 0) {
            log.info("事务消息已处理，跳过: {}", messageDTO.getTransactionId());
            return true;
        }

        // 2. 从 Redis 读取当前 version（乐观锁）
        Object verObj = redisTemplate.opsForHash().get(INVENTORY_KEY + orderDTO.getProductId(), "version");
        if (verObj == null) {
            log.error("库存缓存不存在: productId={}", orderDTO.getProductId());
            return false;
        }
        int version = Integer.parseInt(verObj.toString());

        // 3. Redis Lua 原子扣减
        String key = INVENTORY_KEY + orderDTO.getProductId();
        @SuppressWarnings("unchecked")
        java.util.List<Object> result = redisTemplate.execute(
                deductScript,
                Collections.singletonList(key),
                orderDTO.getQuantity().toString(),
                String.valueOf(version));

        if (result == null || result.isEmpty()) {
            log.error("Lua 脚本执行异常: productId={}", orderDTO.getProductId());
            return false;
        }
        int code = Integer.parseInt(result.get(0).toString());
        if (code <= 0) {
            log.warn("库存扣减失败: productId={}, code={}, msg={}",
                    orderDTO.getProductId(), code, result.size() > 1 ? result.get(1) : "");
            return false;
        }

        // 4. 创建订单
        Order order = new Order();
        order.setOrderNo(messageDTO.getOrderNo());
        order.setUserId(orderDTO.getUserId());
        order.setProductId(orderDTO.getProductId());
        order.setProductName(orderDTO.getProductName());
        order.setQuantity(orderDTO.getQuantity());
        order.setAmount(orderDTO.getAmount());
        order.setStatus(0);
        orderMapper.insert(order);

        // 5. 记录事务消息
        TransactionMessage tm = new TransactionMessage();
        tm.setTransactionId(messageDTO.getTransactionId());
        tm.setOrderNo(messageDTO.getOrderNo());
        tm.setBizType("ORDER_CREATION");
        tm.setStatus(1);
        tm.setRetryCount(0);
        transactionMessageMapper.insert(tm);

        // 6. 异步刷新库存到 MySQL
        Long productId = orderDTO.getProductId();
        ThreadPoolUtil.execute(() -> {
            try {
                Object s = redisTemplate.opsForHash().get(INVENTORY_KEY + productId, "stock");
                Object v = redisTemplate.opsForHash().get(INVENTORY_KEY + productId, "version");
                if (s != null && v != null) {
                    inventoryMapper.update(null,
                            new LambdaUpdateWrapper<Inventory>()
                                    .eq(Inventory::getProductId, productId)
                                    .set(Inventory::getStock, Integer.parseInt(s.toString()))
                                    .set(Inventory::getVersion, Integer.parseInt(v.toString())));
                    log.debug("库存已刷新到 MySQL: productId={}", productId);
                }
            } catch (Exception e) {
                log.error("异步刷新库存失败: productId={}", productId, e);
            }
        });

        log.info("下单成功: orderNo={}, productId={}, quantity={}",
                messageDTO.getOrderNo(), orderDTO.getProductId(), orderDTO.getQuantity());
        return true;
    }
}

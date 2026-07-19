package com.example.demo.service;

import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.demo.entity.Order;
import com.example.demo.handler.OrderServiceBlockHandler;
import com.example.demo.mapper.OrderMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Random;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {
    private final OrderMapper orderMapper;

    private final Random random = new Random();

    // 订单延迟支付，取消订单
    @Transactional
    public boolean cancelOrder(String orderNo, String reason) {
        Order order = getOrderByOrderNo(orderNo);

        if (order == null) {
            log.warn("订单不存在，订单号：{}", orderNo);
            return false;
        }

        if (order.getStatus() == 0) {
            // 待支付 → 已取消
            order.setStatus(2);
            orderMapper.updateById(order);
            log.info("订单已取消，订单号：{}，原因：{}", orderNo, reason);
            return true;
        } else if (order.getStatus() == 1) {
            log.info("订单已支付，无法取消，订单号：{}", orderNo);
            return false;
        } else if (order.getStatus() == 2) {
            log.info("订单已是取消状态，订单号：{}", orderNo);
            return false;
        }

        return false;
    }

    /**
     * 获取商品信息 - 测试热点规则
     * 资源名为"getProductInfo"，热点参数为productId
     */
    @SentinelResource(
            value = "getProductInfo",
            blockHandler = "handleGetProductBlock",
            blockHandlerClass = OrderServiceBlockHandler.class,
            fallback = "handleGetProductFallback",
            fallbackClass = OrderServiceBlockHandler.class
    )
    public String getProductInfo(Long productId) {
        log.info("执行查询商品逻辑: productId={}", productId);

        // 模拟商品信息查询
        if (productId <= 0) {
            throw new IllegalArgumentException("商品ID无效");
        }

        return "商品信息 - ID: " + productId + ", 名称: 商品" + productId + ", 价格: ¥" + (productId * 10);
    }

    public Order getOrderByOrderNo(String orderNo) {
        return orderMapper.selectOne(
                new LambdaQueryWrapper<Order>()
                        .eq(Order::getOrderNo, orderNo)
        );
    }

    /**
     * 支付订单 - 测试熔断规则
     * 资源名为"payOrder"，模拟可能失败的场景
     */
    @SentinelResource(
            value = "payOrder",
            blockHandler = "handlePayOrderBlock",
            blockHandlerClass = OrderServiceBlockHandler.class,
            fallback = "handlePayOrderFallback",
            fallbackClass = OrderServiceBlockHandler.class
    )
    public String payOrder(Long orderId) {
        log.info("执行支付逻辑: orderId={}", orderId);

        // 参数校验
        if (orderId <= 0) {
            throw new IllegalArgumentException("订单ID无效");
        }

        // 模拟随机失败场景，用于测试熔断
        int randomValue = random.nextInt(100);

        // 模拟业务异常（30%的失败率）
        if (randomValue < 30) {
            log.warn("支付失败: orderId={}, 原因=余额不足", orderId);
            throw new RuntimeException("支付失败，余额不足");
        }

        // 模拟慢调用场景（15%的慢调用，响应时间超过2秒）
        if (randomValue >= 70 && randomValue < 85) {
            try {
                log.warn("慢调用场景: orderId={}, 处理时间较长", orderId);
                TimeUnit.MILLISECONDS.sleep(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("支付处理被中断", e);
            }
        }

        // 模拟正常支付（55%的成功率）
        return "支付成功，订单号: " + orderId + "，支付时间: " + System.currentTimeMillis();
    }

}
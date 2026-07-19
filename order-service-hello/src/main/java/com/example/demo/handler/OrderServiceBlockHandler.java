package com.example.demo.handler;

import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.example.demo.entity.Order;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 订单服务 Sentinel 处理器
 * 包含流控、熔断、热点规则的 BlockHandler 和 Fallback 方法
 */
@Slf4j
@Component
public class OrderServiceBlockHandler {

    /**
     * 创建订单 - 流控规则 BlockHandler
     */
    public static void handleCreateOrderBlock(Order order, BlockException ex) {
        log.warn("【流控规则触发】创建订单被限流: userId={}, amount={}, 异常类型={}",
                order.getUserId(), order.getAmount(), ex.getClass().getSimpleName());
    }

    /**
     * 创建订单 - Fallback 降级处理
     */
    public static void handleCreateOrderFallback(Order order, Throwable ex) {
        log.error("【降级处理】创建订单失败: userId={}, amount={}, 异常信息={}",
                order.getUserId(), order.getAmount(), ex.getMessage(), ex);
    }

    /**
     * 获取商品信息 - 热点规则 BlockHandler
     */
    public static String handleGetProductBlock(Long productId, BlockException ex) {
        log.warn("【热点规则触发】查询商品被限流: productId={}, 异常类型={}", 
                productId, ex.getClass().getSimpleName());
        
        // 针对不同的热点参数进行不同的提示
        if (productId == 1) {
            return "热门商品访问过于频繁，请稍后再试 [热点商品限流]";
        }
        return "商品查询过于频繁，请稍后再试 [热点参数限流]";
    }

    /**
     * 获取商品信息 - Fallback 降级处理
     */
    public static String handleGetProductFallback(Long productId, Throwable ex) {
        log.error("【降级处理】查询商品失败: productId={}, 异常信息={}", 
                productId, ex.getMessage(), ex);
        return "商品服务降级，请稍后再试 [业务异常降级]";
    }

    /**
     * 支付订单 - 熔断规则 BlockHandler
     */
    public static String handlePayOrderBlock(Long orderId, BlockException ex) {
        log.warn("【熔断规则触发】支付订单被熔断: orderId={}, 异常类型={}", 
                orderId, ex.getClass().getSimpleName());
        return "支付服务暂时不可用，请稍后再试 [服务熔断保护]";
    }

    /**
     * 支付订单 - Fallback 降级处理
     */
    public static String handlePayOrderFallback(Long orderId, Throwable ex) {
        log.error("【降级处理】支付订单失败: orderId={}, 异常信息={}", 
                orderId, ex.getMessage(), ex);
        
        // 根据异常类型返回不同的提示
        String errorMsg = ex.getMessage();
        if (errorMsg != null && errorMsg.contains("余额不足")) {
            return "支付失败，账户余额不足 [业务异常]";
        }
        return "支付服务降级，请稍后再试 [业务异常降级]";
    }
}
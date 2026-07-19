package com.example.demo.controller;

import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.example.demo.dto.OrderDTO;
import com.example.demo.entity.Order;
import com.example.demo.handler.OrderServiceBlockHandler;
import com.example.demo.rocketmq.producer.MessageProducer;
import com.example.demo.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/order")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final MessageProducer messageProducer;

    /**
     * 创建订单（RocketMQ 事务消息）。
     * 流程：
     * 1. 预生成订单号
     * 2. 发送事务半消息，在 executeLocalTransaction 中原子执行
     *    「扣减库存 + 创建订单 + 记录事务消息」
     * 3. 事务提交后，消费者执行后续通知类操作
     */
    @SentinelResource(
            value = "createOrder",
            blockHandler = "handleCreateOrderBlock",
            blockHandlerClass = OrderServiceBlockHandler.class,
            fallback = "handleCreateOrderFallback",
            fallbackClass = OrderServiceBlockHandler.class
    )
    @PostMapping("/create")
    public Map<String, Object> createOrder(@RequestBody OrderDTO orderDTO) {
        String orderNo = "ORD" + System.currentTimeMillis()
                + UUID.randomUUID().toString().substring(0, 4);

        log.info("收到下单请求，orderNo：{}，userId：{}，productId：{}，quantity：{}",
                orderNo, orderDTO.getUserId(), orderDTO.getProductId(), orderDTO.getQuantity());

        // 发送事务消息 —— 订单创建在 executeLocalTransaction 中完成
        messageProducer.sendTransactionMessage(orderDTO, orderNo);

        // 查一下订单是否创建成功
        Order order = orderService.getOrderByOrderNo(orderNo);

        Map<String, Object> result = new HashMap<>();
        if (order != null) {
            result.put("code", 200);
            result.put("message", "下单成功");
            result.put("data", order);
        } else {
            result.put("code", 500);
            result.put("message", "下单失败，库存不足或商品不存在");
        }

        return result;
    }

    /**
     * 测试热点规则 - 根据商品ID进行热点限流
     */
    @GetMapping("/getProduct")
    public Map<String, Object> getProduct(@RequestParam Long productId) {
        log.info("查询商品请求: productId={}", productId);

        Map<String, Object> result = new HashMap<>();
        try {
            String productInfo = orderService.getProductInfo(productId);
            result.put("code", 200);
            result.put("message", "success");
            result.put("data", productInfo);
        } catch (Exception e) {
            log.error("查询商品失败", e);
            result.put("code", 500);
            result.put("message", e.getMessage());
        }
        return result;
    }

    /**
     * 测试熔断规则
     */
    @GetMapping("/pay")
    public Map<String, Object> payOrder(@RequestParam Long orderId) {
        log.info("支付订单请求: orderId={}", orderId);

        Map<String, Object> result = new HashMap<>();
        try {
            String payResult = orderService.payOrder(orderId);
            result.put("code", 200);
            result.put("message", "success");
            result.put("data", payResult);
        } catch (Exception e) {
            log.error("支付订单失败", e);
            result.put("code", 500);
            result.put("message", e.getMessage());
        }
        return result;
    }

    /**
     * 死信消息测试
     */
    @GetMapping("/deadLetterTest")
    public Map<String, Object> deadLetterTest() {
        messageProducer.sendDeadLetterTestMessage();

        Map<String, Object> result = new HashMap<>();
        result.put("code", 200);
        result.put("message", "success");
        return result;
    }

    /**
     * 健康检查接口
     */
    @GetMapping("/health")
    public Map<String, String> health() {
        Map<String, String> result = new HashMap<>();
        result.put("status", "UP");
        result.put("service", "order-service-hello");
        return result;
    }
}
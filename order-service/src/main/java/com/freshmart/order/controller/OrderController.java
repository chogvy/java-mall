package com.freshmart.order.controller;

import com.freshmart.order.dto.OrderDTO;
import com.freshmart.order.entity.Order;
import com.freshmart.order.rocketmq.producer.MessageProducer;
import com.freshmart.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {
    private final OrderService orderService;
    private final MessageProducer messageProducer;

    @PostMapping("/create")
    public Map<String, Object> createOrder(@RequestBody OrderDTO orderDTO) {
        String orderNo = "ORD" + System.currentTimeMillis() + UUID.randomUUID().toString().substring(0, 4);
        log.info("收到下单请求: orderNo={}, userId={}, productId={}, quantity={}",
                orderNo, orderDTO.getUserId(), orderDTO.getProductId(), orderDTO.getQuantity());
        messageProducer.sendTransactionMessage(orderDTO, orderNo);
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

    @GetMapping("/{orderNo}")
    public Map<String, Object> getOrder(@PathVariable String orderNo) {
        Order order = orderService.getOrderByOrderNo(orderNo);
        Map<String, Object> result = new HashMap<>();
        if (order != null) {
            result.put("code", 200);
            result.put("data", order);
        } else {
            result.put("code", 404);
            result.put("message", "订单不存在");
        }
        return result;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        Map<String, String> result = new HashMap<>();
        result.put("status", "UP");
        result.put("service", "order-service");
        return result;
    }
}

package com.freshmart.order.controller;

import com.freshmart.common.Result;
import com.freshmart.order.dto.OrderDTO;
import com.freshmart.order.entity.Order;
import com.freshmart.order.rocketmq.producer.MessageProducer;
import com.freshmart.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {
    private final OrderService orderService;
    private final MessageProducer messageProducer;

    @PostMapping("/create")
    public Result<Order> createOrder(@RequestBody OrderDTO orderDTO) {
        String orderNo = "ORD" + System.currentTimeMillis() + UUID.randomUUID().toString().substring(0, 4);
        log.info("收到下单请求: orderNo={}, userId={}, productId={}, quantity={}",
                orderNo, orderDTO.getUserId(), orderDTO.getProductId(), orderDTO.getQuantity());
        messageProducer.sendTransactionMessage(orderDTO, orderNo);
        Order order = orderService.getOrderByOrderNo(orderNo);
        if (order != null) {
            return Result.ok("下单成功", order);
        }
        return Result.fail(500, "下单失败，库存不足或商品不存在");
    }

    @GetMapping("/{orderNo}")
    public Result<Order> getOrder(@PathVariable String orderNo) {
        Order order = orderService.getOrderByOrderNo(orderNo);
        return order != null ? Result.ok(order) : Result.notFound("订单不存在");
    }

    @GetMapping("/health")
    public Result<String> health() {
        return Result.ok("UP");
    }
}

package com.freshmart.payment.controller;

import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.freshmart.payment.handler.PaymentBlockHandler;
import com.freshmart.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping("/pay")
    @SentinelResource(
            value = "payOrder",
            blockHandler = "handlePayOrderBlock",
            blockHandlerClass = PaymentBlockHandler.class,
            fallback = "handlePayOrderFallback",
            fallbackClass = PaymentBlockHandler.class
    )
    public Map<String, Object> pay(@RequestParam Long orderId, @RequestParam BigDecimal amount) {
        log.info("收到支付请求: orderId={}, amount={}", orderId, amount);
        String result = paymentService.processPayment(orderId, amount);
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("message", "success");
        response.put("data", result);
        return response;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("message", "payment-service is running");
        return response;
    }
}
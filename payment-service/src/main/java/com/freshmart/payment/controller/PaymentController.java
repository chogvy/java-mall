package com.freshmart.payment.controller;

import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.freshmart.common.Result;
import com.freshmart.payment.handler.PaymentBlockHandler;
import com.freshmart.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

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
    public Result<String> pay(@RequestParam Long orderId, @RequestParam BigDecimal amount) {
        log.info("收到支付请求: orderId={}, amount={}", orderId, amount);
        String result = paymentService.processPayment(orderId, amount);
        return Result.ok(result);
    }

    @GetMapping("/health")
    public Result<String> health() {
        return Result.ok("payment-service is running");
    }
}

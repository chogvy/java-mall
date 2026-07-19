package com.freshmart.payment.service;

import com.alibaba.csp.sentinel.annotation.SentinelResource;
import com.alibaba.csp.sentinel.slots.block.BlockException;
import com.freshmart.payment.handler.PaymentBlockHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Random;

@Slf4j
@Service
public class PaymentService {

    private final Random random = new Random();

    @SentinelResource(
            value = "processPayment",
            blockHandler = "handleProcessPaymentBlock",
            blockHandlerClass = PaymentBlockHandler.class,
            fallback = "handleProcessPaymentFallback",
            fallbackClass = PaymentBlockHandler.class
    )
    public String processPayment(Long orderId, BigDecimal amount) {
        log.info("处理支付: orderId={}, amount={}", orderId, amount);

        if (orderId == null || orderId <= 0) {
            throw new IllegalArgumentException("订单ID无效: " + orderId);
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("支付金额无效: " + amount);
        }

        int randomValue = random.nextInt(100);

        if (randomValue < 30) {
            throw new RuntimeException("支付失败，余额不足");
        } else if (randomValue < 85) {
            try {
                Thread.sleep(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException("支付处理被中断", e);
            }
            return "支付处理较慢";
        } else {
            return "支付成功，订单号: " + orderId;
        }
    }
}

package com.freshmart.payment.handler;

import com.alibaba.csp.sentinel.slots.block.BlockException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Slf4j
@Component
public class PaymentBlockHandler {

    /**
     * Block handler for payOrder SentinelResource in PaymentController.
     * Triggered when Sentinel flow control or degrade rules block the request.
     */
    public static String handlePayOrderBlock(Long orderId, BigDecimal amount, BlockException ex) {
        log.warn("支付订单被流控阻断: orderId={}, amount={}, rule={}", orderId, amount, ex.getRule());
        return "支付服务繁忙，请稍后再试 [流控保护]";
    }

    /**
     * Fallback handler for payOrder SentinelResource in PaymentController.
     * Triggered when the business method throws an exception (not BlockException).
     */
    public static String handlePayOrderFallback(Long orderId, BigDecimal amount, Throwable ex) {
        log.error("支付订单业务异常: orderId={}, amount={}, error={}", orderId, amount, ex.getMessage(), ex);
        if (ex.getMessage() != null && ex.getMessage().contains("余额不足")) {
            return "支付失败，账户余额不足，请充值后重试";
        }
        return "支付服务暂时不可用，请稍后再试 [服务降级]";
    }

    /**
     * Block handler for processPayment SentinelResource in PaymentService.
     * Triggered when Sentinel flow control or degrade rules block the request.
     */
    public static String handleProcessPaymentBlock(Long orderId, BigDecimal amount, BlockException ex) {
        return "支付处理暂时不可用 [熔断保护]";
    }

    /**
     * Fallback handler for processPayment SentinelResource in PaymentService.
     * Triggered when the business method throws an exception (not BlockException).
     */
    public static String handleProcessPaymentFallback(Long orderId, BigDecimal amount, Throwable ex) {
        return "支付服务降级 [业务异常降级]";
    }
}

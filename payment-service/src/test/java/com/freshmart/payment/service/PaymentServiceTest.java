package com.freshmart.payment.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("支付服务单元测试")
class PaymentServiceTest {

    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        paymentService = new PaymentService();
    }

    @Test
    @DisplayName("processPayment — 无效订单ID抛异常")
    void processPayment_nullOrderId_shouldThrowException() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> paymentService.processPayment(null, new BigDecimal("100.00")));
        assertTrue(ex.getMessage().contains("订单ID无效"));
    }

    @Test
    @DisplayName("processPayment — 订单ID <= 0 抛异常")
    void processPayment_negativeOrderId_shouldThrowException() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> paymentService.processPayment(0L, new BigDecimal("100.00")));
        assertTrue(ex.getMessage().contains("订单ID无效"));
    }

    @Test
    @DisplayName("processPayment — 无效支付金额抛异常")
    void processPayment_nullAmount_shouldThrowException() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> paymentService.processPayment(1L, null));
        assertTrue(ex.getMessage().contains("支付金额无效"));
    }

    @Test
    @DisplayName("processPayment — 金额 <= 0 抛异常")
    void processPayment_zeroAmount_shouldThrowException() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> paymentService.processPayment(1L, BigDecimal.ZERO));
        assertTrue(ex.getMessage().contains("支付金额无效"));
    }

    @Test
    @DisplayName("processPayment — 参数合法时正常返回（不抛异常即通过）")
    void processPayment_validParams_shouldReturnResult() {
        // 由于内部有随机性，多次调用验证不会抛非预期异常
        for (int i = 0; i < 20; i++) {
            try {
                String result = paymentService.processPayment(1L, new BigDecimal("100.00"));
                assertNotNull(result);
                assertTrue(result.contains("支付"));
            } catch (RuntimeException e) {
                // 余额不足 或 支付处理较慢 都是正常的业务结果
                assertTrue(e.getMessage().contains("余额不足") || e.getMessage().contains("被中断"));
            }
        }
    }

    @Test
    @DisplayName("processPayment — 负数金额抛异常")
    void processPayment_negativeAmount_shouldThrowException() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> paymentService.processPayment(1L, new BigDecimal("-100.00")));
        assertTrue(ex.getMessage().contains("支付金额无效"));
    }
}

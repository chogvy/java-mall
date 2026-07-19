package com.freshmart.payment.controller;

import com.freshmart.payment.service.PaymentService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PaymentController.class)
@DisplayName("支付控制器单元测试")
class PaymentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private PaymentService paymentService;

    @Test
    @DisplayName("POST /api/payments/pay — 支付成功")
    void pay_shouldReturnSuccess() throws Exception {
        when(paymentService.processPayment(anyLong(), any(BigDecimal.class)))
                .thenReturn("支付成功，订单号: 1");

        mockMvc.perform(post("/api/payments/pay")
                        .param("orderId", "1")
                        .param("amount", "39.80"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("success"))
                .andExpect(jsonPath("$.data").value("支付成功，订单号: 1"));

        verify(paymentService, times(1)).processPayment(1L, new BigDecimal("39.80"));
    }

    @Test
    @DisplayName("POST /api/payments/pay — 支付业务异常（余额不足）返回降级结果")
    void pay_withInsufficientBalance_shouldReturnFallback() throws Exception {
        when(paymentService.processPayment(anyLong(), any(BigDecimal.class)))
                .thenThrow(new RuntimeException("支付失败，余额不足"));

        mockMvc.perform(post("/api/payments/pay")
                        .param("orderId", "1")
                        .param("amount", "999.00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("success"))
                .andExpect(jsonPath("$.data").value("支付失败，账户余额不足，请充值后重试"));
    }

    @Test
    @DisplayName("GET /api/payments/health — 健康检查")
    void health_shouldReturnRunning() throws Exception {
        mockMvc.perform(get("/api/payments/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("payment-service is running"));
    }
}

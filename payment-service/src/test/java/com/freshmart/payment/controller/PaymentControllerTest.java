package com.freshmart.payment.controller;

import com.freshmart.payment.service.PaymentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("支付控制器单元测试")
class PaymentControllerTest {

    @Mock
    private PaymentService paymentService;

    @InjectMocks
    private PaymentController controller;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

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
    @DisplayName("POST /api/payments/pay — 支付业务异常返回降级结果")
    void pay_withException_shouldReturnFallback() throws Exception {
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

package com.freshmart.order.controller;

import com.alibaba.fastjson.JSON;
import com.freshmart.order.dto.OrderDTO;
import com.freshmart.order.entity.Order;
import com.freshmart.order.rocketmq.producer.MessageProducer;
import com.freshmart.order.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("订单控制器单元测试")
class OrderControllerTest {

    @Mock
    private OrderService orderService;

    @Mock
    private MessageProducer messageProducer;

    @InjectMocks
    private OrderController controller;

    private MockMvc mockMvc;
    private OrderDTO orderDTO;
    private Order order;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();

        orderDTO = new OrderDTO();
        orderDTO.setUserId(1001L);
        orderDTO.setProductId(1L);
        orderDTO.setProductName("新鲜有机蔬菜");
        orderDTO.setQuantity(2);
        orderDTO.setAmount(new BigDecimal("39.80"));

        order = new Order();
        order.setId(1L);
        order.setOrderNo("ORD1234567890abcd");
        order.setUserId(1001L);
        order.setProductId(1L);
        order.setProductName("新鲜有机蔬菜");
        order.setQuantity(2);
        order.setAmount(new BigDecimal("39.80"));
        order.setStatus(0);
    }

    @Test
    @DisplayName("POST /api/orders/create — 下单成功返回订单数据")
    void createOrder_success_shouldReturnOrder() throws Exception {
        doNothing().when(messageProducer).sendTransactionMessage(any(OrderDTO.class), anyString());
        when(orderService.getOrderByOrderNo(anyString())).thenReturn(order);

        mockMvc.perform(post("/api/orders/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON.toJSONString(orderDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("下单成功"))
                .andExpect(jsonPath("$.data.orderNo").isNotEmpty());

        verify(messageProducer, times(1)).sendTransactionMessage(any(OrderDTO.class), anyString());
    }

    @Test
    @DisplayName("POST /api/orders/create — 下单失败（库存不足）返回 500")
    void createOrder_fail_shouldReturnError() throws Exception {
        doNothing().when(messageProducer).sendTransactionMessage(any(OrderDTO.class), anyString());
        when(orderService.getOrderByOrderNo(anyString())).thenReturn(null);

        mockMvc.perform(post("/api/orders/create")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(JSON.toJSONString(orderDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.message").value("下单失败，库存不足或商品不存在"));
    }

    @Test
    @DisplayName("GET /api/orders/{orderNo} — 查询订单成功")
    void getOrder_found_shouldReturnOrder() throws Exception {
        when(orderService.getOrderByOrderNo("ORD1234567890abcd")).thenReturn(order);

        mockMvc.perform(get("/api/orders/{orderNo}", "ORD1234567890abcd"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.productName").value("新鲜有机蔬菜"))
                .andExpect(jsonPath("$.data.amount").value(39.80));

        verify(orderService, times(1)).getOrderByOrderNo("ORD1234567890abcd");
    }

    @Test
    @DisplayName("GET /api/orders/{orderNo} — 订单不存在返回 404")
    void getOrder_notFound_shouldReturn404() throws Exception {
        when(orderService.getOrderByOrderNo("NONEXIST")).thenReturn(null);

        mockMvc.perform(get("/api/orders/{orderNo}", "NONEXIST"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(404))
                .andExpect(jsonPath("$.message").value("订单不存在"));
    }

    @Test
    @DisplayName("GET /api/orders/health — 健康检查")
    void health_shouldReturnUp() throws Exception {
        mockMvc.perform(get("/api/orders/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.service").value("order-service"));
    }
}

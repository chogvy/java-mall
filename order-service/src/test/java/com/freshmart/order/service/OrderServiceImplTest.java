package com.freshmart.order.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.freshmart.order.entity.Order;
import com.freshmart.order.mapper.OrderMapper;
import com.freshmart.order.service.impl.OrderServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("订单服务实现单元测试")
class OrderServiceImplTest {

    @Mock
    private OrderMapper orderMapper;

    @InjectMocks
    private OrderServiceImpl orderService;

    private Order order;

    @BeforeEach
    void setUp() {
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
    @DisplayName("getOrderByOrderNo — 根据订单号查询成功")
    void getOrderByOrderNo_shouldReturnOrder() {
        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(order);

        Order result = orderService.getOrderByOrderNo("ORD1234567890abcd");

        assertNotNull(result);
        assertEquals("ORD1234567890abcd", result.getOrderNo());
        assertEquals("新鲜有机蔬菜", result.getProductName());
        verify(orderMapper, times(1)).selectOne(any(LambdaQueryWrapper.class));
    }

    @Test
    @DisplayName("getOrderByOrderNo — 订单号不存在返回 null")
    void getOrderByOrderNo_notFound_shouldReturnNull() {
        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);

        Order result = orderService.getOrderByOrderNo("NONEXIST");

        assertNull(result);
    }

    @Test
    @DisplayName("cancelOrder — 取消待支付订单成功")
    void cancelOrder_pending_shouldCancelSuccessfully() {
        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(order);
        when(orderMapper.updateById(any(Order.class))).thenReturn(1);

        boolean result = orderService.cancelOrder("ORD1234567890abcd", "用户主动取消");

        assertTrue(result);
        assertEquals(2, order.getStatus()); // 已取消
        verify(orderMapper, times(1)).updateById(any(Order.class));
    }

    @Test
    @DisplayName("cancelOrder — 订单不存在返回 false")
    void cancelOrder_notFound_shouldReturnFalse() {
        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);

        boolean result = orderService.cancelOrder("NONEXIST", "测试取消");

        assertFalse(result);
        verify(orderMapper, never()).updateById(any(Order.class));
    }

    @Test
    @DisplayName("cancelOrder — 已支付订单取消失败")
    void cancelOrder_paid_shouldReturnFalse() {
        order.setStatus(1); // 已支付
        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(order);

        boolean result = orderService.cancelOrder("ORD1234567890abcd", "尝试取消已支付");

        assertFalse(result);
        verify(orderMapper, never()).updateById(any(Order.class));
    }

    @Test
    @DisplayName("cancelOrder — 已取消订单重复取消返回 false")
    void cancelOrder_alreadyCancelled_shouldReturnFalse() {
        order.setStatus(2); // 已取消
        when(orderMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(order);

        boolean result = orderService.cancelOrder("ORD1234567890abcd", "重复取消");

        assertFalse(result);
        verify(orderMapper, never()).updateById(any(Order.class));
    }
}

package com.freshmart.order.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.freshmart.order.entity.Order;
import com.freshmart.order.mapper.OrderMapper;
import com.freshmart.order.service.OrderService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class OrderServiceImpl extends ServiceImpl<OrderMapper, Order> implements OrderService {
    @Override
    public Order getOrderByOrderNo(String orderNo) {
        return getOne(new LambdaQueryWrapper<Order>().eq(Order::getOrderNo, orderNo));
    }

    @Override
    @Transactional
    public boolean cancelOrder(String orderNo, String reason) {
        Order order = getOrderByOrderNo(orderNo);
        if (order == null) {
            log.warn("订单不存在: {}", orderNo);
            return false;
        }
        if (order.getStatus() == 0) {
            order.setStatus(2);
            updateById(order);
            log.info("订单已取消: {}, 原因: {}", orderNo, reason);
            return true;
        }
        log.info("订单无法取消: {}, 当前状态: {}", orderNo, order.getStatus());
        return false;
    }
}

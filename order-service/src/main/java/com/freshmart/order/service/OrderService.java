package com.freshmart.order.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.freshmart.order.entity.Order;

public interface OrderService extends IService<Order> {
    Order getOrderByOrderNo(String orderNo);
    boolean cancelOrder(String orderNo, String reason);
}

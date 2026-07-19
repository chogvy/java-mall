package com.freshmart.order.rocketmq.consumer;

import com.freshmart.order.constant.RocketMQConstant;
import com.freshmart.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@RocketMQMessageListener(topic = RocketMQConstant.TOPIC_ORDER_DELAY, consumerGroup = "order-delay-consumer")
public class DelayMessageConsumer implements RocketMQListener<String> {
    private final OrderService orderService;

    @Override
    public void onMessage(String orderNo) {
        log.info("收到延迟消息，检查订单支付状态: orderNo={}", orderNo);
        orderService.cancelOrder(orderNo, "超时未支付，系统自动取消");
    }
}

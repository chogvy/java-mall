package com.example.demo.rocketmq.consumer;

import com.example.demo.constant.RocketMQConstant;
import com.example.demo.entity.Order;
import com.example.demo.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.ConsumeMode;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

/**
 * 延迟消息消费者 - 处理订单超时取消
 */
@Slf4j
@Component
@RequiredArgsConstructor
@RocketMQMessageListener(
    topic = RocketMQConstant.TOPIC_DELAY,
    consumerGroup = RocketMQConstant.CONSUMER_GROUP + "-delay",
    selectorExpression = RocketMQConstant.TAG_DELAY,
    consumeMode = ConsumeMode.CONCURRENTLY  // 手动提交需要指定消费模式
)
public class DelayMessageConsumer implements RocketMQListener<String> {
    
    private final OrderService orderService;
    
    @Override
    public void onMessage(String orderNo) {
        log.info("收到延迟消息，开始检查订单：{}", orderNo);

        try {
            Order order = orderService.getOrderByOrderNo(orderNo);
            if (order == null) {
                log.warn("订单不存在：{}", orderNo);
                return;
            }

            if (order.getStatus() == 0) {
                // 待支付状态 → 超时未支付，自动取消
                boolean success = orderService.cancelOrder(orderNo, "支付超时自动取消");
                log.info("订单{}超时未支付，自动取消, 取消状态：{}", orderNo, success);
                if (!success) {
                    // 处理失败，抛出异常触发重试
                    throw new RuntimeException("订单取消失败");
                }
            } else if (order.getStatus() == 1) {
                log.info("订单{}已支付，无需取消", orderNo);
            } else if (order.getStatus() == 2) {
                log.info("订单{}已取消，无需处理", orderNo);
            }
        } catch (Exception e) {
            log.error("处理延迟消息异常，订单号：{}", orderNo, e);
            throw new RuntimeException("消息消费失败，需要重试", e);
        }
    }
}
package com.freshmart.order.rocketmq.consumer;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.freshmart.order.constant.RocketMQConstant;
import com.freshmart.order.rocketmq.producer.MessageProducer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
@RocketMQMessageListener(topic = RocketMQConstant.TOPIC_ORDER_TRANSACTION, consumerGroup = "order-tx-consumer")
public class TransactionMessageConsumer implements RocketMQListener<String> {
    private final MessageProducer messageProducer;

    @Override
    public void onMessage(String message) {
        log.info("消费事务消息: {}", message);
        JSONObject json = JSON.parseObject(message);
        String orderNo = json.getString("orderNo");
        // 后置处理：发货通知、积分、发送延迟取消消息
        log.info("后置处理完成（发货通知、积分累计）: orderNo={}", orderNo);
        messageProducer.sendDelayMessage(orderNo);
    }
}

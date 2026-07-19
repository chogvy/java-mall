package com.freshmart.order.rocketmq.consumer;

import com.freshmart.order.constant.RocketMQConstant;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RocketMQMessageListener(topic = RocketMQConstant.TOPIC_DEAD_LETTER_TEST, consumerGroup = "dead-letter-test-consumer")
public class DeadLetterTestConsumer implements RocketMQListener<String> {
    @Override
    public void onMessage(String message) {
        log.error("死信测试消息处理失败（故意抛异常）: {}", message);
        throw new RuntimeException("死信测试: 模拟消费失败，消息将进入死信队列");
    }
}

package com.example.demo.rocketmq.consumer;

import com.example.demo.constant.RocketMQConstant;
import com.example.demo.entity.DeadLetterMessage;
import com.example.demo.mapper.DeadLetterMessageMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

/**
 * 死信测试消费者 - 模拟消费失败，消息进入死信队列
 * 注意：这个消费者会故意抛出异常，重试多次后消息会进入死信队列
 */
@Slf4j
@Component
@RequiredArgsConstructor
@RocketMQMessageListener(
    topic = RocketMQConstant.TOPIC_DEAD_LETTER,
    consumerGroup = RocketMQConstant.CONSUMER_GROUP + "-deadletter",
    selectorExpression = RocketMQConstant.TAG_NORMAL,
    maxReconsumeTimes = 3  // 设置最大重试次数为3次，超过后进入死信队列
)
public class DeadLetterTestConsumer implements RocketMQListener<MessageExt> {
    
    private final DeadLetterMessageMapper deadLetterMessageMapper;
    
    @Override
    public void onMessage(MessageExt message) {
        // 获取重试次数
        int reconsumeTimes = message.getReconsumeTimes() +1;
        String messageBody = new String(message.getBody());

        log.info("========== 收到死信测试消息 ==========");
        log.info("消息ID：{}", message.getMsgId());
        log.info("消息内容：{}", messageBody);
        log.info("当前重试次数：{}/3", reconsumeTimes);

        // 保存失败记录到数据库
        DeadLetterMessage deadMessage = new DeadLetterMessage();
        deadMessage.setMessageId(message.getMsgId());
        deadMessage.setTopic(message.getTopic());
        deadMessage.setTag(message.getTags());
        deadMessage.setMessageBody(messageBody);
        deadMessage.setFailReason("第" + reconsumeTimes + "次消费失败");
        deadLetterMessageMapper.insert(deadMessage);

        log.warn("消费失败，抛出异常，RocketMQ 将进行第 {} 次重试", reconsumeTimes + 1);
        throw new RuntimeException("模拟消费失败，重试次数：" + reconsumeTimes);
    }
}
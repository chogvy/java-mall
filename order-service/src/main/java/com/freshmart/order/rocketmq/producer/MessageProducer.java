package com.freshmart.order.rocketmq.producer;

import com.alibaba.fastjson.JSON;
import com.freshmart.order.constant.RocketMQConstant;
import com.freshmart.order.dto.OrderDTO;
import com.freshmart.order.dto.TransactionMessageDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class MessageProducer {
    private final RocketMQTemplate rocketMQTemplate;

    public void sendTransactionMessage(OrderDTO orderDTO, String orderNo) {
        String transactionId = UUID.randomUUID().toString();
        TransactionMessageDTO messageDTO = new TransactionMessageDTO();
        messageDTO.setTransactionId(transactionId);
        messageDTO.setOrderNo(orderNo);
        messageDTO.setRetryCount(0);

        Message<String> message = MessageBuilder
                .withPayload(JSON.toJSONString(messageDTO))
                .setHeader("transactionId", transactionId)
                .setHeader("bizType", RocketMQConstant.BIZ_TYPE_ORDER_CREATION)
                .build();

        rocketMQTemplate.sendMessageInTransaction(
                RocketMQConstant.TOPIC_ORDER_TRANSACTION, message, orderDTO);
        log.info("发送事务半消息: transactionId={}, orderNo={}", transactionId, orderNo);
    }

    public void sendDelayMessage(String orderNo) {
        Message<String> message = MessageBuilder
                .withPayload(orderNo)
                .build();
        // 延迟级别3 = 10秒（模拟30分钟未支付取消）
        rocketMQTemplate.syncSend(RocketMQConstant.TOPIC_ORDER_DELAY, message, 3000, 3);
        log.info("发送延迟取消消息: orderNo={}", orderNo);
    }

    public void sendDeadLetterTestMessage() {
        rocketMQTemplate.convertAndSend(RocketMQConstant.TOPIC_DEAD_LETTER_TEST, "死信测试消息");
        log.info("发送死信测试消息");
    }
}

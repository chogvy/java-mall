package com.example.demo.rocketmq.producer;

import com.example.demo.constant.RocketMQConstant;
import com.example.demo.dto.OrderDTO;
import com.example.demo.dto.TransactionMessageDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.apache.rocketmq.spring.support.RocketMQHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class MessageProducer {

    private final RocketMQTemplate rocketMQTemplate;
    private final ObjectMapper objectMapper;

    /**
     * 发送延迟消息 —— 订单超时未支付自动取消
     */
    public void sendDelayMessage(String orderNo) {
        Message<String> message = MessageBuilder
                .withPayload(orderNo)
                .setHeader(RocketMQHeaders.KEYS, orderNo)
                .build();

        SendResult sendResult = rocketMQTemplate.syncSend(
                RocketMQConstant.TOPIC_DELAY + ":" + RocketMQConstant.TAG_DELAY,
                message,
                3000,
                RocketMQConstant.DELAY_LEVEL_10_SEC
        );

        log.info("延迟取消消息已发送，orderNo：{}，msgId：{}", orderNo, sendResult.getMsgId());
    }

    /**
     * 发送事务消息（半消息）—— 下单核心流程。
     * 本地事务在 TransactionMessageListener#executeLocalTransaction 中执行，
     * 完成「扣减库存 + 创建订单 + 记录事务消息」的原子操作。
     *
     * @param orderDTO 订单信息，作为 arg 传入 executeLocalTransaction
     * @param orderNo  预生成的订单号
     */
    @SneakyThrows
    public void sendTransactionMessage(OrderDTO orderDTO, String orderNo) {
        String transactionId = UUID.randomUUID().toString();

        TransactionMessageDTO messageDTO = new TransactionMessageDTO();
        messageDTO.setTransactionId(transactionId);
        messageDTO.setOrderNo(orderNo);
        messageDTO.setBizType(RocketMQConstant.BIZ_TYPE_ORDER_CREATION);

        // 用 JSON 字符串作为消息体，避免反序列化时类型丢失
        String payload = objectMapper.writeValueAsString(messageDTO);

        Message<String> message = MessageBuilder
                .withPayload(payload)
                .setHeader(RocketMQHeaders.TRANSACTION_ID, transactionId)
                .setHeader(RocketMQHeaders.KEYS, orderNo)
                .build();

        rocketMQTemplate.sendMessageInTransaction(
                RocketMQConstant.TOPIC_TRANSACTION + ":" + RocketMQConstant.TAG_TRANSACTION,
                message,
                orderDTO
        );

        log.info("事务半消息已发送，transactionId：{}，orderNo：{}", transactionId, orderNo);
    }

    /**
     * 发送死信测试消息
     */
    public void sendDeadLetterTestMessage() {
        String messageBody = "这是一条会失败的消息，将进入死信队列";
        Message<String> message = MessageBuilder
                .withPayload(messageBody)
                .setHeader(RocketMQHeaders.KEYS, UUID.randomUUID().toString())
                .build();

        rocketMQTemplate.syncSend(
                RocketMQConstant.TOPIC_DEAD_LETTER + ":" + RocketMQConstant.TAG_NORMAL,
                message
        );

        log.info("死信测试消息已发送");
    }
}
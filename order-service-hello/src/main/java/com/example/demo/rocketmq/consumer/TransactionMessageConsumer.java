package com.example.demo.rocketmq.consumer;

import com.example.demo.constant.RocketMQConstant;
import com.example.demo.dto.TransactionMessageDTO;
import com.example.demo.entity.Order;
import com.example.demo.entity.TransactionMessage;
import com.example.demo.rocketmq.producer.MessageProducer;
import com.example.demo.service.OrderService;
import com.example.demo.service.TransactionMessageService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

/**
 * 事务消息消费者 —— 订单创建成功后的后续业务处理。
 * 这里只做非关键路径操作：发送通知、积分累计、超时取消延迟消息等。
 * 核心业务（库存扣减、订单落库）已在本地事务中完成。
 */
@Slf4j
@Component
@RequiredArgsConstructor
@RocketMQMessageListener(
    topic = RocketMQConstant.TOPIC_TRANSACTION,
    consumerGroup = RocketMQConstant.CONSUMER_GROUP + "-transaction",
    selectorExpression = RocketMQConstant.TAG_TRANSACTION
)
public class TransactionMessageConsumer implements RocketMQListener<String> {

    private final TransactionMessageService transactionMessageService;
    private final OrderService orderService;
    private final MessageProducer messageProducer;
    private final ObjectMapper objectMapper;

    @Override
    @SneakyThrows
    public void onMessage(String json) {
        TransactionMessageDTO messageDTO = objectMapper.readValue(json, TransactionMessageDTO.class);

        String transactionId = messageDTO.getTransactionId();
        String orderNo = messageDTO.getOrderNo();
        log.info("收到事务消息，开始处理后续业务，transactionId：{}，orderNo：{}", transactionId, orderNo);

        // 1. 二次确认：查事务记录确保已提交
        TransactionMessage tm = transactionMessageService.getByTransactionId(transactionId);
        if (tm == null || tm.getStatus() != 1) {
            log.warn("事务未提交或不存在，跳过后续处理，transactionId：{}", transactionId);
            return;
        }

        // 2. 查订单确认存在
        Order order = orderService.getOrderByOrderNo(orderNo);
        if (order == null) {
            log.error("订单不存在，orderNo：{}", orderNo);
            return;
        }

        // 3. 发送下单成功通知（短信/推送/邮件）
        sendOrderNotification(order);

        // 4. 发放积分（下单赠送积分）
        awardLoyaltyPoints(order);

        // 5. 发送延迟消息，30分钟后检查是否支付，未支付自动取消
        messageProducer.sendDelayMessage(orderNo);

        log.info("订单后续业务处理完成，orderNo：{}", orderNo);
    }

    private void sendOrderNotification(Order order) {
        log.info("[通知] 用户{}，您的订单{}已创建成功，商品：{}，金额：{}元，请尽快支付。",
                order.getUserId(), order.getOrderNo(), order.getProductName(), order.getAmount());
    }

    private void awardLoyaltyPoints(Order order) {
        int points = order.getAmount().intValue() / 10;
        log.info("[积分] 用户{}，订单{}赠送{}积分。", order.getUserId(), order.getOrderNo(), points);
    }
}
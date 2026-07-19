package com.freshmart.notification.consumer;

import com.freshmart.notification.service.FreemarkerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Component
@RequiredArgsConstructor
@RocketMQMessageListener(topic = "order-transaction-topic", consumerGroup = "notification-order-consumer")
public class OrderNotificationConsumer implements RocketMQListener<String> {
    private final FreemarkerService freemarkerService;

    @Override
    public void onMessage(String message) {
        log.info("收到订单消息，准备发送确认邮件: {}", message);
        Map<String, Object> data = new HashMap<>();
        data.put("orderNo", "ORD" + System.currentTimeMillis());
        data.put("productName", "新鲜有机蔬菜");
        data.put("quantity", 2);
        data.put("amount", "¥39.80");
        data.put("address", "北京市朝阳区xx路xx号");
        data.put("createTime", LocalDateTime.now().toString());
        String emailContent = freemarkerService.render("order-confirmation.ftl", data);
        log.info("========== 订单确认邮件 ==========\n{}\n================================", emailContent);
    }
}

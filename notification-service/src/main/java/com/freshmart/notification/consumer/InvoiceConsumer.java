package com.freshmart.notification.consumer;

import com.freshmart.notification.service.VelocityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

import java.util.*;

@Slf4j
@Component
@RequiredArgsConstructor
@RocketMQMessageListener(topic = "payment-topic", consumerGroup = "notification-invoice-consumer")
public class InvoiceConsumer implements RocketMQListener<String> {
    private final VelocityService velocityService;

    @Override
    public void onMessage(String message) {
        log.info("收到支付成功消息，准备生成电子发票: {}", message);
        Map<String, Object> data = new HashMap<>();
        data.put("invoiceNo", "INV" + System.currentTimeMillis());
        data.put("orderNo", "ORD" + System.currentTimeMillis());
        data.put("productList", Arrays.asList("新鲜有机蔬菜 x2 ¥39.80", "红富士苹果 x1 ¥29.90"));
        data.put("totalAmount", "¥69.70");
        data.put("taxNo", "91110108MA01XXXXX");
        data.put("issueDate", java.time.LocalDate.now().toString());
        String invoiceContent = velocityService.render("templates/invoice.vm", data);
        log.info("========== 电子发票 ==========\n{}\n============================", invoiceContent);
    }
}

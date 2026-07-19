package com.freshmart.notification.consumer;

import com.freshmart.notification.service.FreemarkerService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("订单通知消费者单元测试")
class OrderNotificationConsumerTest {

    @Mock
    private FreemarkerService freemarkerService;

    @InjectMocks
    private OrderNotificationConsumer consumer;

    @Test
    @DisplayName("onMessage — 收到订单消息后渲染确认邮件")
    void onMessage_shouldRenderEmail() {
        when(freemarkerService.render(eq("order-confirmation.ftl"), anyMap()))
                .thenReturn("<html>订单确认邮件内容</html>");

        consumer.onMessage("{\"orderNo\":\"ORD123\",\"userId\":1001}");

        verify(freemarkerService, times(1))
                .render(eq("order-confirmation.ftl"), anyMap());
    }

    @Test
    @DisplayName("onMessage — 渲染失败不抛异常")
    void onMessage_renderFail_shouldNotThrow() {
        when(freemarkerService.render(anyString(), anyMap()))
                .thenThrow(new RuntimeException("模板渲染失败"));

        // 不应向上抛出异常，避免影响 RocketMQ 消费
        consumer.onMessage("{\"orderNo\":\"ORD123\"}");

        verify(freemarkerService, times(1)).render(anyString(), anyMap());
    }
}

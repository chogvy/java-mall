package com.freshmart.notification.consumer;

import com.freshmart.notification.service.VelocityService;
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
@DisplayName("发票消费者单元测试")
class InvoiceConsumerTest {

    @Mock
    private VelocityService velocityService;

    @InjectMocks
    private InvoiceConsumer consumer;

    @Test
    @DisplayName("onMessage — 收到支付消息后渲染电子发票")
    void onMessage_shouldRenderInvoice() {
        when(velocityService.render(eq("templates/invoice.vm"), anyMap()))
                .thenReturn("<html>电子发票内容</html>");

        consumer.onMessage("{\"orderNo\":\"ORD123\",\"paymentStatus\":\"PAID\"}");

        verify(velocityService, times(1))
                .render(eq("templates/invoice.vm"), anyMap());
    }

    @Test
    @DisplayName("onMessage — 渲染失败不抛异常")
    void onMessage_renderFail_shouldNotThrow() {
        when(velocityService.render(anyString(), anyMap()))
                .thenThrow(new RuntimeException("Velocity 渲染失败"));

        consumer.onMessage("{\"orderNo\":\"ORD123\"}");

        verify(velocityService, times(1)).render(anyString(), anyMap());
    }
}

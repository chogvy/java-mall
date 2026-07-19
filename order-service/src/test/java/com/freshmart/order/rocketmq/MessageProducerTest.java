package com.freshmart.order.rocketmq;

import com.alibaba.fastjson.JSON;
import com.freshmart.order.constant.RocketMQConstant;
import com.freshmart.order.dto.OrderDTO;
import com.freshmart.order.dto.TransactionMessageDTO;
import com.freshmart.order.rocketmq.producer.MessageProducer;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.client.producer.SendStatus;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.Message;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("RocketMQ 消息生产者单元测试")
class MessageProducerTest {

    @Mock
    private RocketMQTemplate rocketMQTemplate;

    @InjectMocks
    private MessageProducer messageProducer;

    private OrderDTO orderDTO;
    private String orderNo;

    @BeforeEach
    void setUp() {
        orderDTO = new OrderDTO();
        orderDTO.setUserId(1001L);
        orderDTO.setProductId(1L);
        orderDTO.setProductName("新鲜有机蔬菜");
        orderDTO.setQuantity(2);
        orderDTO.setAmount(new BigDecimal("39.80"));
        orderNo = "ORD1234567890abcd";
    }

    @Test
    @DisplayName("发送事务半消息成功")
    void sendTransactionMessage_shouldSendToRocketMQ() {
        doNothing().when(rocketMQTemplate).sendMessageInTransaction(
                anyString(), any(Message.class), any());

        messageProducer.sendTransactionMessage(orderDTO, orderNo);

        verify(rocketMQTemplate, times(1))
                .sendMessageInTransaction(
                        eq(RocketMQConstant.TOPIC_ORDER_TRANSACTION),
                        any(Message.class),
                        eq(orderDTO));
    }

    @Test
    @DisplayName("发送延迟取消消息成功")
    void sendDelayMessage_shouldSendWithDelay() {
        SendResult sendResult = new SendResult();
        sendResult.setSendStatus(SendStatus.SEND_OK);
        when(rocketMQTemplate.syncSend(anyString(), any(Message.class), anyLong(), anyInt()))
                .thenReturn(sendResult);

        messageProducer.sendDelayMessage(orderNo);

        verify(rocketMQTemplate, times(1))
                .syncSend(eq(RocketMQConstant.TOPIC_ORDER_DELAY), any(Message.class), eq(3000L), eq(3));
    }

    @Test
    @DisplayName("发送死信测试消息成功")
    void sendDeadLetterTestMessage_shouldSend() {
        doNothing().when(rocketMQTemplate).convertAndSend(anyString(), anyString());

        messageProducer.sendDeadLetterTestMessage();

        verify(rocketMQTemplate, times(1))
                .convertAndSend(eq(RocketMQConstant.TOPIC_DEAD_LETTER_TEST), eq("死信测试消息"));
    }

    @Test
    @DisplayName("事务消息体包含正确的 header")
    void sendTransactionMessage_shouldSetCorrectHeaders() {
        ArgumentCaptor<Message<String>> messageCaptor = ArgumentCaptor.forClass(Message.class);
        doNothing().when(rocketMQTemplate).sendMessageInTransaction(
                anyString(), messageCaptor.capture(), any());

        messageProducer.sendTransactionMessage(orderDTO, orderNo);

        Message<String> sent = messageCaptor.getValue();
        assertNotNull(sent.getHeaders().get("transactionId"));
        assertEquals(RocketMQConstant.BIZ_TYPE_ORDER_CREATION,
                sent.getHeaders().get("bizType"));

        TransactionMessageDTO dto = JSON.parseObject(sent.getPayload(), TransactionMessageDTO.class);
        assertEquals(orderNo, dto.getOrderNo());
    }
}

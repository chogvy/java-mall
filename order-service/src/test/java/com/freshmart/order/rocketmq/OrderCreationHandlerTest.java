package com.freshmart.order.rocketmq;

import com.alibaba.fastjson.JSON;
import com.freshmart.order.constant.RocketMQConstant;
import com.freshmart.order.dto.OrderDTO;
import com.freshmart.order.dto.TransactionMessageDTO;
import com.freshmart.order.rocketmq.transaction.OrderCreationHandler;
import com.freshmart.order.service.TransactionMessageService;
import org.apache.rocketmq.spring.core.RocketMQLocalTransactionState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("订单事务处理器单元测试")
class OrderCreationHandlerTest {

    @Mock
    private TransactionMessageService transactionMessageService;

    @InjectMocks
    private OrderCreationHandler handler;

    private TransactionMessageDTO messageDTO;
    private OrderDTO orderDTO;
    private Message<String> message;

    @BeforeEach
    void setUp() {
        messageDTO = new TransactionMessageDTO();
        messageDTO.setTransactionId("tx-12345");
        messageDTO.setOrderNo("ORD1234567890abcd");
        messageDTO.setRetryCount(0);

        orderDTO = new OrderDTO();
        orderDTO.setUserId(1001L);
        orderDTO.setProductId(1L);
        orderDTO.setProductName("新鲜有机蔬菜");
        orderDTO.setQuantity(2);
        orderDTO.setAmount(new BigDecimal("39.80"));

        message = MessageBuilder
                .withPayload(JSON.toJSONString(messageDTO))
                .setHeader("transactionId", "tx-12345")
                .setHeader("bizType", RocketMQConstant.BIZ_TYPE_ORDER_CREATION)
                .build();
    }

    @Test
    @DisplayName("getBizType — 返回下单业务类型")
    void getBizType_shouldReturnOrderCreation() {
        assertEquals(RocketMQConstant.BIZ_TYPE_ORDER_CREATION, handler.getBizType());
    }

    @Test
    @DisplayName("本地事务执行成功 — 返回 COMMIT")
    void executeLocalTransaction_success_shouldCommit() {
        when(transactionMessageService.processOrderCreation(
                any(TransactionMessageDTO.class), any(OrderDTO.class))).thenReturn(true);

        RocketMQLocalTransactionState state = handler.executeLocalTransaction(
                message, messageDTO, orderDTO);

        assertEquals(RocketMQLocalTransactionState.COMMIT, state);
        verify(transactionMessageService, times(1))
                .processOrderCreation(any(TransactionMessageDTO.class), eq(orderDTO));
    }

    @Test
    @DisplayName("本地事务执行失败（库存不足）— 返回 ROLLBACK")
    void executeLocalTransaction_fail_shouldRollback() {
        when(transactionMessageService.processOrderCreation(
                any(TransactionMessageDTO.class), any(OrderDTO.class))).thenReturn(false);

        RocketMQLocalTransactionState state = handler.executeLocalTransaction(
                message, messageDTO, orderDTO);

        assertEquals(RocketMQLocalTransactionState.ROLLBACK, state);
    }

    @Test
    @DisplayName("本地事务抛异常 — 返回 ROLLBACK")
    void executeLocalTransaction_exception_shouldRollback() {
        when(transactionMessageService.processOrderCreation(
                any(TransactionMessageDTO.class), any(OrderDTO.class)))
                .thenThrow(new RuntimeException("数据库连接失败"));

        RocketMQLocalTransactionState state = handler.executeLocalTransaction(
                message, messageDTO, orderDTO);

        assertEquals(RocketMQLocalTransactionState.ROLLBACK, state);
    }
}

package com.freshmart.order.rocketmq.transaction;

import com.freshmart.order.dto.TransactionMessageDTO;
import org.apache.rocketmq.spring.core.RocketMQLocalTransactionState;
import org.springframework.messaging.Message;

public interface TransactionHandler {
    String getBizType();
    RocketMQLocalTransactionState executeLocalTransaction(Message msg, TransactionMessageDTO messageDTO, Object arg);
}

package com.freshmart.order.rocketmq.listener;

import com.alibaba.fastjson.JSON;
import com.freshmart.order.dto.TransactionMessageDTO;
import com.freshmart.order.rocketmq.transaction.TransactionHandler;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQTransactionListener;
import org.apache.rocketmq.spring.core.RocketMQLocalTransactionListener;
import org.apache.rocketmq.spring.core.RocketMQLocalTransactionState;
import org.springframework.messaging.Message;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
@RocketMQTransactionListener
public class TransactionMessageListener implements RocketMQLocalTransactionListener {
    private final Map<String, TransactionHandler> handlerMap = new ConcurrentHashMap<>();

    public TransactionMessageListener(List<TransactionHandler> handlers) {
        for (TransactionHandler handler : handlers) {
            handlerMap.put(handler.getBizType(), handler);
        }
    }

    @Override
    public RocketMQLocalTransactionState executeLocalTransaction(Message msg, Object arg) {
        String bizType = (String) msg.getHeaders().get("bizType");
        TransactionMessageDTO messageDTO = JSON.parseObject((String) msg.getPayload(), TransactionMessageDTO.class);
        TransactionHandler handler = handlerMap.get(bizType);
        if (handler == null) {
            log.error("未找到事务处理器: bizType={}", bizType);
            return RocketMQLocalTransactionState.ROLLBACK;
        }
        return handler.executeLocalTransaction(msg, messageDTO, arg);
    }

    @Override
    public RocketMQLocalTransactionState checkLocalTransaction(Message msg) {
        log.info("事务回查: msgId={}", msg.getHeaders().get("transactionId"));
        return RocketMQLocalTransactionState.COMMIT;
    }
}

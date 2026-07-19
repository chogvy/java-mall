package com.freshmart.order.rocketmq.transaction;

import com.freshmart.order.constant.RocketMQConstant;
import com.freshmart.order.dto.OrderDTO;
import com.freshmart.order.dto.TransactionMessageDTO;
import com.freshmart.order.service.TransactionMessageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.core.RocketMQLocalTransactionState;
import org.springframework.messaging.Message;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class OrderCreationHandler implements TransactionHandler {
    private final TransactionMessageService transactionMessageService;

    @Override
    public String getBizType() { return RocketMQConstant.BIZ_TYPE_ORDER_CREATION; }

    @Override
    public RocketMQLocalTransactionState executeLocalTransaction(
            Message msg, TransactionMessageDTO messageDTO, Object arg) {

        OrderDTO orderDTO = (OrderDTO) arg;
        log.info("执行下单本地事务: transactionId={}, orderNo={}",
                messageDTO.getTransactionId(),
                messageDTO.getOrderNo());

        try {
            boolean success = transactionMessageService.processOrderCreation(messageDTO, orderDTO);
            if (success) {
                log.info("下单事务提交: transactionId={}", messageDTO.getTransactionId());
                return RocketMQLocalTransactionState.COMMIT;
            }
            log.error("下单事务回滚: transactionId={}", messageDTO.getTransactionId());
            return RocketMQLocalTransactionState.ROLLBACK;
        } catch (Exception e) {
            log.error("下单事务异常: transactionId={}", messageDTO.getTransactionId(), e);
            return RocketMQLocalTransactionState.ROLLBACK;
        }
    }
}

package com.example.demo.rocketmq.transaction;

import com.example.demo.constant.RocketMQConstant;
import com.example.demo.dto.OrderDTO;
import com.example.demo.dto.TransactionMessageDTO;
import com.example.demo.service.TransactionMessageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.core.RocketMQLocalTransactionState;
import org.springframework.messaging.Message;
import org.springframework.stereotype.Component;

/**
 * 下单业务的事务处理器。
 * <p>
 * 将 {@code Object arg} 还原为 {@link OrderDTO}，委托
 * {@link TransactionMessageService#processOrderCreation} 执行原子操作：
 * 扣减库存 → 创建订单 → 记录事务消息。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderCreationHandler implements TransactionHandler {

    private final TransactionMessageService transactionMessageService;

    @Override
    public String getBizType() {
        return RocketMQConstant.BIZ_TYPE_ORDER_CREATION;
    }

    @Override
    public RocketMQLocalTransactionState executeLocalTransaction(Message msg, TransactionMessageDTO messageDTO, Object arg) {
        // 仅本 Handler 知道 arg 是 OrderDTO，不影响其他 Handler
        OrderDTO orderDTO = (OrderDTO) arg;

        log.info("执行下单本地事务，transactionId：{}，orderNo：{}，productId：{}",
                messageDTO.getTransactionId(), messageDTO.getOrderNo(), orderDTO.getProductId());

        try {
            boolean success = transactionMessageService.processOrderCreation(messageDTO, orderDTO);
            if (success) {
                log.info("下单本地事务提交成功，transactionId：{}", messageDTO.getTransactionId());
                return RocketMQLocalTransactionState.COMMIT;
            }
            log.error("下单本地事务执行失败，transactionId：{}", messageDTO.getTransactionId());
            return RocketMQLocalTransactionState.ROLLBACK;
        } catch (Exception e) {
            log.error("下单本地事务异常，transactionId：{}", messageDTO.getTransactionId(), e);
            return RocketMQLocalTransactionState.ROLLBACK;
        }
    }
}
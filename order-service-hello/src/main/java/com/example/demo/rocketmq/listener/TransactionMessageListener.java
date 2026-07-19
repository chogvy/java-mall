package com.example.demo.rocketmq.listener;

import com.example.demo.constant.RocketMQConstant;
import com.example.demo.dto.TransactionMessageDTO;
import com.example.demo.entity.TransactionMessage;
import com.example.demo.rocketmq.transaction.TransactionHandler;
import com.example.demo.service.TransactionMessageService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQTransactionListener;
import org.apache.rocketmq.spring.core.RocketMQLocalTransactionListener;
import org.apache.rocketmq.spring.core.RocketMQLocalTransactionState;
import org.springframework.messaging.Message;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Component
@RocketMQTransactionListener
@RequiredArgsConstructor
public class TransactionMessageListener implements RocketMQLocalTransactionListener {

    private final TransactionMessageService transactionMessageService;
    private final ObjectMapper objectMapper;
    private final List<TransactionHandler> transactionHandlers; // 不会为null, 即使没有实现类，这里也会是空的List

    private static final int MAX_RETRY_COUNT = 5;

    /** bizType → Handler 路由表 */
    private Map<String, TransactionHandler> handlerMap;

    @PostConstruct
    public void init() {
        handlerMap = transactionHandlers.stream()
                .collect(Collectors.toMap(
                        TransactionHandler::getBizType,
                        Function.identity(),
                        (existing, replacement) -> replacement
                ));

        log.info("事务消息处理器注册完成：{}", handlerMap.keySet());
    }

    @Override
    public RocketMQLocalTransactionState executeLocalTransaction(Message msg, Object arg) {
        TransactionMessageDTO messageDTO = parsePayload(msg);
        if (messageDTO == null) {
            return RocketMQLocalTransactionState.ROLLBACK;
        }

        // 根据 bizType 路由到对应的处理器；兼容旧消息（bizType 为空时默认为下单）
        String bizType = resolveBizType(messageDTO);
        TransactionHandler handler = handlerMap.get(bizType);
        if (handler == null) {
            log.error("不支持的事务类型：{}，transactionId：{}，orderNo：{}",
                    bizType, messageDTO.getTransactionId(), messageDTO.getOrderNo());
            return RocketMQLocalTransactionState.ROLLBACK;
        }

        log.info("执行本地事务，bizType：{}，transactionId：{}，orderNo：{}",
                bizType, messageDTO.getTransactionId(), messageDTO.getOrderNo());
        return handler.executeLocalTransaction(msg, messageDTO, arg);
    }

    @Override
    public RocketMQLocalTransactionState checkLocalTransaction(Message msg) {
        TransactionMessageDTO messageDTO = parsePayload(msg);
        if (messageDTO == null) {
            return RocketMQLocalTransactionState.ROLLBACK;
        }

        String transactionId = messageDTO.getTransactionId();
        String bizType = resolveBizType(messageDTO);
        TransactionHandler handler = handlerMap.get(bizType);

        log.info("事务回查，bizType：{}，transactionId：{}", bizType, transactionId);

        TransactionMessage tm = transactionMessageService.getByTransactionId(transactionId);

        // Handler 有自定义回查逻辑则优先使用
        if (handler != null) {
            RocketMQLocalTransactionState customState = handler.checkLocalTransaction(messageDTO, tm);
            if (customState != null) {
                log.info("Handler 自定义回查结果：{}，transactionId：{}", customState, transactionId);
                return customState;
            }
        }

        // ========== 默认回查逻辑 ==========
        if (tm == null) {
            log.warn("事务记录不存在，本地事务可能未执行，transactionId：{}", transactionId);
            return RocketMQLocalTransactionState.UNKNOWN;
        }

        switch (tm.getStatus()) {
            case 1:
                log.info("回查结果：已提交，transactionId：{}", transactionId);
                return RocketMQLocalTransactionState.COMMIT;
            case 2:
                log.info("回查结果：已回滚，transactionId：{}", transactionId);
                return RocketMQLocalTransactionState.ROLLBACK;
            default:
                int retryCount = tm.getRetryCount() != null ? tm.getRetryCount() : 0;
                if (retryCount >= MAX_RETRY_COUNT) {
                    log.error("回查次数超限，标记人工介入并回滚，transactionId：{}", transactionId);
                    transactionMessageService.markForManualReview(transactionId);
                    return RocketMQLocalTransactionState.ROLLBACK;
                }
                transactionMessageService.incrementRetryCount(transactionId);
                log.warn("事务状态未知，第{}次回查，transactionId：{}", retryCount + 1, transactionId);
                return RocketMQLocalTransactionState.UNKNOWN;
        }
    }

    /**
     * 解析 bizType，为空时兼容旧消息，默认 {@link RocketMQConstant#BIZ_TYPE_ORDER_CREATION}。
     */
    private String resolveBizType(TransactionMessageDTO dto) {
        String bizType = dto.getBizType();
        return (bizType != null && !bizType.isEmpty()) ? bizType : RocketMQConstant.BIZ_TYPE_ORDER_CREATION;
    }

    /**
     * 解析消息体，兼容 String 和 byte[] 两种类型。
     * RocketMQ 事务回查时消息体可能是 byte[]。
     */
    @SneakyThrows
    private TransactionMessageDTO parsePayload(Message msg) {
        Object payload = msg.getPayload();
        String json;
        if (payload instanceof String) {
            json = (String) payload;
        } else if (payload instanceof byte[]) {
            json = new String((byte[]) payload, StandardCharsets.UTF_8);
        } else {
            log.error("不支持的消息体类型：{}", payload.getClass());
            return null;
        }
        return objectMapper.readValue(json, TransactionMessageDTO.class);
    }
}
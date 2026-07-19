package com.example.demo.rocketmq.transaction;

import com.example.demo.dto.TransactionMessageDTO;
import com.example.demo.entity.TransactionMessage;
import org.apache.rocketmq.spring.core.RocketMQLocalTransactionState;
import org.springframework.messaging.Message;

/**
 * 事务消息业务处理器接口。
 * <p>
 * 每种业务类型实现一个 Handler，通过 {@link #getBizType()} 与
 * TransactionMessageDTO.bizType 一一对应，在 TransactionMessageListener 中按类型路由。
 */
public interface TransactionHandler {

    /**
     * 返回业务类型标识，需与消息体中 TransactionMessageDTO.bizType 一致。
     */
    String getBizType();

    /**
     * 执行本地事务 —— 对应 RocketMQLocalTransactionListener.executeLocalTransaction。
     *
     * @param msg        原始消息（Spring Messaging Message）
     * @param messageDTO 已解析的消息体
     * @param arg        业务参数（由发送方传入 sendMessageInTransaction 的第三个参数）
     * @return 本地事务结果
     */
    RocketMQLocalTransactionState executeLocalTransaction(Message msg, TransactionMessageDTO messageDTO, Object arg);

    /**
     * 可选：自定义事务回查逻辑。
     * <p>
     * 返回非 null 值将覆盖 {@code TransactionMessageListener} 中的默认回查逻辑；
     * 返回 null（默认实现）则使用默认回查（根据 transaction_message 表状态判断）。
     *
     * @param messageDTO 已解析的消息体
     * @param tm         数据库中查到的事务记录，可能为 null
     * @return 自定义回查结果，或 null 表示走默认回查
     */
    default RocketMQLocalTransactionState checkLocalTransaction(TransactionMessageDTO messageDTO, TransactionMessage tm) {
        return null;
    }
}
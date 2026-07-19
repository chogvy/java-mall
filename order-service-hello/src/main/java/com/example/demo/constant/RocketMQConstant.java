package com.example.demo.constant;

public class RocketMQConstant {
    // Topics
    public static final String TOPIC_DELAY = "order-delay-topic";
    public static final String TOPIC_TRANSACTION = "order-transaction-topic";
    public static final String TOPIC_DEAD_LETTER = "order-dead-letter-topic";
    
    // Tags
    public static final String TAG_DELAY = "delay";
    public static final String TAG_TRANSACTION = "transaction";
    public static final String TAG_NORMAL = "normal";
    
    // Consumer Group
    public static final String CONSUMER_GROUP = "order-consumer-group";
    
    // 延迟消息级别：1s, 5s, 10s, 30s, 1m, 2m, 3m, 4m, 5m, 6m, 7m, 8m, 9m, 10m, 20m, 30m, 1h, 2h
    // 这里使用10秒级别
    public static final int DELAY_LEVEL_10_SEC = 3;

    // ==================== 事务消息业务类型 ====================
    /** 下单事务 */
    public static final String BIZ_TYPE_ORDER_CREATION = "ORDER_CREATION";
}
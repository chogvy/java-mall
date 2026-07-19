package com.freshmart.product.consumer;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.freshmart.product.entity.Product;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 消费 Canal 发送的 Kafka 消息，实时同步 Redis 缓存。
 * Canal 监听 product 表的 INSERT / UPDATE / DELETE，保证缓存与数据库一致。
 */
@Component
@Slf4j
public class CanalKafkaConsumer {

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Value("${kafka.topic.canal-product}")
    private String productTopic;

    private static final String CACHE_KEY_PREFIX = "product:";
    private static final long CACHE_EXPIRE_SECONDS = 30 * 60;

    @KafkaListener(topics = "${kafka.topic.canal-product}", groupId = "${spring.kafka.consumer.group-id}")
    public void consumeCanalMessage(String message, Acknowledgment ack) {
        try {
            log.debug("收到 Canal 消息: {}", message);

            JSONObject jsonObject = JSON.parseObject(message);
            String type = jsonObject.getString("type");
            String table = jsonObject.getString("table");

            if (!"product".equals(table)) {
                ack.acknowledge();
                return;
            }

            List<JSONObject> dataList = jsonObject.getJSONArray("data").toJavaList(JSONObject.class);
            if (dataList == null || dataList.isEmpty()) {
                ack.acknowledge();
                return;
            }

            for (JSONObject data : dataList) {
                Product product = data.toJavaObject(Product.class);

                switch (type) {
                    case "INSERT":
                        handleInsert(product);
                        break;
                    case "UPDATE":
                        handleUpdate(product);
                        break;
                    case "DELETE":
                        handleDelete(product);
                        break;
                    default:
                        log.warn("未知事件类型: {}", type);
                }
            }

            ack.acknowledge();
        } catch (Exception e) {
            log.error("消费 Canal 消息失败", e);
        }
    }

    /** 商品上架 → 写入缓存 */
    private void handleInsert(Product product) {
        if (product != null && product.getId() != null) {
            String key = CACHE_KEY_PREFIX + product.getId();
            String json = JSON.toJSONString(product);
            redisTemplate.opsForValue().set(key, json, CACHE_EXPIRE_SECONDS, TimeUnit.SECONDS);
            log.info("缓存写入: key={}, name={}", key, product.getName());
        }
    }

    /** 商品更新 → 删除缓存，下次查询重建 */
    private void handleUpdate(Product product) {
        if (product != null && product.getId() != null) {
            String key = CACHE_KEY_PREFIX + product.getId();
            redisTemplate.delete(key);
            log.info("缓存失效: key={}", key);
        }
    }

    /** 商品下架 → 删除缓存 */
    private void handleDelete(Product product) {
        if (product != null && product.getId() != null) {
            String key = CACHE_KEY_PREFIX + product.getId();
            redisTemplate.delete(key);
            log.info("缓存删除: key={}", key);
        }
    }
}

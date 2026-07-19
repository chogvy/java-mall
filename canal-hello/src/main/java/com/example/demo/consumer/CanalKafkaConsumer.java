package com.example.demo.consumer;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import com.example.demo.entity.User;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
@Slf4j
public class CanalKafkaConsumer {

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Value("${kafka.topic.canal-user}")
    private String userTopic;

    private static final String CACHE_KEY_PREFIX = "user:";
    private static final long CACHE_EXPIRE_SECONDS = 30 * 60;

    @KafkaListener(topics = "${kafka.topic.canal-user}", groupId = "${spring.kafka.consumer.group-id}")
    public void consumeCanalMessage(String message, Acknowledgment ack) {
        try {
            log.info("接收到 Canal Kafka 消息: {}", message);

            // 解析 Canal 消息格式
            JSONObject jsonObject = JSON.parseObject(message);
            
            String type = jsonObject.getString("type");  // INSERT, UPDATE, DELETE
            String table = jsonObject.getString("table");
            
            // 只处理 user 表
            if (!"user".equals(table)) {
                ack.acknowledge();
                return;
            }
            
            // 获取数据列表
            List<JSONObject> dataList = jsonObject.getJSONArray("data").toJavaList(JSONObject.class);
            if (dataList == null || dataList.isEmpty()) {
                ack.acknowledge();
                return;
            }
            
            // 处理每条数据
            for (JSONObject data : dataList) {
                User user = data.toJavaObject(User.class);
                
                switch (type) {
                    case "INSERT":
                        handleInsert(user);
                        break;
                    case "UPDATE":
                        handleUpdate(user);
                        break;
                    case "DELETE":
                        handleDelete(user);
                        break;
                    default:
                        log.warn("未知事件类型: {}", type);
                }
            }
            
            // 手动提交偏移量
            ack.acknowledge();
            
        } catch (Exception e) {
            log.error("消费 Canal 消息失败", e);
            // 不提交，消息会被重新消费
        }
    }
    
    private void handleInsert(User user) {
        if (user != null && user.getId() != null) {
            String key = CACHE_KEY_PREFIX + user.getId();
            String json = JSON.toJSONString(user);
            redisTemplate.opsForValue().set(key, json, CACHE_EXPIRE_SECONDS, TimeUnit.SECONDS);
            log.info("缓存写入成功: key={}, username={}", key, user.getUsername());
        }
    }
    
    private void handleUpdate(User user) {
        if (user != null && user.getId() != null) {
            String key = CACHE_KEY_PREFIX + user.getId();
            // 删除缓存，让下次查询重建
            redisTemplate.delete(key);
            log.info("缓存删除成功: key={}", key);
        }
    }
    
    private void handleDelete(User user) {
        if (user != null && user.getId() != null) {
            String key = CACHE_KEY_PREFIX + user.getId();
            redisTemplate.delete(key);
            log.info("缓存删除成功: key={}", key);
        }
    }
}
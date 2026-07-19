package com.freshmart.product.consumer;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.freshmart.product.entity.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.concurrent.TimeUnit;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Canal Kafka 消费者单元测试")
class CanalKafkaConsumerTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private Acknowledgment ack;

    @InjectMocks
    private CanalKafkaConsumer consumer;

    private JSONObject insertMessage;
    private JSONObject updateMessage;
    private JSONObject deleteMessage;

    @BeforeEach
    void setUp() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        ReflectionTestUtils.setField(consumer, "productTopic", "freshmart-product-canal");

        // 构建 Canal INSERT 消息
        Product product = new Product();
        product.setId(1L);
        product.setName("测试商品");
        product.setPrice(new BigDecimal("10.00"));
        product.setStock(50);

        insertMessage = new JSONObject();
        insertMessage.put("type", "INSERT");
        insertMessage.put("table", "product");
        JSONArray dataArray = new JSONArray();
        dataArray.add(JSON.parseObject(JSON.toJSONString(product)));
        insertMessage.put("data", dataArray);

        updateMessage = new JSONObject();
        updateMessage.put("type", "UPDATE");
        updateMessage.put("table", "product");
        updateMessage.put("data", dataArray);

        deleteMessage = new JSONObject();
        deleteMessage.put("type", "DELETE");
        deleteMessage.put("table", "product");
        deleteMessage.put("data", dataArray);
    }

    @Test
    @DisplayName("消费 INSERT 消息 — 写入 Redis 缓存")
    void consumeCanalMessage_insert_shouldWriteCache() {
        consumer.consumeCanalMessage(JSON.toJSONString(insertMessage), ack);

        verify(valueOperations, times(1))
                .set(eq("product:1"), anyString(), eq(1800L), eq(TimeUnit.SECONDS));
        verify(ack, times(1)).acknowledge();
    }

    @Test
    @DisplayName("消费 UPDATE 消息 — 删除 Redis 缓存")
    void consumeCanalMessage_update_shouldDeleteCache() {
        consumer.consumeCanalMessage(JSON.toJSONString(updateMessage), ack);

        verify(redisTemplate, times(1)).delete("product:1");
        verify(ack, times(1)).acknowledge();
    }

    @Test
    @DisplayName("消费 DELETE 消息 — 删除 Redis 缓存")
    void consumeCanalMessage_delete_shouldDeleteCache() {
        consumer.consumeCanalMessage(JSON.toJSONString(deleteMessage), ack);

        verify(redisTemplate, times(1)).delete("product:1");
        verify(ack, times(1)).acknowledge();
    }

    @Test
    @DisplayName("非 product 表消息 — 忽略并 ack")
    void consumeCanalMessage_otherTable_shouldIgnore() {
        JSONObject otherMsg = new JSONObject();
        otherMsg.put("type", "INSERT");
        otherMsg.put("table", "other_table");
        otherMsg.put("data", new JSONArray());

        consumer.consumeCanalMessage(JSON.toJSONString(otherMsg), ack);

        verify(valueOperations, never()).set(anyString(), anyString(), anyLong(), any(TimeUnit.class));
        verify(ack, times(1)).acknowledge();
    }

    @Test
    @DisplayName("空数据消息 — 忽略并 ack")
    void consumeCanalMessage_emptyData_shouldIgnore() {
        JSONObject emptyMsg = new JSONObject();
        emptyMsg.put("type", "INSERT");
        emptyMsg.put("table", "product");
        emptyMsg.put("data", new JSONArray());

        consumer.consumeCanalMessage(JSON.toJSONString(emptyMsg), ack);

        verify(valueOperations, never()).set(anyString(), anyString(), anyLong(), any(TimeUnit.class));
        verify(ack, times(1)).acknowledge();
    }

    @Test
    @DisplayName("消息处理异常 — 不调用 ack（依赖重试）")
    void consumeCanalMessage_exception_shouldNotAck() {
        doThrow(new RuntimeException("Redis 连接失败"))
                .when(valueOperations).set(anyString(), anyString(), anyLong(), any(TimeUnit.class));

        consumer.consumeCanalMessage(JSON.toJSONString(insertMessage), ack);

        // 异常时不 ack，依赖 Kafka 重试机制
        verify(ack, never()).acknowledge();
    }
}

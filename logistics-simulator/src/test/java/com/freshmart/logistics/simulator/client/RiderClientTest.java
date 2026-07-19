package com.freshmart.logistics.simulator.client;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("骑手客户端单元测试")
class RiderClientTest {

    private RiderClient riderClient;

    @BeforeEach
    void setUp() {
        riderClient = new RiderClient();
        ReflectionTestUtils.setField(riderClient, "host", "localhost");
        ReflectionTestUtils.setField(riderClient, "port", 18888);
        ReflectionTestUtils.setField(riderClient, "riderId", 10086);
    }

    @Test
    @DisplayName("构造 — 默认配置正确")
    void constructor_shouldHaveDefaultConfig() {
        RiderClient defaultClient = new RiderClient();
        assertEquals("localhost", ReflectionTestUtils.getField(defaultClient, "host"));
        assertEquals(8888, ReflectionTestUtils.getField(defaultClient, "port"));
        assertEquals(10086, ReflectionTestUtils.getField(defaultClient, "riderId"));
    }

    @Test
    @DisplayName("构造 — 创建 EventLoopGroup 成功")
    void constructor_shouldCreateEventLoopGroup() {
        RiderClient client = new RiderClient();
        Object group = ReflectionTestUtils.getField(client, "group");
        assertNotNull(group);
        assertNotNull(ReflectionTestUtils.getField(client, "bootstrap"));

        // 清理
        client.shutdown();
    }

    @Test
    @DisplayName("shutdown — 未连接时关闭不抛异常")
    void shutdown_withoutConnect_shouldNotThrow() {
        riderClient.shutdown();

        Object group = ReflectionTestUtils.getField(riderClient, "group");
        // 确保 group 已被关闭
        assertTrue(group == null || ((io.netty.channel.EventLoopGroup) group).isShutdown());
    }

    @Test
    @DisplayName("shutdown — 重复关闭不抛异常")
    void shutdown_twice_shouldNotThrow() {
        riderClient.shutdown();
        assertDoesNotThrow(() -> riderClient.shutdown());
    }
}

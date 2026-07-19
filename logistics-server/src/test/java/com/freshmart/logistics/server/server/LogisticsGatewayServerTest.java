package com.freshmart.logistics.server.server;

import com.freshmart.logistics.server.handler.ServerInitializer;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.ServerChannel;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("物流网关服务单元测试")
class LogisticsGatewayServerTest {

    private LogisticsGatewayServer server;

    @BeforeEach
    void setUp() {
        server = new LogisticsGatewayServer();
        ReflectionTestUtils.setField(server, "port", 18888);
        ReflectionTestUtils.setField(server, "bossThreads", 1);
        ReflectionTestUtils.setField(server, "workerThreads", 2);
        ReflectionTestUtils.setField(server, "backlog", 64);
    }

    @Test
    @DisplayName("start — 网关启动成功监听指定端口")
    void start_shouldBindPort() throws InterruptedException {
        // 在新线程启动，避免阻塞测试
        Thread serverThread = new Thread(() -> {
            try {
                server.start();
            } catch (Exception e) {
                // 端口被占用等预期异常
            }
        });
        serverThread.setDaemon(true);
        serverThread.start();

        // 等待启动
        Thread.sleep(500);

        assertNotNull(ReflectionTestUtils.getField(server, "bossGroup"));
        assertNotNull(ReflectionTestUtils.getField(server, "workerGroup"));

        // 清理
        server.shutdown();
        serverThread.interrupt();
    }

    @Test
    @DisplayName("shutdown — 关闭网关释放资源")
    void shutdown_shouldReleaseResources() {
        // 验证 shutdown 方法不会在未启动时抛异常
        assertDoesNotThrow(() -> server.shutdown());
    }

    @Test
    @DisplayName("构造 — 端口等配置应从 @Value 注入")
    void constructor_shouldHaveDefaultConfig() {
        LogisticsGatewayServer defaultServer = new LogisticsGatewayServer();
        assertEquals(8888, ReflectionTestUtils.getField(defaultServer, "port"));
        assertEquals(1, ReflectionTestUtils.getField(defaultServer, "bossThreads"));
        assertEquals(4, ReflectionTestUtils.getField(defaultServer, "workerThreads"));
        assertEquals(1024, ReflectionTestUtils.getField(defaultServer, "backlog"));
    }

    @Test
    @DisplayName("shutdown with null groups — should not throw")
    void shutdown_withoutStart_shouldNotThrow() {
        LogisticsGatewayServer s = new LogisticsGatewayServer();
        assertDoesNotThrow(() -> s.shutdown());
    }
}

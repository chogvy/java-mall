package com.example.demo;

import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.web.server.LocalServerPort;
import org.springframework.http.*;

import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Slf4j
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class OrderServiceTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate testRestTemplate;

    private String getBaseUrl() {
        return "http://localhost:" + port;
    }

    @Test
    public void testFlowControl() throws InterruptedException {
        String url = getBaseUrl() + "/api/order/create";
        ExecutorService executor = Executors.newFixedThreadPool(20);
        CountDownLatch latch = new CountDownLatch(10);

        // 使用 JSONObject 构建请求体
        JSONObject jsonBody = new JSONObject();
        jsonBody.put("userId", "1");
        jsonBody.put("amount", 99.99);
        jsonBody.put("productId", 1001);
        jsonBody.put("quantity", 1);

        // 设置请求头
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<String> requestEntity = new HttpEntity<>(jsonBody.toJSONString(), headers);

        for (int i = 0; i < 1; i++) {
            executor.submit(() -> {
                try {
                    ResponseEntity<Map> response = testRestTemplate.exchange(
                            url,
                            HttpMethod.POST,
                            requestEntity,
                            Map.class
                    );
                    log.info("请求结果: {}", response.getBody());
                } catch (Exception e) {
                    log.error("请求失败: {}", e.getMessage());
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executor.shutdown();
        Thread.sleep(5000);
    }

    @Test
    public void testHotParamRule() throws InterruptedException {
        String url1 = getBaseUrl() + "/api/order/getProduct?productId=1";
        String url2 = getBaseUrl() + "/api/order/getProduct?productId=2";

        for (int i = 0; i < 50; i++) {
            try {
                String result = testRestTemplate.getForObject(url1, String.class);
                log.info("热点参数测试 productId=1 [{}]: {}", i, result);

                if (i % 5 == 0) {
                    result = testRestTemplate.getForObject(url2, String.class);
                    log.info("热点参数测试 productId=2 [{}]: {}", i, result);
                }
                Thread.sleep(100);
            } catch (Exception e) {
                log.error("请求失败: {}", e.getMessage());
            }
        }
    }

    @Test
    public void testDegradeRule() throws InterruptedException {
        String url = getBaseUrl() + "/api/order/pay?orderId=1001";

        // 持续发送请求测试熔断
        for (int i = 0; i < 50; i++) {
            try {
                ResponseEntity<String> response = testRestTemplate.getForEntity(url, String.class);
                log.info("熔断测试结果 [{}]: {} - {}", i, response.getStatusCode(), response.getBody());
            } catch (Exception e) {
                log.error("熔断测试失败 [{}]: {}", i, e.getMessage());
            }
            Thread.sleep(500);
        }
    }


    @Test
    public void deadLetterTest() throws InterruptedException {
        String url = getBaseUrl() + "/api/order/deadLetterTest";
        testRestTemplate.getForEntity(url, String.class);
    }

}
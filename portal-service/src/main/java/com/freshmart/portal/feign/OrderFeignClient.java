package com.freshmart.portal.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

@FeignClient(name = "order-service")
public interface OrderFeignClient {

    @PostMapping("/api/orders/create")
    Map<String, Object> createOrder(@RequestBody Map<String, Object> orderDTO);

    @GetMapping("/api/orders/{orderNo}")
    Map<String, Object> getOrder(@PathVariable("orderNo") String orderNo);
}

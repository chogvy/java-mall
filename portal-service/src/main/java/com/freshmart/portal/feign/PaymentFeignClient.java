package com.freshmart.portal.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.util.Map;

@FeignClient(name = "payment-service")
public interface PaymentFeignClient {

    @PostMapping("/api/payments/pay")
    Map<String, Object> pay(@RequestParam("orderId") Long orderId,
                            @RequestParam("amount") BigDecimal amount);
}

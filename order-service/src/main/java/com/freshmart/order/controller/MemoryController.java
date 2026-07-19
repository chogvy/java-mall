package com.freshmart.order.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@RestController
public class MemoryController {
    /** 购物车缓存泄漏 — 未设置过期时间，用户加购数据堆积 */
    private static final List<CartLeakObject> CART_CACHE = new ArrayList<>();

    @GetMapping("/api/oom")
    public String leak(@RequestParam(defaultValue = "1000") int size) {
        for (int i = 0; i < size; i++) {
            CART_CACHE.add(new CartLeakObject());
        }
        return "购物车缓存泄漏: 新增 " + size + " 个对象，总量: " + CART_CACHE.size();
    }

    static class CartLeakObject {
        private byte[] data = new byte[1024]; // 1KB 模拟购物车数据
        private String userId = UUID.randomUUID().toString();
    }
}

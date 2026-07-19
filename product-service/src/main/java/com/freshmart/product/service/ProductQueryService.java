package com.freshmart.product.service;

import com.alibaba.fastjson.JSON;
import com.freshmart.product.entity.Product;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * 商品缓存查询服务 — Read-through 模式：先查 Redis，miss 再查 MySQL 并回填缓存
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ProductQueryService {

    private final ProductService productService;
    private final StringRedisTemplate redisTemplate;

    private static final String CACHE_KEY_PREFIX = "product:";
    private static final long CACHE_EXPIRE_SECONDS = 30 * 60;

    public Product getProduct(Long id) {
        String key = CACHE_KEY_PREFIX + id;

        // 1. 查缓存
        String cached = redisTemplate.opsForValue().get(key);
        if (cached != null) {
            log.debug("缓存命中: key={}", key);
            return JSON.parseObject(cached, Product.class);
        }

        // 2. 查数据库
        Product product = productService.getById(id);
        if (product != null) {
            // 3. 回填缓存
            redisTemplate.opsForValue().set(key, JSON.toJSONString(product), CACHE_EXPIRE_SECONDS, TimeUnit.SECONDS);
            log.info("回填缓存: key={}, name={}", key, product.getName());
        }
        return product;
    }
}

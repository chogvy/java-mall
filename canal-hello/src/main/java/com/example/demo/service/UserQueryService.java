package com.example.demo.service;

import com.example.demo.entity.User;
import com.example.demo.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import com.alibaba.fastjson.JSON;

import java.util.concurrent.TimeUnit;

@Service
public class UserQueryService {

    @Autowired
    private StringRedisTemplate redisTemplate;
    @Autowired
    private UserMapper userMapper;

    private static final String CACHE_KEY_PREFIX = "user:";
    private static final long CACHE_EXPIRE_SECONDS = 30 * 60;

    public User getUser(Long id) {
        String key = CACHE_KEY_PREFIX + id;
        // 1. 查缓存
        String json = redisTemplate.opsForValue().get(key);
        if (json != null) {
            System.out.println("cache User:" + json);
            return JSON.parseObject(json, User.class);
        }
        // 2. 查数据库
        User user = userMapper.selectById(id);
        if (user != null) {
            // 3. 写入缓存
            redisTemplate.opsForValue().set(key, JSON.toJSONString(user),
                    CACHE_EXPIRE_SECONDS, TimeUnit.SECONDS);
        }
        return user;
    }
}
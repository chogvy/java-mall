package com.example.demo.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@RestController
public class MemoryController {

    // 静态集合，生命周期伴随整个JVM，会持有所有添加的对象
    private static final List<LeakObject> LEAK_LIST = new ArrayList<>();

    // http://localhost:8081/oom?size=1000
    @GetMapping("/oom")
    public String leak(@RequestParam(defaultValue = "1000") int size) {
        for (int i = 0; i < size; i++) {
            // 模拟业务对象，每个对象占用约1KB内存
            LeakObject obj = new LeakObject();
            LEAK_LIST.add(obj);
        }
        return "Added " + size + " objects. Total size: " + LEAK_LIST.size();
    }

    static class LeakObject {
        // 填充字段，确保对象有一定大小，方便观察
        private byte[] data = new byte[1024]; // 1KB
        private String uuid = UUID.randomUUID().toString();
    }
}
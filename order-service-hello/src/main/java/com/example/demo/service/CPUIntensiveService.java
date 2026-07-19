package com.example.demo.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class CPUIntensiveService {
    
    // 问题1: 无限循环导致CPU飙升
    public void infiniteLoopProblem() {
        while (true) {
            // 空循环不断消耗CPU
            int x = 1 + 1;
        }
    }
    
    // 问题2: 正则表达式回溯导致CPU飙升
    public void regexCatastrophicBacktracking() {
        String evilPattern = "^(a+)+$";
        String input = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa!";
        
        while (true) {
            input.matches(evilPattern); // 导致灾难性回溯
        }
    }
    
    // 问题3: 大量字符串拼接导致GC频繁，间接影响CPU
    public void stringConcatProblem() {
        while (true) {
            String result = "";
            for (int i = 0; i < 100000; i++) {
                result += i; // 每次都创建新的StringBuilder
            }
        }
    }
    
    // 问题4: 死循环计算
    public void deadLoopCalculate() {
        int x = 0;
        while (true) {
            x++;
            if (x > Integer.MAX_VALUE) {
                x = 0;
            }
        }
    }
}
package com.example.demo.controller;

import com.example.demo.service.CPUIntensiveService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cpu")
@Slf4j
public class CPUDemoController {
    
    @Autowired
    private CPUIntensiveService cpuService;
    
    // 触发无限循环问题
    @GetMapping("/infinite-loop")
    public String infiniteLoop() {
        new Thread(() -> {
            log.info("开始执行无限循环任务");
            cpuService.infiniteLoopProblem();
        }).start();
        return "触发无限循环任务，CPU会持续升高";
    }
    
    // 触发正则回溯问题
    @GetMapping("/regex-backtrack")
    public String regexBacktrack() {
        for (int i = 0; i < 5; i++) {
            new Thread(() -> {
                log.info("开始执行正则回溯任务");
                cpuService.regexCatastrophicBacktracking();
            }).start();
        }
        return "触发正则回溯任务，CPU会持续升高";
    }
    
    // 触发死循环计算
    @GetMapping("/dead-loop")
    public String deadLoop() {
        new Thread(() -> {
            log.info("开始执行死循环计算任务");
            cpuService.deadLoopCalculate();
        }).start();
        return "触发死循环计算任务，CPU会持续升高";
    }
    
    // 触发所有问题
    @GetMapping("/all-problems")
    public String allProblems() {
        // 启动多个线程造成严重CPU问题
        for (int i = 0; i < 4; i++) {
            new Thread(() -> cpuService.deadLoopCalculate()).start();
            new Thread(() -> cpuService.regexCatastrophicBacktracking()).start();
        }
        return "触发所有CPU密集型任务";
    }
}
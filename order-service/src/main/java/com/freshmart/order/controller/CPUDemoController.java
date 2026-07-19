package com.freshmart.order.controller;

import com.freshmart.order.service.CPUIntensiveService;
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

    @GetMapping("/infinite-loop")
    public String infiniteLoop() {
        new Thread(() -> { log.info("触发大促优惠计算死循环"); cpuService.infiniteLoopProblem(); }).start();
        return "触发大促优惠计算死循环，CPU会持续升高";
    }

    @GetMapping("/regex-backtrack")
    public String regexBacktrack() {
        for (int i = 0; i < 5; i++) {
            new Thread(() -> { log.info("触发商品搜索正则回溯"); cpuService.regexCatastrophicBacktracking(); }).start();
        }
        return "触发商品搜索正则灾难回溯，CPU会持续升高";
    }

    @GetMapping("/dead-loop")
    public String deadLoop() {
        new Thread(() -> { log.info("触发库存乐观锁自旋死循环"); cpuService.deadLoopCalculate(); }).start();
        return "触发库存扣减死循环，CPU会持续升高";
    }

    @GetMapping("/all-problems")
    public String allProblems() {
        for (int i = 0; i < 4; i++) {
            new Thread(() -> cpuService.deadLoopCalculate()).start();
            new Thread(() -> cpuService.regexCatastrophicBacktracking()).start();
        }
        return "触发所有CPU密集型任务（模拟大促高峰期）";
    }
}

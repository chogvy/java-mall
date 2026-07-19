package com.freshmart.order.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class CPUIntensiveService {

    /** 大促优惠计算死循环 — 开发写了 bug 导致 CPU 飙高 */
    public void infiniteLoopProblem() {
        while (true) {
            int x = 1 + 1;
        }
    }

    /** 商品搜索正则灾难回溯 — 用户输入特殊字符串搜索商品时触发 */
    public void regexCatastrophicBacktracking() {
        String evilPattern = "^(a+)+$";
        String input = "aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa!";
        while (true) {
            input.matches(evilPattern);
        }
    }

    /** 库存扣减乐观锁自旋 — 高并发下死循环重试导致 CPU 飙高 */
    public void deadLoopCalculate() {
        int x = 0;
        while (true) {
            x++;
            if (x > Integer.MAX_VALUE) x = 0;
        }
    }
}

package com.example.hello.runner;

import lombok.extern.slf4j.Slf4j;
import org.flowable.engine.ProcessEngine;
import org.flowable.engine.RepositoryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class FlowableInitRunner implements CommandLineRunner {

    @Autowired
    private RepositoryService repositoryService;

    @Autowired
    private ProcessEngine processEngine;

    @Override
    public void run(String... args) throws Exception {
        // 查询已部署的流程定义
        long count = repositoryService.createProcessDefinitionQuery().count();
        log.info("========================================");
        log.info("Flowable 已启动，使用 H2 数据库");
        log.info("当前已部署的流程定义数量: {}", count);
        log.info("流程引擎名称: {}", processEngine.getName());
        log.info("访问 H2 控制台: http://localhost:8080/h2-console");
        log.info("JDBC URL: jdbc:h2:./data/flowable_db");

        log.info("========================================");
        
        if (count > 0) {
            repositoryService.createProcessDefinitionQuery().list().forEach(pd -> {
                log.info("流程定义: ID={}, Key={}, Name={}, Version={}", 
                    pd.getId(), pd.getKey(), pd.getName(), pd.getVersion());
            });
        }
    }
}
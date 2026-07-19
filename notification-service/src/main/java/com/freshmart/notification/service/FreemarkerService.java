package com.freshmart.notification.service;

import freemarker.template.Configuration;
import freemarker.template.Template;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.StringWriter;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class FreemarkerService {
    private final Configuration freemarkerConfig;

    public String render(String templateName, Map<String, Object> data) {
        try {
            Template template = freemarkerConfig.getTemplate(templateName);
            StringWriter writer = new StringWriter();
            template.process(data, writer);
            String result = writer.toString();
            log.info("Freemarker 渲染完成: template={}", templateName);
            return result;
        } catch (Exception e) {
            log.error("Freemarker 渲染失败: {}", templateName, e);
            return "渲染失败: " + e.getMessage();
        }
    }
}

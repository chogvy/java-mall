package com.example.hello.service;

import lombok.RequiredArgsConstructor;
import org.apache.velocity.Template;
import org.apache.velocity.VelocityContext;
import org.apache.velocity.app.VelocityEngine;
import org.springframework.stereotype.Service;

import java.io.StringWriter;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class VelocityService {
    private final VelocityEngine velocityEngine;

    /**
     * 渲染 Velocity 模板
     * @param templatePath 模板路径（如：templates/hello.vm）
     * @param data 模板数据
     * @return 渲染后的字符串
     */
    public String renderTemplate(String templatePath, Map<String, Object> data) {
        try {
            // 1. 加载模板
            Template template = velocityEngine.getTemplate(templatePath, "UTF-8");
            
            // 2. 创建上下文并放入数据
            VelocityContext context = new VelocityContext();
            if (data != null) {
                for (Map.Entry<String, Object> entry : data.entrySet()) {
                    context.put(entry.getKey(), entry.getValue());
                }
            }
            
            // 3. 合并模板和数据
            StringWriter writer = new StringWriter();
            template.merge(context, writer);
            
            // 4. 返回结果
            return writer.toString();
        } catch (Exception e) {
            throw new RuntimeException("Velocity 模板渲染失败: " + e.getMessage(), e);
        }
    }

}
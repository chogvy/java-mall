package com.freshmart.notification.service;

import freemarker.template.Configuration;
import freemarker.template.Template;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.StringWriter;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Freemarker 模板服务单元测试")
class FreemarkerServiceTest {

    @Mock
    private Configuration freemarkerConfig;

    @InjectMocks
    private FreemarkerService freemarkerService;

    private Map<String, Object> data;

    @BeforeEach
    void setUp() {
        data = new HashMap<>();
        data.put("orderNo", "ORD1234567890abcd");
        data.put("productName", "新鲜有机蔬菜");
        data.put("quantity", 2);
        data.put("amount", "¥39.80");
        data.put("address", "北京市朝阳区xx路xx号");
    }

    @Test
    @DisplayName("render — 模板渲染成功")
    void render_shouldReturnContent() throws Exception {
        Template mockTemplate = mock(Template.class);
        doAnswer(invocation -> {
            StringWriter w = invocation.getArgument(1);
            w.write("<html>订单确认邮件</html>");
            return null;
        }).when(mockTemplate).process(any(), any(StringWriter.class));

        when(freemarkerConfig.getTemplate("order-confirmation.ftl")).thenReturn(mockTemplate);

        String result = freemarkerService.render("order-confirmation.ftl", data);

        assertNotNull(result);
        assertTrue(result.contains("订单确认邮件"));
        verify(freemarkerConfig, times(1)).getTemplate("order-confirmation.ftl");
    }

    @Test
    @DisplayName("render — 模板不存在返回错误信息")
    void render_templateNotFound_shouldReturnErrorMsg() throws Exception {
        when(freemarkerConfig.getTemplate("not-exist.ftl"))
                .thenThrow(new java.io.FileNotFoundException("模板文件不存在"));

        String result = freemarkerService.render("not-exist.ftl", data);

        assertNotNull(result);
        assertTrue(result.startsWith("渲染失败"));
    }

    @Test
    @DisplayName("render — 空数据渲染成功")
    void render_emptyData_shouldSucceed() throws Exception {
        Template mockTemplate = mock(Template.class);
        doAnswer(invocation -> {
            StringWriter w = invocation.getArgument(1);
            w.write("<html>默认模板</html>");
            return null;
        }).when(mockTemplate).process(any(), any(StringWriter.class));

        when(freemarkerConfig.getTemplate("default.ftl")).thenReturn(mockTemplate);

        String result = freemarkerService.render("default.ftl", new HashMap<>());

        assertNotNull(result);
        assertTrue(result.contains("默认模板"));
    }
}

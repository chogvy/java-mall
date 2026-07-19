package com.freshmart.notification.service;

import org.apache.velocity.Template;
import org.apache.velocity.VelocityContext;
import org.apache.velocity.app.VelocityEngine;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.StringWriter;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Velocity 模板服务单元测试")
class VelocityServiceTest {

    @Mock
    private VelocityEngine velocityEngine;

    @InjectMocks
    private VelocityService velocityService;

    private Map<String, Object> data;

    @BeforeEach
    void setUp() {
        data = new HashMap<>();
        data.put("invoiceNo", "INV123456");
        data.put("orderNo", "ORD1234567890abcd");
        data.put("productList", Arrays.asList("新鲜有机蔬菜 x2 ¥39.80", "红富士苹果 x1 ¥29.90"));
        data.put("totalAmount", "¥69.70");
        data.put("taxNo", "91110108MA01XXXXX");
        data.put("issueDate", "2026-07-19");
    }

    @Test
    @DisplayName("render — 模板渲染成功")
    void render_shouldReturnContent() {
        Template mockTemplate = mock(Template.class);
        doAnswer(invocation -> {
            VelocityContext ctx = invocation.getArgument(0);
            StringWriter writer = invocation.getArgument(1);
            writer.write("INVOICE: " + ctx.get("invoiceNo") + " - " + ctx.get("totalAmount"));
            return null;
        }).when(mockTemplate).merge(any(VelocityContext.class), any(StringWriter.class));

        when(velocityEngine.getTemplate(eq("templates/invoice.vm"), eq("UTF-8")))
                .thenReturn(mockTemplate);

        String result = velocityService.render("templates/invoice.vm", data);

        assertNotNull(result);
        assertTrue(result.contains("INV123456"));
        assertTrue(result.contains("¥69.70"));
        verify(velocityEngine, times(1)).getTemplate("templates/invoice.vm", "UTF-8");
    }

    @Test
    @DisplayName("render — 模板不存在抛异常")
    void render_templateNotFound_shouldThrowException() {
        when(velocityEngine.getTemplate(eq("not-exist.vm"), eq("UTF-8")))
                .thenThrow(new org.apache.velocity.exception.ResourceNotFoundException("模板不存在"));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> velocityService.render("not-exist.vm", data));
        assertTrue(ex.getMessage().contains("Velocity 模板渲染失败"));
    }

    @Test
    @DisplayName("render — null 数据处理正常")
    void render_nullData_shouldSucceed() {
        Template mockTemplate = mock(Template.class);
        doAnswer(invocation -> {
            StringWriter writer = invocation.getArgument(1);
            writer.write("EMPTY INVOICE");
            return null;
        }).when(mockTemplate).merge(any(VelocityContext.class), any(StringWriter.class));

        when(velocityEngine.getTemplate(eq("templates/empty.vm"), eq("UTF-8")))
                .thenReturn(mockTemplate);

        String result = velocityService.render("templates/empty.vm", null);

        assertNotNull(result);
        assertEquals("EMPTY INVOICE", result);
    }

    @Test
    @DisplayName("render — encoding 异常")
    void render_encodingError_shouldThrowException() {
        when(velocityEngine.getTemplate(eq("templates/bad.vm"), eq("UTF-8")))
                .thenThrow(new RuntimeException("Unsupported encoding"));

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> velocityService.render("templates/bad.vm", data));
        assertTrue(ex.getMessage().contains("Velocity 模板渲染失败"));
    }
}

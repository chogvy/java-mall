package com.freshmart.refund.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.freshmart.refund.dto.CompleteTaskDTO;
import com.freshmart.refund.dto.StartRefundDTO;
import com.freshmart.refund.service.RefundService;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.task.api.Task;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(RefundController.class)
@DisplayName("退款控制器单元测试")
class RefundControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private RefundService refundService;

    private StartRefundDTO startRefundDTO;
    private CompleteTaskDTO completeTaskDTO;

    @BeforeEach
    void setUp() {
        startRefundDTO = new StartRefundDTO();
        startRefundDTO.setUserId(1001L);
        startRefundDTO.setOrderNo("ORD1234567890abcd");
        startRefundDTO.setRefundAmount(new BigDecimal("39.80"));
        startRefundDTO.setRefundReason("商品损坏");

        completeTaskDTO = new CompleteTaskDTO();
        completeTaskDTO.setTaskId("task-001");
        completeTaskDTO.setAssignee("admin");
        completeTaskDTO.setApproved(true);
        completeTaskDTO.setComment("同意退款");
    }

    private String toJson(Object obj) {
        try {
            return new ObjectMapper().writeValueAsString(obj);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    @DisplayName("POST /api/refunds/apply — 发起退款成功")
    void applyRefund_shouldReturnProcessInstanceId() throws Exception {
        when(refundService.startRefundProcess(any(StartRefundDTO.class)))
                .thenReturn("proc-12345");

        mockMvc.perform(post("/api/refunds/apply")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(startRefundDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("退款申请已提交"))
                .andExpect(jsonPath("$.processInstanceId").value("proc-12345"));

        verify(refundService, times(1)).startRefundProcess(any(StartRefundDTO.class));
    }

    @Test
    @DisplayName("GET /api/refunds/tasks/{assignee} — 查询待办任务")
    void getTasks_shouldReturnTaskList() throws Exception {
        // Flowable Task 是接口，使用 mock
        Task mockTask = mock(Task.class);
        when(mockTask.getId()).thenReturn("task-001");
        when(mockTask.getName()).thenReturn("审批退款");
        when(mockTask.getAssignee()).thenReturn("admin");
        when(mockTask.getCreateTime()).thenReturn(new Date());
        when(mockTask.getProcessInstanceId()).thenReturn("proc-12345");

        when(refundService.getUserTasks("admin")).thenReturn(Arrays.asList(mockTask));

        mockMvc.perform(get("/api/refunds/tasks/{assignee}", "admin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.tasks", hasSize(1)))
                .andExpect(jsonPath("$.count").value(1));

        verify(refundService, times(1)).getUserTasks("admin");
    }

    @Test
    @DisplayName("GET /api/refunds/tasks/{assignee} — 无待办任务")
    void getTasks_empty_shouldReturnEmptyList() throws Exception {
        when(refundService.getUserTasks("nobody")).thenReturn(Arrays.asList());

        mockMvc.perform(get("/api/refunds/tasks/{assignee}", "nobody"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.tasks", hasSize(0)))
                .andExpect(jsonPath("$.count").value(0));
    }

    @Test
    @DisplayName("POST /api/refunds/complete — 完成任务审批")
    void completeTask_shouldReturnSuccess() throws Exception {
        doNothing().when(refundService).completeTask(any(CompleteTaskDTO.class));

        mockMvc.perform(post("/api/refunds/complete")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(completeTaskDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("任务完成"));

        verify(refundService, times(1)).completeTask(any(CompleteTaskDTO.class));
    }

    @Test
    @DisplayName("POST /api/refunds/complete — 任务不存在返回 500")
    void completeTask_taskNotFound_shouldReturnError() throws Exception {
        doThrow(new RuntimeException("任务不存在"))
                .when(refundService).completeTask(any(CompleteTaskDTO.class));

        mockMvc.perform(post("/api/refunds/complete")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(toJson(completeTaskDTO)))
                .andExpect(status().is5xxServerError());
    }

    @Test
    @DisplayName("GET /api/refunds/history — 查询流程历史")
    void getHistory_shouldReturnHistory() throws Exception {
        HistoricProcessInstance mockHistory = mock(HistoricProcessInstance.class);
        when(refundService.getHistory()).thenReturn(Arrays.asList(mockHistory));

        mockMvc.perform(get("/api/refunds/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.count").value(1));
    }

    @Test
    @DisplayName("GET /api/refunds/status — 查询服务状态")
    void getStatus_shouldReturnRunningCount() throws Exception {
        when(refundService.getRunningProcessCount()).thenReturn(5L);

        mockMvc.perform(get("/api/refunds/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.runningProcessCount").value(5))
                .andExpect(jsonPath("$.service").value("refund-service"));
    }
}

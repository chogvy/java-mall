package com.freshmart.refund.service;

import com.freshmart.refund.dto.CompleteTaskDTO;
import com.freshmart.refund.dto.StartRefundDTO;
import org.flowable.engine.HistoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.engine.history.HistoricProcessInstanceQuery;
import org.flowable.engine.runtime.ProcessInstance;
import org.flowable.engine.runtime.ProcessInstanceQuery;
import org.flowable.task.api.Task;
import org.flowable.task.api.TaskQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("退款服务单元测试")
class RefundServiceTest {

    @Mock
    private RuntimeService runtimeService;

    @Mock
    private TaskService taskService;

    @Mock
    private HistoryService historyService;

    @InjectMocks
    private RefundService refundService;

    private StartRefundDTO startDTO;
    private CompleteTaskDTO completeDTO;

    @BeforeEach
    void setUp() {
        startDTO = new StartRefundDTO();
        startDTO.setUserId(1001L);
        startDTO.setOrderNo("ORD1234567890abcd");
        startDTO.setRefundAmount(new BigDecimal("39.80"));
        startDTO.setRefundReason("商品损坏");

        completeDTO = new CompleteTaskDTO();
        completeDTO.setTaskId("task-001");
        completeDTO.setAssignee("admin");
        completeDTO.setApproved(true);
        completeDTO.setComment("同意退款");
    }

    @Test
    @DisplayName("startRefundProcess — 启动退款流程成功")
    @SuppressWarnings("unchecked")
    void startRefundProcess_shouldStartAndReturnId() {
        ProcessInstance mockInstance = mock(ProcessInstance.class);
        when(mockInstance.getId()).thenReturn("proc-12345");
        when(runtimeService.startProcessInstanceByKey(eq("refundApproval"), any(Map.class)))
                .thenReturn(mockInstance);

        String processId = refundService.startRefundProcess(startDTO);

        assertEquals("proc-12345", processId);
        verify(runtimeService, times(1))
                .startProcessInstanceByKey(eq("refundApproval"), any(Map.class));
    }

    @Test
    @DisplayName("startRefundProcess — 流程变量包含完整的退款信息")
    @SuppressWarnings("unchecked")
    void startRefundProcess_shouldSetCorrectVariables() {
        ProcessInstance mockInstance = mock(ProcessInstance.class);
        when(mockInstance.getId()).thenReturn("proc-12345");
        when(runtimeService.startProcessInstanceByKey(eq("refundApproval"), any(Map.class)))
                .thenReturn(mockInstance);

        refundService.startRefundProcess(startDTO);

        verify(runtimeService).startProcessInstanceByKey(eq("refundApproval"),
                org.mockito.ArgumentMatchers.argThat((Map<String, Object> vars) ->
                    vars.get("userId").equals(1001L)
                    && vars.get("orderNo").equals("ORD1234567890abcd")
                    && vars.get("refundAmount").equals(new BigDecimal("39.80"))
                    && vars.get("refundReason").equals("商品损坏")
                ));
    }

    @Test
    @DisplayName("getUserTasks — 查询用户待办任务")
    void getUserTasks_shouldReturnTasks() {
        Task mockTask = mock(Task.class);
        TaskQuery mockQuery = mock(TaskQuery.class);
        when(taskService.createTaskQuery()).thenReturn(mockQuery);
        when(mockQuery.taskAssignee(anyString())).thenReturn(mockQuery);
        when(mockQuery.orderByTaskCreateTime()).thenReturn(mockQuery);
        when(mockQuery.desc()).thenReturn(mockQuery);
        when(mockQuery.list()).thenReturn(Arrays.asList(mockTask));

        java.util.List<org.flowable.task.api.Task> tasks = refundService.getUserTasks("admin");

        assertEquals(1, tasks.size());
        verify(taskService).createTaskQuery();
    }

    @Test
    @DisplayName("getUserTasks — 无待办任务返回空列表")
    void getUserTasks_empty_shouldReturnEmptyList() {
        TaskQuery mockQuery = mock(TaskQuery.class);
        when(taskService.createTaskQuery()).thenReturn(mockQuery);
        when(mockQuery.taskAssignee(anyString())).thenReturn(mockQuery);
        when(mockQuery.orderByTaskCreateTime()).thenReturn(mockQuery);
        when(mockQuery.desc()).thenReturn(mockQuery);
        when(mockQuery.list()).thenReturn(Collections.emptyList());

        java.util.List<org.flowable.task.api.Task> tasks = refundService.getUserTasks("nobody");

        assertTrue(tasks.isEmpty());
    }

    @Test
    @DisplayName("completeTask — 正常完成任务")
    void completeTask_shouldCompleteSuccessfully() {
        Task mockTask = mock(Task.class);
        TaskQuery mockQuery = mock(TaskQuery.class);
        when(taskService.createTaskQuery()).thenReturn(mockQuery);
        when(mockQuery.taskId("task-001")).thenReturn(mockQuery);
        when(mockQuery.singleResult()).thenReturn(mockTask);

        refundService.completeTask(completeDTO);

        verify(taskService, times(1)).complete(eq("task-001"), any(Map.class));
    }

    @Test
    @DisplayName("completeTask — 任务不存在抛异常")
    void completeTask_taskNotFound_shouldThrowException() {
        TaskQuery mockQuery = mock(TaskQuery.class);
        when(taskService.createTaskQuery()).thenReturn(mockQuery);
        when(mockQuery.taskId("task-999")).thenReturn(mockQuery);
        when(mockQuery.singleResult()).thenReturn(null);

        completeDTO.setTaskId("task-999");

        RuntimeException ex = assertThrows(RuntimeException.class,
                () -> refundService.completeTask(completeDTO));
        assertEquals("任务不存在", ex.getMessage());
    }

    @Test
    @DisplayName("completeTask — 拒绝退款应设置 approved=false")
    void completeTask_reject_shouldSetApprovedFalse() {
        Task mockTask = mock(Task.class);
        TaskQuery mockQuery = mock(TaskQuery.class);
        when(taskService.createTaskQuery()).thenReturn(mockQuery);
        when(mockQuery.taskId("task-001")).thenReturn(mockQuery);
        when(mockQuery.singleResult()).thenReturn(mockTask);

        completeDTO.setApproved(false);
        completeDTO.setComment("商品无问题，拒绝退款");

        refundService.completeTask(completeDTO);

        verify(taskService).complete(eq("task-001"),
                org.mockito.ArgumentMatchers.argThat((Map<String, Object> vars) ->
                    vars.get("approved").equals(false) &&
                    vars.get("comment").equals("商品无问题，拒绝退款")
                ));
    }

    @Test
    @DisplayName("getHistory — 查询已完成的流程")
    void getHistory_shouldReturnHistory() {
        HistoricProcessInstance mockHistory = mock(HistoricProcessInstance.class);
        HistoricProcessInstanceQuery mockQuery = mock(HistoricProcessInstanceQuery.class);
        when(historyService.createHistoricProcessInstanceQuery()).thenReturn(mockQuery);
        when(mockQuery.finished()).thenReturn(mockQuery);
        when(mockQuery.orderByProcessInstanceEndTime()).thenReturn(mockQuery);
        when(mockQuery.desc()).thenReturn(mockQuery);
        when(mockQuery.list()).thenReturn(Arrays.asList(mockHistory));

        java.util.List<org.flowable.engine.history.HistoricProcessInstance> histories = refundService.getHistory();

        assertEquals(1, histories.size());
        verify(historyService).createHistoricProcessInstanceQuery();
    }

    @Test
    @DisplayName("getRunningProcessCount — 查询运行中的流程数")
    void getRunningProcessCount_shouldReturnCount() {
        ProcessInstanceQuery mockQuery = mock(ProcessInstanceQuery.class);
        when(runtimeService.createProcessInstanceQuery()).thenReturn(mockQuery);
        when(mockQuery.count()).thenReturn(3L);

        long count = refundService.getRunningProcessCount();

        assertEquals(3L, count);
        verify(runtimeService).createProcessInstanceQuery();
    }
}

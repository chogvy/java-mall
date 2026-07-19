package com.freshmart.refund.service;

import com.freshmart.refund.dto.CompleteTaskDTO;
import com.freshmart.refund.dto.StartRefundDTO;
import org.flowable.engine.HistoryService;
import org.flowable.engine.RuntimeService;
import org.flowable.engine.TaskService;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.engine.runtime.ProcessInstance;
import org.flowable.task.api.Task;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional
public class RefundService {

    @Autowired
    private RuntimeService runtimeService;

    @Autowired
    private TaskService taskService;

    @Autowired
    private HistoryService historyService;

    /**
     * 启动退款审批流程
     */
    public String startRefundProcess(StartRefundDTO dto) {
        // 设置流程变量
        Map<String, Object> variables = new HashMap<>();
        variables.put("userId", dto.getUserId());
        variables.put("orderNo", dto.getOrderNo());
        variables.put("refundAmount", dto.getRefundAmount());
        variables.put("refundReason", dto.getRefundReason());

        // 启动流程实例
        ProcessInstance processInstance = runtimeService
                .startProcessInstanceByKey("refundApproval", variables);

        return processInstance.getId();
    }

    /**
     * 查询用户的待办任务
     */
    public List<Task> getUserTasks(String assignee) {
        return taskService.createTaskQuery()
                .taskAssignee(assignee)
                .orderByTaskCreateTime()
                .desc()
                .list();
    }

    /**
     * 完成任务
     */
    public void completeTask(CompleteTaskDTO dto) {
        // 设置审批结果变量
        Map<String, Object> variables = new HashMap<>();
        variables.put("approved", dto.getApproved());
        variables.put("comment", dto.getComment());

        // 验证任务是否存在
        Task task = taskService.createTaskQuery()
                .taskId(dto.getTaskId())
                .singleResult();

        if (task == null) {
            throw new RuntimeException("任务不存在");
        }

        // 完成任务
        taskService.complete(dto.getTaskId(), variables);
    }

    /**
     * 查询流程历史
     */
    public List<HistoricProcessInstance> getHistory() {
        return historyService.createHistoricProcessInstanceQuery()
                .finished()
                .orderByProcessInstanceEndTime()
                .desc()
                .list();
    }

    /**
     * 查询运行中的流程实例数量
     */
    public long getRunningProcessCount() {
        return runtimeService.createProcessInstanceQuery().count();
    }
}

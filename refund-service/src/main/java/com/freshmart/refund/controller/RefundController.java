package com.freshmart.refund.controller;

import com.freshmart.refund.dto.CompleteTaskDTO;
import com.freshmart.refund.dto.StartRefundDTO;
import com.freshmart.refund.service.RefundService;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.task.api.Task;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/refunds")
public class RefundController {

    @Autowired
    private RefundService refundService;

    /**
     * 申请退款
     * POST /api/refunds/apply
     */
    @PostMapping("/apply")
    public Map<String, Object> applyRefund(@RequestBody StartRefundDTO dto) {
        String processInstanceId = refundService.startRefundProcess(dto);

        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("message", "退款申请已提交");
        response.put("processInstanceId", processInstanceId);
        return response;
    }

    /**
     * 查询待办任务
     * GET /api/refunds/tasks/{assignee}
     */
    @GetMapping("/tasks/{assignee}")
    public Map<String, Object> getTasks(@PathVariable String assignee) {
        List<Task> tasks = refundService.getUserTasks(assignee);

        List<Map<String, Object>> taskList = tasks.stream().map(task -> {
            Map<String, Object> taskInfo = new HashMap<>();
            taskInfo.put("taskId", task.getId());
            taskInfo.put("name", task.getName());
            taskInfo.put("assignee", task.getAssignee());
            taskInfo.put("createTime", task.getCreateTime());
            taskInfo.put("processInstanceId", task.getProcessInstanceId());
            return taskInfo;
        }).collect(Collectors.toList());

        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("tasks", taskList);
        response.put("count", taskList.size());
        return response;
    }

    /**
     * 完成任务
     * POST /api/refunds/complete
     */
    @PostMapping("/complete")
    public Map<String, Object> completeTask(@RequestBody CompleteTaskDTO dto) {
        refundService.completeTask(dto);

        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("message", "任务完成");
        return response;
    }

    /**
     * 查询流程历史
     * GET /api/refunds/history
     */
    @GetMapping("/history")
    public Map<String, Object> getHistory() {
        List<HistoricProcessInstance> histories = refundService.getHistory();

        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("history", histories);
        response.put("count", histories.size());
        return response;
    }

    /**
     * 查看运行状态
     * GET /api/refunds/status
     */
    @GetMapping("/status")
    public Map<String, Object> getStatus() {
        long runningCount = refundService.getRunningProcessCount();

        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("runningProcessCount", runningCount);
        response.put("service", "refund-service");
        response.put("flowableVersion", "6.8.1");
        return response;
    }
}

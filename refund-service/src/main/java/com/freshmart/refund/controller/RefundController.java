package com.freshmart.refund.controller;

import com.freshmart.common.Result;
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

    @PostMapping("/apply")
    public Result<Map<String, Object>> applyRefund(@RequestBody StartRefundDTO dto) {
        String processInstanceId = refundService.startRefundProcess(dto);
        Map<String, Object> data = new HashMap<>();
        data.put("processInstanceId", processInstanceId);
        return Result.ok("退款申请已提交", data);
    }

    @GetMapping("/tasks/{assignee}")
    public Result<Map<String, Object>> getTasks(@PathVariable String assignee) {
        List<Task> tasks = refundService.getUserTasks(assignee);
        List<Map<String, Object>> taskList = tasks.stream().map(task -> {
            Map<String, Object> info = new HashMap<>();
            info.put("taskId", task.getId());
            info.put("name", task.getName());
            info.put("assignee", task.getAssignee());
            info.put("createTime", task.getCreateTime());
            info.put("processInstanceId", task.getProcessInstanceId());
            return info;
        }).collect(Collectors.toList());
        Map<String, Object> data = new HashMap<>();
        data.put("tasks", taskList);
        data.put("count", taskList.size());
        return Result.ok(data);
    }

    @PostMapping("/complete")
    public Result<Void> completeTask(@RequestBody CompleteTaskDTO dto) {
        refundService.completeTask(dto);
        return Result.ok("任务完成", null);
    }

    @GetMapping("/history")
    public Result<Map<String, Object>> getHistory() {
        List<HistoricProcessInstance> histories = refundService.getHistory();
        Map<String, Object> data = new HashMap<>();
        data.put("history", histories);
        data.put("count", histories.size());
        return Result.ok(data);
    }

    @GetMapping("/status")
    public Result<Map<String, Object>> getStatus() {
        long runningCount = refundService.getRunningProcessCount();
        Map<String, Object> data = new HashMap<>();
        data.put("runningProcessCount", runningCount);
        data.put("service", "refund-service");
        return Result.ok(data);
    }
}

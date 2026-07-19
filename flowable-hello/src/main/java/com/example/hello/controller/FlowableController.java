package com.example.hello.controller;

import com.example.hello.dto.CompleteTaskDTO;
import com.example.hello.dto.StartProcessDTO;
import com.example.hello.service.FlowableService;
import org.flowable.engine.history.HistoricProcessInstance;
import org.flowable.task.api.Task;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/flow")
public class FlowableController {

    @Autowired
    private FlowableService flowableService;

    /**
     * 启动请假流程
     *
     */
    @PostMapping("/start")
    public Map<String, Object> startProcess(@RequestBody StartProcessDTO dto) {
        String processInstanceId = flowableService.startProcess(dto);
        
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("message", "流程启动成功");
        response.put("processInstanceId", processInstanceId);
        return response;
    }

    /**
     * 查询用户的待办任务
     * GET /api/flow/tasks/{assignee}
     */
    @GetMapping("/tasks/{assignee}")
    public Map<String, Object> getTasks(@PathVariable String assignee) {
        List<Task> tasks = flowableService.getUserTasks(assignee);
        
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
     * POST /api/flow/complete
     * {
     *     "taskId": "xxxx",
     *     "assignee": "李四",
     *     "approved": true,
     *     "comment": "同意请假"
     * }
     */
    @PostMapping("/complete")
    public Map<String, Object> completeTask(@RequestBody CompleteTaskDTO dto) {
        flowableService.completeTask(dto);
        
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("message", "任务完成");
        return response;
    }

    /**
     * 查询流程历史
     * GET /api/flow/history
     */
    @GetMapping("/history")
    public Map<String, Object> getHistory() {
        List<HistoricProcessInstance> histories = flowableService.getHistory();
        
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("history", histories);
        response.put("count", histories.size());
        return response;
    }

    /**
     * 查看运行状态
     * GET /api/flow/status
     */
    @GetMapping("/status")
    public Map<String, Object> getStatus() {
        long runningCount = flowableService.getRunningProcessCount();
        
        Map<String, Object> response = new HashMap<>();
        response.put("code", 200);
        response.put("runningProcessCount", runningCount);
        response.put("database", "H2");
        response.put("flowableVersion", "6.8.1");
        return response;
    }
}
package com.example.hello.service;

import com.example.hello.dto.CompleteTaskDTO;
import com.example.hello.dto.StartProcessDTO;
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
public class FlowableService {

    @Autowired
    private RuntimeService runtimeService;

    @Autowired
    private TaskService taskService;

    @Autowired
    private HistoryService historyService;

    /**
     * 启动流程实例
     */
    public String startProcess(StartProcessDTO dto) {
        // 设置流程变量
        Map<String, Object> variables = new HashMap<>();
        variables.put("applyUser", dto.getApplyUser());
        variables.put("managerUser", dto.getManagerUser());
        variables.put("days", dto.getDays());
        variables.put("reason", dto.getReason());

        // 启动流程实例
        ProcessInstance processInstance = runtimeService
                .startProcessInstanceByKey("holidayRequest", variables);
        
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

        // 验证办理人是否有权限处理该任务
        Task task = taskService.createTaskQuery()
                .taskId(dto.getTaskId())
                .taskAssignee(dto.getAssignee())
                .singleResult();
        
        if (task == null) {
            throw new RuntimeException("任务不存在或当前用户无权处理");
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
     * 查询运行中的流程实例
     */
    public long getRunningProcessCount() {
        return runtimeService.createProcessInstanceQuery().count();
    }

    /**
     * 删除流程实例
     */
    public void deleteProcessInstance(String processInstanceId, String reason) {
        runtimeService.deleteProcessInstance(processInstanceId, reason);
    }
}
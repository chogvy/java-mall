package com.freshmart.refund.dto;

import lombok.Data;

@Data
public class CompleteTaskDTO {
    private String taskId;
    private String assignee;
    private Boolean approved;
    private String comment;
}

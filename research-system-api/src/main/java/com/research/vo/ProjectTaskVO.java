package com.research.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class ProjectTaskVO {

    private Long id;
    private Long projectId;
    private String title;
    private String description;
    private Long assigneeId;
    private String assigneeName;
    private Integer priority;
    private Integer status;
    private LocalDate startDate;
    private LocalDate dueDate;
    private LocalDate completedDate;
    private LocalDateTime createTime;
}

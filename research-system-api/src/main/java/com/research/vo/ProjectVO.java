package com.research.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class ProjectVO {

    private Long id;
    private String name;
    private String source;
    private String description;
    private Long teamId;
    private String teamName;
    private Long leaderId;
    private String leaderName;
    private BigDecimal totalFunding;
    private String stage;
    private Integer progress;
    private LocalDate startDate;
    private LocalDate endDate;
    private Integer status;
    private LocalDateTime createTime;
}

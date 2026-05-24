package com.research.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class TeamVO {

    private Long id;
    private String name;
    private String researchDirection;
    private String description;
    private Long leaderId;
    private String leaderName;
    private Integer memberCount;
    private LocalDateTime createTime;
}

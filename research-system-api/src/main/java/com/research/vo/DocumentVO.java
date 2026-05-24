package com.research.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class DocumentVO {

    private Long id;
    private String title;
    private String content;
    private String type;
    private Long projectId;
    private String projectName;
    private Long teamId;
    private String teamName;
    private Long authorId;
    private String authorName;
    private String version;
    private String fileUrl;
    private Long fileSize;
    private Integer status;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}

package com.research.dto;

import lombok.Data;

@Data
public class DocumentDTO {

    private Long id;
    private String title;
    private String content;
    private String type;
    private Long projectId;
    private Long teamId;
    private String version;
    private String fileUrl;
    private Long fileSize;
    private Integer status;
    
    // 权限控制字段
    private String accessLevel;        // public-公开, team-团队可见, private-私有
    private Boolean allowCollaboration; // 是否允许协作编辑
}

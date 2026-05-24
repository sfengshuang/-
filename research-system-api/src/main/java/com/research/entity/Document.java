package com.research.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("document")
public class Document {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String title;

    private String content;

    private String type;

    private Long projectId;

    private Long teamId;

    private Long authorId;

    private String version;

    private String fileUrl;

    private Long fileSize;

    private Integer status;

    // 权限控制：public-公开, team-团队可见, private-私有
    private String accessLevel;

    // 是否允许多人协作编辑
    private Boolean allowCollaboration;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    @TableField(fill = FieldFill.INSERT)
    private Integer deleted;
}

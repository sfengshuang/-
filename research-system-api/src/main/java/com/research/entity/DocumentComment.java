package com.research.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("document_comment")
public class DocumentComment {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long documentId;

    private Long userId;

    private String content;

    // 评论位置（可选，用于批注）
    private Integer lineNumber;

    private String selectedText;

    // 父评论ID（用于回复）
    private Long parentId;

    private Integer status; // 0-未解决, 1-已解决

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    @TableField(fill = FieldFill.INSERT)
    private Integer deleted;
}

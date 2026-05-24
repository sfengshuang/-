package com.research.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("funding_audit_log")
public class FundingAuditLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long expenseId;

    // 审核类型：leader_review-主持人审核, admin_review-管理员复核
    private String auditType;

    private Long auditorId;

    private Integer action; // 1-通过, 2-拒绝

    private String comment;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}

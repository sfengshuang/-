package com.research.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("funding_expense")
public class FundingExpense {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long projectId;

    private String category;

    private BigDecimal amount;

    private String description;

    private String invoiceUrl;

    private Long applicantId;

    private LocalDateTime applyTime;

    private Integer status; // 0-待审核, 1-主持人已通过, 2-管理员已复核, 3-已拒绝

    private Long reviewerId; // 主持人审核ID

    private LocalDateTime reviewTime; // 主持人审核时间

    private String reviewComment; // 主持人审核意见

    // 管理员复核字段
    private Long adminReviewerId; // 管理员复核ID

    private LocalDateTime adminReviewTime; // 管理员复核时间

    private String adminReviewComment; // 管理员复核意见
}

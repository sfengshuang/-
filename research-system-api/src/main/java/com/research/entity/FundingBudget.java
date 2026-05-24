package com.research.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("funding_budget")
public class FundingBudget {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long projectId;

    private String category;

    private BigDecimal amount;

    private String description;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}

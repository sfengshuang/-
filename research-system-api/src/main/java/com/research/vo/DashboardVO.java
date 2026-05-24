package com.research.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class DashboardVO {

    private Integer projectCount;
    private Integer teamMemberCount;
    private Integer documentCount;
    private Integer achievementCount;

    private BigDecimal totalFunding;
    private BigDecimal usedFunding;
    private BigDecimal remainingFunding;

    private Integer pendingProjectCount;
    private Integer pendingExpenseCount;
}

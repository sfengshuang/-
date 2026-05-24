package com.research.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class FundingExpenseVO {

    private Long id;
    private Long projectId;
    private String projectName;
    private String category;
    private BigDecimal amount;
    private String description;
    private String invoiceUrl;
    private Long applicantId;
    private String applicantName;
    private LocalDateTime applyTime;
    private Integer status;
    private Long reviewerId;
    private String reviewerName;
    private LocalDateTime reviewTime;
    private String reviewComment;
}

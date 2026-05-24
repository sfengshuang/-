package com.research.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class FundingExpenseDTO {

    private Long id;
    private Long projectId;
    private String category;
    private BigDecimal amount;
    private String description;
    private String invoiceUrl;
    private Integer status;
    private String reviewComment;
}

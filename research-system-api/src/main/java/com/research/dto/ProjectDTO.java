package com.research.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class ProjectDTO {

    private Long id;

    @NotBlank(message = "项目名称不能为空")
    private String name;

    private String source;

    private String description;

    private Long teamId;

    private BigDecimal totalFunding;

    private String stage;

    private Integer progress;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate startDate;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate endDate;

    private Integer status;
}

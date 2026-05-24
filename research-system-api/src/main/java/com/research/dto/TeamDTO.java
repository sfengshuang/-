package com.research.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class TeamDTO {

    private Long id;

    @NotBlank(message = "团队名称不能为空")
    private String name;

    private String researchDirection;

    private String description;
}

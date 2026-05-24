package com.research.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class AchievementVO {

    private Long id;
    private String title;
    private String type;
    private String authors;
    private String publishInfo;
    private LocalDate publishDate;
    private String abstractText;
    private String keywords;
    private String attachmentUrl;
    private Long teamId;
    private String teamName;
    private Long projectId;
    private String projectName;
    private Integer status;
    private LocalDateTime createTime;
}

package com.research.dto;

import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Data
public class AchievementDTO {

    private Long id;
    private String title;
    private String type;
    private String authors; // JSON格式的作者列表
    private String firstAuthor; // 第一作者
    private String correspondingAuthor; // 通讯作者
    private String publishInfo;
    private String patentNumber; // 专利号
    private String journalName; // 期刊名称
    private String doi; // DOI号
    private String issn; // ISSN号

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate publishDate;

    @DateTimeFormat(pattern = "yyyy-MM-dd")
    private LocalDate grantDate; // 授权日期

    private String abstractText;
    private String keywords;
    private String attachmentUrl;
    private String attachmentName;
    private Long attachmentSize;
    private Long teamId;
    private Long projectId;
    private Integer status;
    private String level; // 成果级别
    private String awardLevel; // 获奖等级
    private Integer isPublic; // 是否公开

    // 详细作者信息（用于保存多作者）
    private List<Map<String, Object>> authorList;
}

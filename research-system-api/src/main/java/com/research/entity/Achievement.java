package com.research.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("achievement")
public class Achievement {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String title; // 成果名称

    // 成果类型：paper-论文, patent-专利, software-软著, award-获奖, other-其他
    private String type;

    // 作者列表（JSON格式，支持多作者）
    private String authors;

    // 第一作者
    private String firstAuthor;

    // 通讯作者
    private String correspondingAuthor;

    // 发表信息（期刊名称/专利号/软件登记号/奖项名称）
    private String publishInfo;

    // 专利号（仅专利类型使用）
    private String patentNumber;

    // 期刊名称（仅论文类型使用）
    private String journalName;

    // DOI号
    private String doi;

    // ISSN号
    private String issn;

    // 发表日期
    private LocalDate publishDate;

    // 授权日期
    private LocalDate grantDate;

    @TableField("abstract")
    private String abstractText; // 摘要

    private String keywords; // 关键词（逗号分隔）

    // 成果级别：national-国家级, provincial-省级, university-校级
    private String level;

    // 获奖等级（仅获奖类型使用）：first-一等奖, second-二等奖, third-三等奖
    private String awardLevel;

    // 附件URL
    private String attachmentUrl;

    // 附件名称
    private String attachmentName;

    // 附件大小（字节）
    private Long attachmentSize;

    // 关联团队
    private Long teamId;

    // 关联项目
    private Long projectId;

    // 创建者
    private Long creatorId;

    // 状态：0-待审核, 1-已发布, 2-已驳回
    private Integer status;

    // 浏览量
    private Integer viewCount;

    // 是否公开：0-不公开, 1-公开
    private Integer isPublic;

    // 分享码（用于对外分享）
    private String shareCode;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    @TableField(fill = FieldFill.INSERT)
    private Integer deleted;
}

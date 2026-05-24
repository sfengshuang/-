package com.research.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 成果作者实体类
 * 支持多作者管理，记录作者顺序和类型
 */
@Data
@TableName("achievement_author")
public class AchievementAuthor {

    @TableId(type = IdType.AUTO)
    private Long id;

    // 成果ID
    private Long achievementId;

    // 作者用户ID（如果已注册用户）
    private Long userId;

    // 作者姓名（支持外部作者）
    private String authorName;

    // 作者单位
    private String authorUnit;

    // 作者顺序（从1开始）
    private Integer authorOrder;

    // 作者类型：first-第一作者, corresponding-通讯作者, coauthor-共同作者
    private String authorType;

    // 邮箱
    private String email;

    // 是否已注册用户
    private Integer isRegistered;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}

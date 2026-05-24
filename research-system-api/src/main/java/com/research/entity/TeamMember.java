package com.research.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("team_member")
public class TeamMember {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long teamId;

    private Long userId;

    /**
     * 角色：leader-负责人，core-核心成员，member-普通成员
     */
    private String role;

    /**
     * 权限标识，JSON格式存储
     * 例如：{"canEditProject": true, "canManageFunding": true, "canApproveExpense":
     * false}
     */
    private String permissions;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime joinTime;

    /**
     * 加入方式：invite-邀请，apply-申请
     */
    private String joinType;

    /**
     * 状态：1-正常，0-已移除
     */
    private Integer status;
}

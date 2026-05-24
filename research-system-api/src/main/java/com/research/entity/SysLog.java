package com.research.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 系统操作日志实体类
 */
@Data
@TableName("sys_log")
public class SysLog {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String username;

    // 操作类型：CREATE-创建, UPDATE-更新, DELETE-删除, QUERY-查询, LOGIN-登录, LOGOUT-登出
    private String operation;

    // 模块名称：用户管理, 项目管理, 经费管理, 成果管理, 团队管理, 文档管理
    private String module;

    private String method;

    private String params;

    private String ip;

    private String userAgent;

    // 状态：0-失败, 1-成功
    private Integer status;

    private String errorMessage;

    // 执行时间（毫秒）
    private Integer executeTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}

package com.research.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.research.entity.TeamMember;

import java.util.List;

public interface TeamMemberService extends IService<TeamMember> {

    /**
     * 获取团队成员列表
     */
    List<TeamMember> getMembersByTeamId(Long teamId);

    /**
     * 添加成员
     */
    boolean addMember(Long teamId, Long userId, String role, String joinType);

    /**
     * 移除成员
     */
    boolean removeMember(Long memberId);

    /**
     * 更新成员角色
     */
    boolean updateMemberRole(Long memberId, String role);

    /**
     * 更新成员权限
     */
    boolean updateMemberPermissions(Long memberId, String permissions);

    /**
     * 检查用户是否有指定权限
     */
    boolean hasPermission(Long teamId, Long userId, String permission);

    /**
     * 通过学号/工号查找用户并添加
     */
    boolean inviteByStudentId(Long teamId, String studentId, String role);

    /**
     * 通过用户ID获取成员信息
     */
    TeamMember getMemberByUserId(Long userId);
    
    /**
     * 通过用户ID获取所有成员信息（一个用户可能在多个团队）
     */
    List<TeamMember> getMembersByUserId(Long userId);
}

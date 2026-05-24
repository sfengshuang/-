package com.research.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.research.entity.TeamMember;
import com.research.entity.User;
import com.research.mapper.TeamMemberMapper;
import com.research.service.TeamMemberService;
import com.research.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class TeamMemberServiceImpl extends ServiceImpl<TeamMemberMapper, TeamMember> implements TeamMemberService {

    @Autowired
    private UserService userService;

    @Override
    public List<TeamMember> getMembersByTeamId(Long teamId) {
        LambdaQueryWrapper<TeamMember> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TeamMember::getTeamId, teamId);
        wrapper.eq(TeamMember::getStatus, 1);
        wrapper.orderByAsc(TeamMember::getJoinTime);
        return list(wrapper);
    }

    @Override
    public boolean addMember(Long teamId, Long userId, String role, String joinType) {
        // 检查用户是否存在
        User user = userService.getById(userId);
        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        // 检查是否已经是成员（包括已移除的成员）
        LambdaQueryWrapper<TeamMember> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TeamMember::getTeamId, teamId);
        wrapper.eq(TeamMember::getUserId, userId);
        TeamMember existingMember = getOne(wrapper);

        if (existingMember != null) {
            if (existingMember.getStatus() == 1) {
                // 正常状态的成员
                throw new RuntimeException("用户「" + user.getRealName() + "」已经是团队成员");
            } else {
                // 已移除的成员，重新激活
                existingMember.setRole(role);
                existingMember.setStatus(1);
                existingMember.setJoinType(joinType != null ? joinType : "invite");
                existingMember.setJoinTime(LocalDateTime.now());
                existingMember.setPermissions(getDefaultPermissions(role));
                return updateById(existingMember);
            }
        }

        // 创建新成员
        TeamMember member = new TeamMember();
        member.setTeamId(teamId);
        member.setUserId(userId);
        member.setRole(role);
        member.setJoinType(joinType != null ? joinType : "invite");
        member.setStatus(1);
        member.setJoinTime(LocalDateTime.now());

        // 根据角色设置默认权限
        member.setPermissions(getDefaultPermissions(role));

        return save(member);
    }

    @Override
    public boolean removeMember(Long memberId) {
        TeamMember member = getById(memberId);
        if (member == null) {
            throw new RuntimeException("成员不存在");
        }

        if ("leader".equals(member.getRole())) {
            throw new RuntimeException("不能移除负责人");
        }

        member.setStatus(0);
        return updateById(member);
    }

    @Override
    public boolean updateMemberRole(Long memberId, String role) {
        TeamMember member = getById(memberId);
        if (member == null) {
            throw new RuntimeException("成员不存在");
        }

        member.setRole(role);
        member.setPermissions(getDefaultPermissions(role));
        return updateById(member);
    }

    @Override
    public boolean updateMemberPermissions(Long memberId, String permissions) {
        TeamMember member = getById(memberId);
        if (member == null) {
            throw new RuntimeException("成员不存在");
        }

        member.setPermissions(permissions);
        return updateById(member);
    }

    @Override
    public boolean hasPermission(Long teamId, Long userId, String permission) {
        LambdaQueryWrapper<TeamMember> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TeamMember::getTeamId, teamId);
        wrapper.eq(TeamMember::getUserId, userId);
        wrapper.eq(TeamMember::getStatus, 1);

        TeamMember member = getOne(wrapper);
        if (member == null) {
            return false;
        }

        // 负责人拥有所有权限
        if ("leader".equals(member.getRole())) {
            return true;
        }

        // 检查权限JSON
        String permissions = member.getPermissions();
        if (permissions == null || permissions.isEmpty()) {
            return false;
        }

        // 简单检查权限字符串（实际项目中应该解析JSON）
        return permissions.contains("\"" + permission + "\":true");
    }

    @Override
    public boolean inviteByStudentId(Long teamId, String studentId, String role) {
        // 通过学号/工号查找用户
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getStudentId, studentId);
        User user = userService.getOne(wrapper);

        if (user == null) {
            throw new RuntimeException("未找到学号/工号为「" + studentId + "」的用户");
        }

        // 添加成员（addMember方法内部已处理重复检查）
        return addMember(teamId, user.getId(), role, "invite");
    }

    @Override
    public TeamMember getMemberByUserId(Long userId) {
        LambdaQueryWrapper<TeamMember> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TeamMember::getUserId, userId);
        wrapper.eq(TeamMember::getStatus, 1);
        // 获取所有团队成员身份
        List<TeamMember> members = list(wrapper);
        if (members != null && !members.isEmpty()) {
            // 如果用户是某个团队的负责人，返回该团队
            for (TeamMember member : members) {
                if ("leader".equals(member.getRole())) {
                    return member;
                }
            }
            // 否则返回第一个团队成员身份
            return members.get(0);
        }
        return null;
    }
    
    @Override
    public List<TeamMember> getMembersByUserId(Long userId) {
        LambdaQueryWrapper<TeamMember> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TeamMember::getUserId, userId);
        wrapper.eq(TeamMember::getStatus, 1);
        return list(wrapper);
    }

    /**
     * 根据角色获取默认权限
     */
    private String getDefaultPermissions(String role) {
        return switch (role) {
            case "leader" ->
                "{\"canEditProject\":true,\"canManageFunding\":true,\"canApproveExpense\":true,\"canManageMember\":true,\"canDeleteProject\":true}";
            case "core" ->
                "{\"canEditProject\":true,\"canManageFunding\":false,\"canApproveExpense\":true,\"canManageMember\":false,\"canDeleteProject\":false}";
            default ->
                "{\"canEditProject\":false,\"canManageFunding\":false,\"canApproveExpense\":false,\"canManageMember\":false,\"canDeleteProject\":false}";
        };
    }
}

package com.research.controller;

import com.research.common.Result;
import com.research.entity.TeamMember;
import com.research.entity.User;
import com.research.service.TeamMemberService;
import com.research.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/team-member")
public class TeamMemberController {

    @Autowired
    private TeamMemberService teamMemberService;

    @Autowired
    private UserService userService;

    /**
     * 获取团队成员列表
     */
    @GetMapping("/list/{teamId}")
    public Result<List<Map<String, Object>>> getMembers(@PathVariable Long teamId) {
        List<TeamMember> members = teamMemberService.getMembersByTeamId(teamId);

        List<Map<String, Object>> result = members.stream().map(member -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", member.getId());
            map.put("teamId", member.getTeamId());
            map.put("userId", member.getUserId());
            map.put("role", member.getRole());
            map.put("permissions", member.getPermissions());
            map.put("joinTime", member.getJoinTime());
            map.put("joinType", member.getJoinType());

            // 获取用户信息
            User user = userService.getById(member.getUserId());
            if (user != null) {
                map.put("username", user.getUsername());
                map.put("realName", user.getRealName());
                map.put("studentId", user.getStudentId());
                map.put("email", user.getEmail());
                map.put("phone", user.getPhone());
                map.put("department", user.getDepartment());
            }

            return map;
        }).toList();

        return Result.success(result);
    }

    /**
     * 添加成员
     */
    @PostMapping
    @PreAuthorize("hasRole('admin') or hasRole('leader')")
    public Result<Void> addMember(@RequestBody Map<String, Object> params) {
        Long teamId = Long.valueOf(params.get("teamId").toString());
        Long userId = Long.valueOf(params.get("userId").toString());
        String role = params.get("role").toString();

        teamMemberService.addMember(teamId, userId, role, "invite");
        return Result.success();
    }

    /**
     * 通过学号/工号邀请成员
     */
    @PostMapping("/invite")
    @PreAuthorize("hasRole('admin') or hasRole('leader')")
    public Result<Void> inviteByStudentId(@RequestBody Map<String, Object> params) {
        Long teamId = Long.valueOf(params.get("teamId").toString());
        String studentId = params.get("studentId").toString();
        String role = params.getOrDefault("role", "member").toString();

        teamMemberService.inviteByStudentId(teamId, studentId, role);
        return Result.success();
    }

    /**
     * 移除成员
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('admin') or hasRole('leader')")
    public Result<Void> removeMember(@PathVariable Long id) {
        teamMemberService.removeMember(id);
        return Result.success();
    }

    /**
     * 更新成员角色
     */
    @PutMapping("/role/{id}")
    @PreAuthorize("hasRole('admin') or hasRole('leader')")
    public Result<Void> updateRole(@PathVariable Long id, @RequestBody Map<String, Object> params) {
        String role = params.get("role").toString();
        teamMemberService.updateMemberRole(id, role);
        return Result.success();
    }

    /**
     * 更新成员权限
     */
    @PutMapping("/permissions/{id}")
    @PreAuthorize("hasRole('admin') or hasRole('leader')")
    public Result<Void> updatePermissions(@PathVariable Long id, @RequestBody Map<String, Object> params) {
        String permissions = params.get("permissions").toString();
        teamMemberService.updateMemberPermissions(id, permissions);
        return Result.success();
    }

    /**
     * 检查权限
     */
    @GetMapping("/check-permission")
    public Result<Boolean> checkPermission(@RequestParam Long teamId, @RequestParam String permission) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userService.getByUsername(username);

        if (currentUser == null) {
            return Result.success(false);
        }

        boolean hasPermission = teamMemberService.hasPermission(teamId, currentUser.getId(), permission);
        return Result.success(hasPermission);
    }

    /**
     * 获取所有用户列表（用于添加成员时选择）
     */
    @GetMapping("/users")
    public Result<List<User>> getAllUsers() {
        List<User> users = userService.list();
        return Result.success(users);
    }
}

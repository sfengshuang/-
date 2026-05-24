package com.research.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.research.common.Result;
import com.research.entity.*;
import com.research.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 系统管理模块
 * 管理员后台：用户管理、项目审核、系统日志
 */
@RestController
@RequestMapping("/system")
@PreAuthorize("hasRole('admin')")
public class SystemController {

    @Autowired
    private UserService userService;

    @Autowired
    private ProjectService projectService;

    @Autowired
    private SysLogService sysLogService;

    @Autowired
    private SysLoginLogService sysLoginLogService;

    @Autowired
    private org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    // ==================== 用户管理 ====================

    /**
     * 获取用户列表（分页）
     */
    @GetMapping("/user/page")
    public Result<Page<User>> getUserPage(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String role) {

        Page<User> page = new Page<>(current, size);
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();

        if (username != null && !username.isEmpty()) {
            wrapper.like(User::getUsername, username);
        }
        if (role != null && !role.isEmpty()) {
            wrapper.eq(User::getRole, role);
        }

        wrapper.orderByDesc(User::getCreateTime);
        Page<User> result = userService.page(page, wrapper);

        // 隐藏密码
        result.getRecords().forEach(user -> user.setPassword(null));

        return Result.success(result);
    }

    /**
     * 获取所有用户列表（用于添加项目成员时选择用户）
     */
    @GetMapping("/user/list")
    public Result<List<User>> getUserList() {
        List<User> users = userService.list();
        // 隐藏密码信息，避免安全风险
        users.forEach(user -> user.setPassword(null));
        return Result.success(users);
    }

    /**
     * 添加用户
     */
    @com.research.annotation.SysLog(module = "用户管理", operation = "CREATE", description = "添加用户")
    @PostMapping("/user")
    public Result<Void> addUser(@RequestBody User user) {
        // 检查用户名是否已存在
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, user.getUsername());
        long count = userService.count(wrapper);
        if (count > 0) {
            return Result.error("用户名已存在");
        }

        // 设置默认密码
        user.setPassword(passwordEncoder.encode("123456"));
        userService.save(user);

        return Result.success();
    }

    /**
     * 删除用户
     */
    @com.research.annotation.SysLog(module = "用户管理", operation = "DELETE", description = "删除用户")
    @DeleteMapping("/user/{id}")
    public Result<Void> deleteUser(@PathVariable Long id) {
        User user = userService.getById(id);
        if (user == null) {
            return Result.error("用户不存在");
        }

        // 不允许删除admin账号
        if ("admin".equals(user.getUsername())) {
            return Result.error("不能删除管理员账号");
        }

        userService.removeById(id);
        return Result.success();
    }

    /**
     * 重置用户密码
     */
    @com.research.annotation.SysLog(module = "用户管理", operation = "UPDATE", description = "重置用户密码")
    @PutMapping("/user/resetPassword/{id}")
    public Result<Void> resetPassword(@PathVariable Long id) {
        User user = userService.getById(id);
        if (user == null) {
            return Result.error("用户不存在");
        }

        // 重置为默认密码
        user.setPassword(passwordEncoder.encode("123456"));
        userService.updateById(user);

        return Result.success();
    }

    /**
     * 更新用户状态（启用/禁用）
     */
    @com.research.annotation.SysLog(module = "用户管理", operation = "UPDATE", description = "更新用户状态")
    @PutMapping("/user/status/{id}")
    public Result<Void> updateUserStatus(@PathVariable Long id, @RequestParam Integer status) {
        User user = userService.getById(id);
        if (user == null) {
            return Result.error("用户不存在");
        }

        // 只更新status字段，避免其他字段为null导致的问题
        com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<User> updateWrapper = new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<>();
        updateWrapper.eq(User::getId, id)
                .set(User::getStatus, status);
        userService.update(updateWrapper);

        return Result.success();
    }

    /**
     * 更新用户信息
     */
    @com.research.annotation.SysLog(module = "用户管理", operation = "UPDATE", description = "更新用户信息")
    @PutMapping("/user")
    public Result<Void> updateUser(@RequestBody User user) {
        System.out.println("=== 开始更新用户 ===");
        System.out.println("用户ID: " + user.getId());
        System.out.println("姓名: " + user.getRealName());
        System.out.println("邮箱: " + user.getEmail());

        if (user.getId() == null) {
            return Result.error("用户ID不能为空");
        }

        User existingUser = userService.getById(user.getId());
        if (existingUser == null) {
            return Result.error("用户不存在");
        }

        try {
            // 使用LambdaUpdateWrapper，只更新非null字段
            com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<User> updateWrapper = new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<>();
            updateWrapper.eq(User::getId, user.getId());

            boolean hasUpdate = false;

            if (user.getRealName() != null) {
                updateWrapper.set(User::getRealName, user.getRealName());
                hasUpdate = true;
                System.out.println("更新姓名: " + user.getRealName());
            }
            if (user.getStudentId() != null) {
                updateWrapper.set(User::getStudentId, user.getStudentId());
                hasUpdate = true;
            }
            if (user.getRole() != null) {
                updateWrapper.set(User::getRole, user.getRole());
                hasUpdate = true;
            }
            if (user.getDepartment() != null) {
                updateWrapper.set(User::getDepartment, user.getDepartment());
                hasUpdate = true;
            }
            if (user.getEmail() != null) {
                updateWrapper.set(User::getEmail, user.getEmail());
                hasUpdate = true;
            }
            if (user.getPhone() != null) {
                updateWrapper.set(User::getPhone, user.getPhone());
                hasUpdate = true;
            }

            if (!hasUpdate) {
                return Result.error("没有需要更新的字段");
            }

            System.out.println("执行更新操作...");
            boolean success = userService.update(updateWrapper);
            System.out.println("更新结果: " + success);

            if (success) {
                return Result.success();
            } else {
                return Result.error("更新失败");
            }
        } catch (Exception e) {
            System.err.println("更新用户信息失败: " + e.getMessage());
            e.printStackTrace();
            return Result.error("更新用户信息失败: " + e.getMessage());
        }
    }

    // ==================== 项目审核 ====================

    /**
     * 获取待审核项目列表
     */
    @GetMapping("/project/pending")
    public Result<List<Project>> getPendingProjects() {
        LambdaQueryWrapper<Project> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Project::getStatus, 0); // 0-待审核
        wrapper.orderByDesc(Project::getCreateTime);
        List<Project> projects = projectService.list(wrapper);

        return Result.success(projects);
    }

    /**
     * 项目立项审核
     */
    @com.research.annotation.SysLog(module = "项目审核", operation = "UPDATE", description = "项目立项审核")
    @PutMapping("/project/approve/{id}")
    public Result<Void> approveProject(
            @PathVariable Long id,
            @RequestParam Boolean approved,
            @RequestParam(required = false) String comment) {

        Project project = projectService.getById(id);
        if (project == null) {
            return Result.error("项目不存在");
        }

        if (project.getStatus() != 0) {
            return Result.error("该项目已经审核过了");
        }

        if (approved) {
            // 审核通过：状态改为进行中
            project.setStatus(1);
            project.setStage("进行中");
        } else {
            // 审核驳回：状态改为已终止
            project.setStatus(3);
            project.setStage("已驳回");
        }

        projectService.updateById(project);
        return Result.success();
    }

    /**
     * 项目结题审核
     */
    @com.research.annotation.SysLog(module = "项目审核", operation = "UPDATE", description = "项目结题审核")
    @PutMapping("/project/complete/{id}")
    public Result<Void> completeProject(
            @PathVariable Long id,
            @RequestParam Boolean approved,
            @RequestParam(required = false) String comment) {

        Project project = projectService.getById(id);
        if (project == null) {
            return Result.error("项目不存在");
        }

        if (project.getStatus() != 2) { // 2-待结题
            return Result.error("该项目不在结题审核状态");
        }

        if (approved) {
            // 结题通过：状态改为已完成
            project.setStatus(4);
            project.setStage("已结题");
        } else {
            // 结题驳回：状态改回进行中
            project.setStatus(1);
            project.setStage("进行中");
        }

        projectService.updateById(project);
        return Result.success();
    }

    /**
     * 获取所有项目（用于审核管理）
     */
    @GetMapping("/project/all")
    public Result<Page<Project>> getAllProjects(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String stage) {

        Page<Project> page = new Page<>(current, size);
        LambdaQueryWrapper<Project> wrapper = new LambdaQueryWrapper<>();

        if (status != null) {
            wrapper.eq(Project::getStatus, status);
        }
        if (stage != null && !stage.isEmpty()) {
            wrapper.eq(Project::getStage, stage);
        }

        wrapper.orderByDesc(Project::getCreateTime);
        Page<Project> result = projectService.page(page, wrapper);

        return Result.success(result);
    }

    // ==================== 系统日志 ====================

    /**
     * 获取操作日志（分页）
     */
    @GetMapping("/log/operation")
    public Result<Page<SysLog>> getOperationLog(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) String module,
            @RequestParam(required = false) String operation,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate) {

        Page<SysLog> page = new Page<>(current, size);
        LambdaQueryWrapper<SysLog> wrapper = new LambdaQueryWrapper<>();

        if (username != null && !username.isEmpty()) {
            wrapper.eq(SysLog::getUsername, username);
        }
        if (module != null && !module.isEmpty()) {
            wrapper.eq(SysLog::getModule, module);
        }
        if (operation != null && !operation.isEmpty()) {
            wrapper.eq(SysLog::getOperation, operation);
        }
        if (startDate != null) {
            wrapper.ge(SysLog::getCreateTime, startDate.atStartOfDay());
        }
        if (endDate != null) {
            wrapper.le(SysLog::getCreateTime, endDate.atTime(23, 59, 59));
        }

        wrapper.orderByDesc(SysLog::getCreateTime);
        Page<SysLog> result = sysLogService.page(page, wrapper);

        return Result.success(result);
    }

    /**
     * 获取登录日志（分页）
     */
    @GetMapping("/log/login")
    public Result<Page<SysLoginLog>> getLoginLog(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String username,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate) {

        Page<SysLoginLog> page = new Page<>(current, size);
        LambdaQueryWrapper<SysLoginLog> wrapper = new LambdaQueryWrapper<>();

        if (username != null && !username.isEmpty()) {
            wrapper.eq(SysLoginLog::getUsername, username);
        }
        if (startDate != null) {
            wrapper.ge(SysLoginLog::getLoginTime, startDate.atStartOfDay());
        }
        if (endDate != null) {
            wrapper.le(SysLoginLog::getLoginTime, endDate.atTime(23, 59, 59));
        }

        wrapper.orderByDesc(SysLoginLog::getLoginTime);
        Page<SysLoginLog> result = sysLoginLogService.page(page, wrapper);

        return Result.success(result);
    }

    /**
     * 获取日志统计信息
     */
    @GetMapping("/log/statistics")
    public Result<Map<String, Object>> getLogStatistics() {
        Map<String, Object> statistics = new HashMap<>();

        // 操作日志统计
        long totalOperationLogs = sysLogService.count();
        statistics.put("totalOperationLogs", totalOperationLogs);

        // 登录日志统计
        long totalLoginLogs = sysLoginLogService.count();
        statistics.put("totalLoginLogs", totalLoginLogs);

        // 登录成功/失败统计
        LambdaQueryWrapper<SysLoginLog> successWrapper = new LambdaQueryWrapper<>();
        successWrapper.eq(SysLoginLog::getStatus, 1);
        long successLogins = sysLoginLogService.count(successWrapper);

        LambdaQueryWrapper<SysLoginLog> failWrapper = new LambdaQueryWrapper<>();
        failWrapper.eq(SysLoginLog::getStatus, 0);
        long failLogins = sysLoginLogService.count(failWrapper);

        statistics.put("successLogins", successLogins);
        statistics.put("failLogins", failLogins);

        // 操作类型统计
        List<SysLog> allLogs = sysLogService.list();
        Map<String, Long> operationStats = allLogs.stream()
                .filter(log -> log.getOperation() != null)
                .collect(Collectors.groupingBy(SysLog::getOperation, Collectors.counting()));
        statistics.put("operationStats", operationStats);

        // 模块统计
        Map<String, Long> moduleStats = allLogs.stream()
                .filter(log -> log.getModule() != null)
                .collect(Collectors.groupingBy(SysLog::getModule, Collectors.counting()));
        statistics.put("moduleStats", moduleStats);

        return Result.success(statistics);
    }

    /**
     * 清理日志
     */
    @com.research.annotation.SysLog(module = "系统日志", operation = "DELETE", description = "清理日志")
    @DeleteMapping("/log/clear")
    public Result<Void> clearLogs(
            @RequestParam(required = false) String logType,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate beforeDate) {

        if ("operation".equals(logType)) {
            // 清理操作日志
            if (beforeDate != null) {
                LambdaQueryWrapper<SysLog> wrapper = new LambdaQueryWrapper<>();
                wrapper.lt(SysLog::getCreateTime, beforeDate.atStartOfDay());
                sysLogService.remove(wrapper);
            } else {
                sysLogService.remove(new LambdaQueryWrapper<>());
            }
        } else if ("login".equals(logType)) {
            // 清理登录日志
            if (beforeDate != null) {
                LambdaQueryWrapper<SysLoginLog> wrapper = new LambdaQueryWrapper<>();
                wrapper.lt(SysLoginLog::getLoginTime, beforeDate.atStartOfDay());
                sysLoginLogService.remove(wrapper);
            } else {
                sysLoginLogService.remove(new LambdaQueryWrapper<>());
            }
        } else {
            return Result.error("日志类型参数错误");
        }

        return Result.success();
    }
}

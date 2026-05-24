package com.research.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.research.common.Result;
import com.research.dto.ProjectDTO;
import com.research.entity.*;
import com.research.service.*;
import com.research.vo.ProjectVO;
import jakarta.validation.Valid;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/project")
public class ProjectController {

    @Autowired
    private ProjectService projectService;

    @Autowired
    private UserService userService;

    @Autowired
    private ProjectTaskService taskService;

    @Autowired
    private TeamMemberService teamMemberService;

    @Autowired
    private TeamService teamService;

    @Autowired
    private FundingBudgetService budgetService;

    @Autowired
    private FundingExpenseService expenseService;

    /**
     * 添加项目成员（直接添加到项目对应的团队）
     */
    @PostMapping("/{projectId}/member")
    @PreAuthorize("hasRole('admin') or hasRole('leader')")
    public Result<Void> addMember(@PathVariable Long projectId, @RequestBody Map<String, Object> params) {
        Project project = projectService.getById(projectId);
        if (project == null) {
            return Result.error("项目不存在");
        }

        if (project.getTeamId() == null) {
            return Result.error("项目未关联团队");
        }

        Long userId = Long.valueOf(params.get("userId").toString());
        String role = params.getOrDefault("role", "member").toString();

        try {
            // 使用TeamMemberService的addMember方法，会自动处理：
            // 1. 检查用户是否存在
            // 2. 检查是否已经是成员（包括已移除的成员）
            // 3. 设置permissions和joinType
            // 4. 如果是已移除成员，会重新激活
            teamMemberService.addMember(project.getTeamId(), userId, role, "invite");
            return Result.success();
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("添加成员失败：" + e.getMessage());
        }
    }

    /**
     * 获取项目成员列表
     */
    @GetMapping("/{projectId}/members")
    public Result<List<Map<String, Object>>> getMembers(@PathVariable Long projectId) {
        Project project = projectService.getById(projectId);
        if (project == null) {
            return Result.error("项目不存在");
        }

        LambdaQueryWrapper<TeamMember> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TeamMember::getTeamId, project.getTeamId());
        wrapper.eq(TeamMember::getStatus, 1);
        List<TeamMember> members = teamMemberService.list(wrapper);

        List<Map<String, Object>> result = members.stream().map(member -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", member.getId());
            map.put("role", member.getRole());
            map.put("joinTime", member.getJoinTime());

            User user = userService.getById(member.getUserId());
            if (user != null) {
                map.put("userId", user.getId());
                map.put("username", user.getUsername());
                map.put("realName", user.getRealName());
                map.put("department", user.getDepartment());
            }

            return map;
        }).collect(Collectors.toList());

        return Result.success(result);
    }

    /**
     * 移除项目成员
     */
    @DeleteMapping("/{projectId}/member/{memberId}")
    @PreAuthorize("hasRole('admin') or hasRole('leader')")
    public Result<Void> removeMember(@PathVariable Long projectId, @PathVariable Long memberId) {
        try {
            // 使用TeamMemberService的removeMember方法，会：
            // 1. 检查成员是否存在
            // 2. 检查是否是负责人（不能移除）
            // 3. 软删除（设置status=0）而不是物理删除
            teamMemberService.removeMember(memberId);
            return Result.success();
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("移除成员失败：" + e.getMessage());
        }
    }

    @GetMapping("/list")
    public Result<List<ProjectVO>> list() {
        LambdaQueryWrapper<Project> wrapper = new LambdaQueryWrapper<>();
        // 查询所有状态的项目（0-待审核, 1-进行中, 2-已完成, 3-已终止）
        wrapper.in(Project::getStatus, 0, 1, 2, 3);
        wrapper.orderByDesc(Project::getCreateTime);
        List<Project> projects = projectService.list(wrapper);

        List<ProjectVO> projectVOList = projects.stream().map(project -> {
            ProjectVO vo = new ProjectVO();
            BeanUtils.copyProperties(project, vo);
            return vo;
        }).collect(Collectors.toList());

        return Result.success(projectVOList);
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> getDetail(@PathVariable Long id) {
        Project project = projectService.getById(id);
        if (project == null) {
            return Result.error("项目不存在");
        }

        Map<String, Object> detail = new HashMap<>();

        // 项目基本信息
        ProjectVO vo = new ProjectVO();
        BeanUtils.copyProperties(project, vo);
        detail.put("project", vo);

        // 任务统计
        LambdaQueryWrapper<ProjectTask> taskWrapper = new LambdaQueryWrapper<>();
        taskWrapper.eq(ProjectTask::getProjectId, id);
        List<ProjectTask> allTasks = taskService.list(taskWrapper);

        Map<String, Object> taskStats = new HashMap<>();
        taskStats.put("total", allTasks.size());
        taskStats.put("notStarted", allTasks.stream().filter(t -> t.getStatus() == 0).count());
        taskStats.put("inProgress", allTasks.stream().filter(t -> t.getStatus() == 1).count());
        taskStats.put("completed", allTasks.stream().filter(t -> t.getStatus() == 2).count());

        // 计算完成率
        double completionRate = allTasks.isEmpty() ? 0
                : (double) allTasks.stream().filter(t -> t.getStatus() == 2).count() / allTasks.size() * 100;
        taskStats.put("completionRate", Math.round(completionRate * 10) / 10.0);

        detail.put("taskStats", taskStats);
        detail.put("tasks", allTasks.stream().map(task -> {
            Map<String, Object> taskMap = new HashMap<>();
            taskMap.put("id", task.getId());
            taskMap.put("title", task.getTitle());
            taskMap.put("description", task.getDescription());
            taskMap.put("priority", task.getPriority());
            taskMap.put("status", task.getStatus());
            taskMap.put("progress", task.getProgress()); // 添加进度字段
            taskMap.put("startDate", task.getStartDate());
            taskMap.put("dueDate", task.getDueDate());
            taskMap.put("completedDate", task.getCompletedDate());
            taskMap.put("assigneeId", task.getAssigneeId()); // 添加负责人ID

            // 负责人信息
            if (task.getAssigneeId() != null) {
                User assignee = userService.getById(task.getAssigneeId());
                if (assignee != null) {
                    taskMap.put("assigneeName", assignee.getRealName());
                    taskMap.put("assigneeUsername", assignee.getUsername());
                }
            }

            return taskMap;
        }).collect(Collectors.toList()));

        // 团队成员
        LambdaQueryWrapper<TeamMember> memberWrapper = new LambdaQueryWrapper<>();
        memberWrapper.eq(TeamMember::getTeamId, project.getTeamId());
        memberWrapper.eq(TeamMember::getStatus, 1);
        List<TeamMember> members = teamMemberService.list(memberWrapper);

        detail.put("members", members.stream().map(member -> {
            Map<String, Object> memberMap = new HashMap<>();
            memberMap.put("id", member.getId());
            memberMap.put("role", member.getRole());
            memberMap.put("joinTime", member.getJoinTime());

            User user = userService.getById(member.getUserId());
            if (user != null) {
                memberMap.put("userId", user.getId());
                memberMap.put("username", user.getUsername());
                memberMap.put("realName", user.getRealName());
                memberMap.put("department", user.getDepartment());
            }

            return memberMap;
        }).collect(Collectors.toList()));

        // 经费统计
        LambdaQueryWrapper<FundingBudget> budgetWrapper = new LambdaQueryWrapper<>();
        budgetWrapper.eq(FundingBudget::getProjectId, id);
        List<FundingBudget> budgets = budgetService.list(budgetWrapper);

        BigDecimal totalBudget = budgets.stream()
                .map(FundingBudget::getAmount)
                .filter(a -> a != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        LambdaQueryWrapper<FundingExpense> expenseWrapper = new LambdaQueryWrapper<>();
        expenseWrapper.eq(FundingExpense::getProjectId, id);
        expenseWrapper.eq(FundingExpense::getStatus, 1); // 已通过的报销
        List<FundingExpense> expenses = expenseService.list(expenseWrapper);

        BigDecimal usedAmount = expenses.stream()
                .map(FundingExpense::getAmount)
                .filter(a -> a != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> fundingStats = new HashMap<>();
        fundingStats.put("totalFunding", project.getTotalFunding());
        fundingStats.put("budgetTotal", totalBudget);
        fundingStats.put("used", usedAmount);
        fundingStats.put("remaining", project.getTotalFunding().subtract(usedAmount));
        fundingStats.put("budgets", budgets);
        fundingStats.put("expenses", expenses.stream().map(exp -> {
            Map<String, Object> expMap = new HashMap<>();
            expMap.put("id", exp.getId());
            expMap.put("category", exp.getCategory());
            expMap.put("amount", exp.getAmount());
            expMap.put("description", exp.getDescription());
            expMap.put("status", exp.getStatus());
            expMap.put("applyTime", exp.getApplyTime());

            User applicant = userService.getById(exp.getApplicantId());
            if (applicant != null) {
                expMap.put("applicantName", applicant.getRealName());
            }

            return expMap;
        }).collect(Collectors.toList()));

        detail.put("fundingStats", fundingStats);

        return Result.success(detail);
    }

    @GetMapping("/page")
    public Result<Page<ProjectVO>> page(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String stage) {

        Page<Project> page = new Page<>(current, size);
        LambdaQueryWrapper<Project> wrapper = new LambdaQueryWrapper<>();

        if (name != null && !name.isEmpty()) {
            wrapper.like(Project::getName, name);
        }
        if (stage != null && !stage.isEmpty()) {
            wrapper.eq(Project::getStage, stage);
        }

        wrapper.orderByDesc(Project::getCreateTime);
        Page<Project> result = projectService.page(page, wrapper);

        Page<ProjectVO> voPage = new Page<>(result.getCurrent(), result.getSize(), result.getTotal());
        List<ProjectVO> voList = result.getRecords().stream().map(project -> {
            ProjectVO vo = new ProjectVO();
            BeanUtils.copyProperties(project, vo);
            return vo;
        }).collect(Collectors.toList());
        voPage.setRecords(voList);

        return Result.success(voPage);
    }

    @PostMapping
    @PreAuthorize("hasRole('admin') or hasRole('leader')")
    public Result<Void> create(@Valid @RequestBody ProjectDTO projectDTO) {
        // 获取当前登录用户
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userService.getByUsername(username);
        if (currentUser == null) {
            return Result.error("用户不存在");
        }

        // 1. 先创建团队
        Team team = new Team();
        team.setName(projectDTO.getName() + "团队");
        team.setDescription(projectDTO.getDescription());
        team.setLeaderId(currentUser.getId());
        team.setMemberCount(1);
        team.setStatus(1);
        teamService.save(team);

        // 2. 创建项目并关联团队
        Project project = new Project();
        BeanUtils.copyProperties(projectDTO, project);
        project.setTeamId(team.getId()); // 关联团队
        project.setStatus(0);
        project.setProgress(0);
        project.setLeaderId(currentUser.getId());
        if (project.getStage() == null) {
            project.setStage("立项");
        }

        projectService.save(project);

        // 3. 将项目负责人添加为团队leader
        try {
            teamMemberService.addMember(team.getId(), currentUser.getId(), "leader", "invite");
        } catch (Exception e) {
            // 如果添加失败，记录日志但不影响项目创建
            System.err.println("添加团队负责人失败: " + e.getMessage());
        }

        return Result.success();
    }

    @PutMapping
    @PreAuthorize("hasRole('admin') or hasRole('leader')")
    public Result<Void> update(@Valid @RequestBody ProjectDTO projectDTO) {
        Project project = new Project();
        BeanUtils.copyProperties(projectDTO, project);
        projectService.updateById(project);
        return Result.success();
    }

    @PutMapping("/progress/{id}")
    @PreAuthorize("hasRole('admin') or hasRole('leader')")
    public Result<Void> updateProgress(@PathVariable Long id, @RequestParam Integer progress) {
        Project project = projectService.getById(id);
        if (project == null) {
            return Result.error("项目不存在");
        }
        project.setProgress(progress);
        projectService.updateById(project);
        return Result.success();
    }

    /**
     * 根据任务完成情况自动计算项目进度
     */
    @PutMapping("/auto-progress/{id}")
    @PreAuthorize("hasRole('admin') or hasRole('leader') or hasRole('core')")
    public Result<Integer> autoCalculateProgress(@PathVariable Long id) {
        Project project = projectService.getById(id);
        if (project == null) {
            return Result.error("项目不存在");
        }

        // 获取所有任务
        LambdaQueryWrapper<ProjectTask> taskWrapper = new LambdaQueryWrapper<>();
        taskWrapper.eq(ProjectTask::getProjectId, id);
        List<ProjectTask> tasks = taskService.list(taskWrapper);

        if (tasks.isEmpty()) {
            return Result.success(0);
        }

        // 计算完成率
        long completedTasks = tasks.stream().filter(t -> t.getStatus() == 2).count();
        int progress = (int) Math.round((double) completedTasks / tasks.size() * 100);

        // 更新项目进度
        project.setProgress(progress);

        // 根据进度自动更新阶段
        if (progress == 100 && !"结题".equals(project.getStage())) {
            project.setStage("结题");
        } else if (progress > 0 && "立项".equals(project.getStage())) {
            project.setStage("实施中");
        }

        projectService.updateById(project);

        return Result.success(progress);
    }

    @PutMapping("/stage/{id}")
    @PreAuthorize("hasRole('admin') or hasRole('leader')")
    public Result<Void> updateStage(@PathVariable Long id, @RequestParam String stage) {
        Project project = projectService.getById(id);
        if (project == null) {
            return Result.error("项目不存在");
        }
        project.setStage(stage);
        projectService.updateById(project);
        return Result.success();
    }

    @PutMapping("/audit/{id}")
    @PreAuthorize("hasRole('admin')")
    public Result<Void> audit(@PathVariable Long id, @RequestParam Integer status) {
        Project project = projectService.getById(id);
        if (project == null) {
            return Result.error("项目不存在");
        }
        project.setStatus(status);
        projectService.updateById(project);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('admin')")
    public Result<Void> delete(@PathVariable Long id) {
        projectService.removeById(id);
        return Result.success();
    }

    @PutMapping("/approve/{id}")
    @PreAuthorize("hasRole('admin')")
    public Result<Void> approveProject(@PathVariable Long id, @RequestParam Boolean approved) {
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
}

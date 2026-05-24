package com.research.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.research.common.Result;
import com.research.entity.*;
import com.research.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 个人工作台Controller
 */
@RestController
@RequestMapping("/workspace")
public class WorkspaceController {

    @Autowired
    private ProjectService projectService;

    @Autowired
    private TeamMemberService teamMemberService;

    @Autowired
    private UserService userService;

    @Autowired
    private ProjectTaskService taskService;

    @Autowired
    private FundingExpenseService expenseService;

    /**
     * 获取我的项目列表
     */
    @GetMapping("/my-projects")
    public Result<List<Map<String, Object>>> getMyProjects() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userService.getByUsername(username);

        if (currentUser == null) {
            return Result.error("用户不存在");
        }

        // 查找用户参与的所有团队
        LambdaQueryWrapper<TeamMember> memberWrapper = new LambdaQueryWrapper<>();
        memberWrapper.eq(TeamMember::getUserId, currentUser.getId());
        memberWrapper.eq(TeamMember::getStatus, 1);
        List<TeamMember> members = teamMemberService.list(memberWrapper);

        List<Map<String, Object>> projects = new ArrayList<>();
        for (TeamMember member : members) {
            // 查找团队对应的项目
            LambdaQueryWrapper<Project> projectWrapper = new LambdaQueryWrapper<>();
            projectWrapper.eq(Project::getTeamId, member.getTeamId());
            List<Project> projectList = projectService.list(projectWrapper);

            for (Project project : projectList) {
                Map<String, Object> projectMap = new HashMap<>();
                projectMap.put("id", project.getId());
                projectMap.put("name", project.getName());
                projectMap.put("progress", project.getProgress());
                projectMap.put("status", project.getStatus());
                projectMap.put("role", member.getRole());
                projects.add(projectMap);
            }
        }

        return Result.success(projects);
    }

    /**
     * 获取我的任务列表
     */
    @GetMapping("/my-tasks")
    public Result<List<Map<String, Object>>> getMyTasks(
            @RequestParam(required = false) Integer status) {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userService.getByUsername(username);

        if (currentUser == null) {
            return Result.error("用户不存在");
        }

        LambdaQueryWrapper<ProjectTask> taskWrapper = new LambdaQueryWrapper<>();
        taskWrapper.eq(ProjectTask::getAssigneeId, currentUser.getId());

        if (status != null) {
            taskWrapper.eq(ProjectTask::getStatus, status);
        }

        taskWrapper.orderByDesc(ProjectTask::getCreateTime);
        List<ProjectTask> tasks = taskService.list(taskWrapper);

        List<Map<String, Object>> result = tasks.stream().map(task -> {
            Map<String, Object> taskMap = new HashMap<>();
            taskMap.put("id", task.getId());
            taskMap.put("title", task.getTitle());
            taskMap.put("description", task.getDescription());
            taskMap.put("priority", task.getPriority());
            taskMap.put("status", task.getStatus());
            taskMap.put("progress", task.getProgress());
            taskMap.put("startDate", task.getStartDate());
            taskMap.put("dueDate", task.getDueDate());

            // 获取项目名称
            Project project = projectService.getById(task.getProjectId());
            if (project != null) {
                taskMap.put("projectName", project.getName());
                taskMap.put("projectId", project.getId());
            }

            return taskMap;
        }).collect(Collectors.toList());

        return Result.success(result);
    }

    /**
     * 获取我的经费统计
     */
    @GetMapping("/my-expense-stats")
    public Result<Map<String, Object>> getMyExpenseStats() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userService.getByUsername(username);

        if (currentUser == null) {
            return Result.error("用户不存在");
        }

        LambdaQueryWrapper<FundingExpense> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FundingExpense::getApplicantId, currentUser.getId());
        List<FundingExpense> expenses = expenseService.list(wrapper);

        Map<String, Object> stats = new HashMap<>();
        stats.put("applyCount", expenses.size());
        stats.put("approvedCount", expenses.stream().filter(e -> e.getStatus() == 1).count());

        BigDecimal totalAmount = expenses.stream()
                .filter(e -> e.getStatus() == 1)
                .map(FundingExpense::getAmount)
                .filter(a -> a != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        stats.put("totalAmount", totalAmount);

        return Result.success(stats);
    }

    /**
     * 获取我的最近活动
     */
    @GetMapping("/my-activities")
    public Result<List<Map<String, Object>>> getMyActivities() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userService.getByUsername(username);

        if (currentUser == null) {
            return Result.error("用户不存在");
        }

        List<Map<String, Object>> activities = new ArrayList<>();

        // 获取最近完成的任务
        LambdaQueryWrapper<ProjectTask> taskWrapper = new LambdaQueryWrapper<>();
        taskWrapper.eq(ProjectTask::getAssigneeId, currentUser.getId());
        taskWrapper.eq(ProjectTask::getStatus, 2);
        taskWrapper.orderByDesc(ProjectTask::getCompletedDate);
        taskWrapper.last("LIMIT 5");
        List<ProjectTask> completedTasks = taskService.list(taskWrapper);

        for (ProjectTask task : completedTasks) {
            Map<String, Object> activity = new HashMap<>();
            activity.put("id", "task_" + task.getId());
            activity.put("type", "task_completed");
            activity.put("description", "完成任务：" + task.getTitle());
            activity.put("time", task.getCompletedDate() != null ? task.getCompletedDate().toString() : "");
            activities.add(activity);
        }

        // 获取最近的经费申请
        LambdaQueryWrapper<FundingExpense> expenseWrapper = new LambdaQueryWrapper<>();
        expenseWrapper.eq(FundingExpense::getApplicantId, currentUser.getId());
        expenseWrapper.orderByDesc(FundingExpense::getApplyTime);
        expenseWrapper.last("LIMIT 5");
        List<FundingExpense> recentExpenses = expenseService.list(expenseWrapper);

        for (FundingExpense expense : recentExpenses) {
            Map<String, Object> activity = new HashMap<>();
            activity.put("id", "expense_" + expense.getId());
            activity.put("type", "expense_apply");
            activity.put("description", "提交经费申请：¥" + expense.getAmount());
            activity.put("time", expense.getApplyTime() != null ? expense.getApplyTime().toString() : "");
            activities.add(activity);
        }

        // 按时间排序
        activities.sort((a, b) -> {
            String timeA = (String) a.get("time");
            String timeB = (String) b.get("time");
            return timeB.compareTo(timeA);
        });

        // 只返回最近10条
        return Result.success(activities.stream().limit(10).collect(Collectors.toList()));
    }

    /**
     * 获取我的经费申请列表
     */
    @GetMapping("/my-expenses")
    public Result<List<Map<String, Object>>> getMyExpenses() {
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userService.getByUsername(username);

        if (currentUser == null) {
            return Result.error("用户不存在");
        }

        LambdaQueryWrapper<FundingExpense> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FundingExpense::getApplicantId, currentUser.getId());
        wrapper.orderByDesc(FundingExpense::getApplyTime);
        List<FundingExpense> expenses = expenseService.list(wrapper);

        List<Map<String, Object>> result = expenses.stream().map(expense -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", expense.getId());
            map.put("projectId", expense.getProjectId());
            map.put("category", expense.getCategory());
            map.put("amount", expense.getAmount());
            map.put("status", expense.getStatus());
            map.put("applyTime", expense.getApplyTime());
            map.put("description", expense.getDescription());

            // 获取项目名称
            Project project = projectService.getById(expense.getProjectId());
            if (project != null) {
                map.put("projectName", project.getName());
            }

            return map;
        }).collect(Collectors.toList());

        return Result.success(result);
    }
}

package com.research.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.research.common.Result;
import com.research.dto.ProjectTaskDTO;
import com.research.entity.Project;
import com.research.entity.ProjectTask;
import com.research.entity.User;
import com.research.service.ProjectService;
import com.research.service.ProjectTaskService;
import com.research.service.UserService;
import com.research.vo.ProjectTaskVO;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/project/task")
public class ProjectTaskController {

    @Autowired
    private ProjectTaskService taskService;

    @Autowired
    private UserService userService;

    @Autowired
    private ProjectService projectService;

    @GetMapping("/list/{projectId}")
    public Result<Map<String, Object>> listByProject(@PathVariable Long projectId) {
        LambdaQueryWrapper<ProjectTask> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProjectTask::getProjectId, projectId);
        wrapper.orderByAsc(ProjectTask::getPriority).orderByDesc(ProjectTask::getCreateTime);
        List<ProjectTask> tasks = taskService.list(wrapper);

        // 转换为VO并添加负责人信息
        List<Map<String, Object>> taskList = tasks.stream().map(task -> {
            Map<String, Object> taskMap = new HashMap<>();
            taskMap.put("id", task.getId());
            taskMap.put("projectId", task.getProjectId());
            taskMap.put("title", task.getTitle());
            taskMap.put("description", task.getDescription());
            taskMap.put("priority", task.getPriority());
            taskMap.put("status", task.getStatus());
            taskMap.put("startDate", task.getStartDate());
            taskMap.put("dueDate", task.getDueDate());
            taskMap.put("completedDate", task.getCompletedDate());
            taskMap.put("createTime", task.getCreateTime());
            taskMap.put("progress", task.getProgress());

            // 负责人信息
            if (task.getAssigneeId() != null) {
                taskMap.put("assigneeId", task.getAssigneeId()); // 添加负责人ID
                User assignee = userService.getById(task.getAssigneeId());
                if (assignee != null) {
                    taskMap.put("assigneeName", assignee.getRealName());
                    taskMap.put("assigneeUsername", assignee.getUsername());
                }
            }

            return taskMap;
        }).collect(Collectors.toList());

        // 任务统计
        Map<String, Object> statistics = new HashMap<>();
        statistics.put("total", tasks.size());
        statistics.put("notStarted", tasks.stream().filter(t -> t.getStatus() == 0).count());
        statistics.put("inProgress", tasks.stream().filter(t -> t.getStatus() == 1).count());
        statistics.put("completed", tasks.stream().filter(t -> t.getStatus() == 2).count());
        statistics.put("overdue",
                tasks.stream().filter(
                        t -> t.getStatus() != 2 && t.getDueDate() != null && t.getDueDate().isBefore(LocalDate.now()))
                        .count());

        Map<String, Object> result = new HashMap<>();
        result.put("tasks", taskList);
        result.put("statistics", statistics);

        return Result.success(result);
    }

    @PostMapping
    @PreAuthorize("hasRole('admin') or hasRole('leader') or hasRole('core')")
    public Result<Void> create(@RequestBody ProjectTaskDTO taskDTO) {
        ProjectTask task = new ProjectTask();
        BeanUtils.copyProperties(taskDTO, task);
        task.setStatus(0); // 0-未开始
        task.setProgress(0); // 初始化进度为0

        // 如果没有指定负责人，默认设置为当前用户
        if (task.getAssigneeId() == null) {
            String username = SecurityContextHolder.getContext().getAuthentication().getName();
            User currentUser = userService.getByUsername(username);
            if (currentUser != null) {
                task.setAssigneeId(currentUser.getId());
            }
        }

        taskService.save(task);

        // 自动计算项目进度
        autoCalculateProjectProgress(task.getProjectId());

        return Result.success();
    }

    @PutMapping
    public Result<Void> update(@RequestBody ProjectTaskDTO taskDTO) {
        // 获取当前用户信息
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userService.getByUsername(username);

        // 获取原任务
        ProjectTask existingTask = taskService.getById(taskDTO.getId());
        if (existingTask == null) {
            return Result.error("任务不存在");
        }

        // 权限检查：任务负责人或admin/leader/core可以更新
        boolean isAssignee = existingTask.getAssigneeId() != null &&
                currentUser != null &&
                existingTask.getAssigneeId().equals(currentUser.getId());
        boolean isAdminOrLeader = currentUser != null &&
                (currentUser.getRole().equals("admin") || currentUser.getRole().equals("leader"));
        boolean isCore = currentUser != null && currentUser.getRole().equals("core");

        if (!isAssignee && !isAdminOrLeader && !isCore) {
            return Result.error("无权限操作此任务");
        }

        ProjectTask task = new ProjectTask();
        BeanUtils.copyProperties(taskDTO, task);
        taskService.updateById(task);
        return Result.success();
    }

    @PutMapping("/status/{id}")
    public Result<Void> updateStatus(@PathVariable Long id,
            @RequestParam Integer status,
            @RequestParam(required = false) Integer progress) {
        ProjectTask task = taskService.getById(id);
        if (task == null) {
            return Result.error("任务不存在");
        }

        // 获取当前用户信息
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userService.getByUsername(username);

        // 权限检查：任务负责人或admin/leader/core/user可以更新
        boolean isAssignee = task.getAssigneeId() != null &&
                currentUser != null &&
                task.getAssigneeId().equals(currentUser.getId());
        boolean isAdminOrLeader = currentUser != null &&
                (currentUser.getRole().equals("admin") || currentUser.getRole().equals("leader"));
        boolean isCoreOrMember = currentUser != null &&
                (currentUser.getRole().equals("core") || currentUser.getRole().equals("member") || currentUser.getRole().equals("user"));

        if (!isAssignee && !isAdminOrLeader && !isCoreOrMember) {
            return Result.error("无权限操作此任务");
        }

        Integer oldStatus = task.getStatus();
        task.setStatus(status);

        // 更新进度
        if (progress != null) {
            task.setProgress(progress);
        }

        // 如果完成任务，记录完成时间
        if (status == 2 && oldStatus != 2) {
            task.setCompletedDate(LocalDate.now());
            if (task.getProgress() == null) {
                task.setProgress(100);
            }
        } else if (status != 2) {
            task.setCompletedDate(null);
        }

        taskService.updateById(task);

        // 自动计算项目进度（谨慎处理，避免空指针）
        try {
            if (task.getProjectId() != null) {
                autoCalculateProjectProgress(task.getProjectId());
            }
        } catch (Exception e) {
            // 忽略计算错误，不影响主流程
            System.err.println("计算项目进度失败: " + e.getMessage());
        }


        return Result.success();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('admin') or hasRole('leader')")
    public Result<Void> delete(@PathVariable Long id) {
        ProjectTask task = taskService.getById(id);
        Long projectId = task != null ? task.getProjectId() : null;

        taskService.removeById(id);

        // 自动计算项目进度
        if (projectId != null) {
            autoCalculateProjectProgress(projectId);
        }

        return Result.success();
    }

    /**
     * 自动计算项目进度
     */
    private void autoCalculateProjectProgress(Long projectId) {
        if (projectId == null)
            return;

        Project project = projectService.getById(projectId);
        if (project == null)
            return;

        // 获取所有任务
        LambdaQueryWrapper<ProjectTask> taskWrapper = new LambdaQueryWrapper<>();
        taskWrapper.eq(ProjectTask::getProjectId, projectId);
        List<ProjectTask> tasks = taskService.list(taskWrapper);

        if (tasks.isEmpty()) {
            return;
        }

        // 计算所有任务的平均进度
        int totalProgress = tasks.stream()
                .mapToInt(t -> t.getProgress() != null ? t.getProgress() : 0)
                .sum();
        int progress = totalProgress / tasks.size();

        // 更新项目进度
        project.setProgress(progress);

        // 根据进度自动更新阶段
        if (progress == 100 && !"结题".equals(project.getStage())) {
            project.setStage("结题");
        } else if (progress > 0 && "立项".equals(project.getStage())) {
            project.setStage("实施中");
        }

        projectService.updateById(project);
    }
}

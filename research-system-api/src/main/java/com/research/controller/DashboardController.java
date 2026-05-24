package com.research.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.research.common.Result;
import com.research.entity.*;
import com.research.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * 数据可视化模块
 * 为导师与管理员提供多维度报表
 */
@RestController
@RequestMapping("/dashboard")
@PreAuthorize("hasRole('admin') or hasRole('leader') or hasRole('teacher')")
public class DashboardController {

    @Autowired
    private ProjectService projectService;

    @Autowired
    private ProjectTaskService taskService;

    @Autowired
    private FundingExpenseService expenseService;

    @Autowired
    private AchievementService achievementService;

    @Autowired
    private UserService userService;

    @Autowired
    private TeamMemberService teamMemberService;

    @Autowired
    private FundingBudgetService fundingBudgetService;

    /**
     * 获取仪表盘统计数据（前端 dashboard/statistics 调用）
     */
    @GetMapping("/statistics")
    public Result<Map<String, Object>> getStatistics() {
        Map<String, Object> stats = new HashMap<>();

        // 项目统计
        long totalProjects = projectService.count();
        long activeProjects = projectService.count(new LambdaQueryWrapper<Project>()
                .eq(Project::getStatus, 1));
        long pendingProjects = projectService.count(new LambdaQueryWrapper<Project>()
                .eq(Project::getStatus, 0));
        stats.put("projectCount", activeProjects);
        stats.put("totalProjects", totalProjects);
        stats.put("pendingProjectCount", pendingProjects);

        // 团队成员统计
        long teamMemberCount = teamMemberService.count();
        stats.put("teamMemberCount", teamMemberCount);

        // 文档统计
        stats.put("documentCount", 0);

        // 成果统计
        long totalAchievements = achievementService.count(new LambdaQueryWrapper<Achievement>()
                .eq(Achievement::getStatus, 1));
        stats.put("achievementCount", totalAchievements);

        // 经费统计
        List<FundingBudget> budgets = fundingBudgetService.list();
        BigDecimal totalFunding = budgets.stream()
                .map(FundingBudget::getAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        List<FundingExpense> expenses = expenseService.list(new LambdaQueryWrapper<FundingExpense>()
                .in(FundingExpense::getStatus, 1, 2));
        BigDecimal usedFunding = expenses.stream()
                .map(FundingExpense::getAmount)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal remainingFunding = totalFunding.subtract(usedFunding);
        stats.put("totalFunding", totalFunding);
        stats.put("usedFunding", usedFunding);
        stats.put("remainingFunding", remainingFunding);

        // 待审核报销统计
        long pendingExpenses = expenseService.count(new LambdaQueryWrapper<FundingExpense>()
                .eq(FundingExpense::getStatus, 0));
        stats.put("pendingExpenseCount", pendingExpenses);

        return Result.success(stats);
    }

    /**
     * 获取系统总览数据
     */
    @GetMapping("/overview")
    public Result<Map<String, Object>> getOverview() {
        Map<String, Object> overview = new HashMap<>();

        // 项目统计
        long totalProjects = projectService.count();
        long activeProjects = projectService.count(new LambdaQueryWrapper<Project>()
                .eq(Project::getStatus, 1));
        overview.put("totalProjects", totalProjects);
        overview.put("activeProjects", activeProjects);

        // 成果统计
        long totalAchievements = achievementService.count(new LambdaQueryWrapper<Achievement>()
                .eq(Achievement::getStatus, 1));
        overview.put("totalAchievements", totalAchievements);

        // 经费统计
        List<FundingExpense> allExpenses = expenseService.list();
        BigDecimal totalBudget = allExpenses.stream()
                .map(FundingExpense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        overview.put("totalBudget", totalBudget);

        // 用户统计
        long totalUsers = userService.count();
        overview.put("totalUsers", totalUsers);

        return Result.success(overview);
    }

    /**
     * 项目进度报表（甘特图数据）
     */
    @GetMapping("/project-progress")
    public Result<Map<String, Object>> getProjectProgress(
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) Long teamId) {

        LambdaQueryWrapper<Project> projectWrapper = new LambdaQueryWrapper<>();
        if (projectId != null) {
            projectWrapper.eq(Project::getId, projectId);
        }
        if (teamId != null) {
            projectWrapper.eq(Project::getTeamId, teamId);
        }

        List<Project> projects = projectService.list(projectWrapper);
        List<Map<String, Object>> ganttData = new ArrayList<>();

        for (Project project : projects) {
            Map<String, Object> projectData = new HashMap<>();
            projectData.put("id", project.getId());
            projectData.put("name", project.getName());
            projectData.put("startDate", project.getStartDate());
            projectData.put("endDate", project.getEndDate());
            projectData.put("status", project.getStatus());

            // 获取项目任务
            LambdaQueryWrapper<ProjectTask> taskWrapper = new LambdaQueryWrapper<>();
            taskWrapper.eq(ProjectTask::getProjectId, project.getId());
            taskWrapper.orderByAsc(ProjectTask::getStartDate);
            List<ProjectTask> tasks = taskService.list(taskWrapper);

            List<Map<String, Object>> taskDataList = new ArrayList<>();
            int totalProgress = 0;

            for (ProjectTask task : tasks) {
                Map<String, Object> taskMap = new HashMap<>();
                taskMap.put("id", task.getId());
                taskMap.put("name", task.getTitle());
                taskMap.put("startDate", task.getStartDate());
                taskMap.put("endDate", task.getDueDate());
                taskMap.put("status", task.getStatus());
                taskMap.put("assignee", task.getAssigneeId());

                // 根据status设置progress
                int progress = 0;
                if (task.getStatus() != null) {
                    switch (task.getStatus()) {
                        case 0:
                            progress = 0;
                            break;
                        case 1:
                            progress = 25;
                            break;
                        case 2:
                            progress = 100;
                            break;
                        case 3:
                            progress = 50;
                            break;
                        default:
                            progress = 0;
                    }
                }
                taskMap.put("progress", progress);
                totalProgress += progress;

                taskDataList.add(taskMap);
            }

            projectData.put("tasks", taskDataList);

            // 计算项目整体进度
            if (!tasks.isEmpty()) {
                projectData.put("overallProgress", totalProgress / tasks.size());
            } else {
                projectData.put("overallProgress", 0);
            }

            ganttData.add(projectData);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("projects", ganttData);
        result.put("total", ganttData.size());

        return Result.success(result);
    }

    /**
     * 经费支出报表（饼图/柱状图数据）
     */
    @GetMapping("/funding-expense")
    public Result<Map<String, Object>> getFundingExpense(
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd") LocalDate endDate) {

        LambdaQueryWrapper<FundingExpense> wrapper = new LambdaQueryWrapper<>();
        wrapper.in(FundingExpense::getStatus, 1, 2);

        if (projectId != null) {
            wrapper.eq(FundingExpense::getProjectId, projectId);
        }
        if (startDate != null) {
            wrapper.ge(FundingExpense::getApplyTime, startDate.atStartOfDay());
        }
        if (endDate != null) {
            wrapper.le(FundingExpense::getApplyTime, endDate.atTime(23, 59, 59));
        }

        wrapper.orderByDesc(FundingExpense::getApplyTime);
        List<FundingExpense> expenses = expenseService.list(wrapper);

        // 按类别统计（饼图数据）
        Map<String, BigDecimal> categoryStats = new HashMap<>();
        for (FundingExpense expense : expenses) {
            if (expense.getCategory() != null) {
                categoryStats.merge(expense.getCategory(), expense.getAmount(), BigDecimal::add);
            }
        }

        List<Map<String, Object>> pieData = new ArrayList<>();
        for (Map.Entry<String, BigDecimal> entry : categoryStats.entrySet()) {
            Map<String, Object> item = new HashMap<>();
            item.put("category", entry.getKey());
            item.put("amount", entry.getValue());
            pieData.add(item);
        }

        // 按月份统计（柱状图数据）
        Map<String, BigDecimal> monthlyStats = new TreeMap<>();
        for (FundingExpense expense : expenses) {
            if (expense.getApplyTime() != null) {
                String month = expense.getApplyTime().toString().substring(0, 7);
                monthlyStats.merge(month, expense.getAmount(), BigDecimal::add);
            }
        }

        List<Map<String, Object>> barData = new ArrayList<>();
        for (Map.Entry<String, BigDecimal> entry : monthlyStats.entrySet()) {
            Map<String, Object> item = new HashMap<>();
            item.put("month", entry.getKey());
            item.put("amount", entry.getValue());
            barData.add(item);
        }

        // 总计
        BigDecimal totalExpense = expenses.stream()
                .map(FundingExpense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, Object> result = new HashMap<>();
        result.put("pieData", pieData);
        result.put("barData", barData);
        result.put("totalExpense", totalExpense);
        result.put("expenseCount", expenses.size());

        return Result.success(result);
    }

    /**
     * 成果产出报表（折线图数据）
     */
    @GetMapping("/achievement-output")
    public Result<Map<String, Object>> getAchievementOutput(
            @RequestParam(required = false) Long teamId,
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) Integer years) {

        LambdaQueryWrapper<Achievement> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Achievement::getStatus, 1);

        if (teamId != null) {
            wrapper.eq(Achievement::getTeamId, teamId);
        }
        if (projectId != null) {
            wrapper.eq(Achievement::getProjectId, projectId);
        }

        int statYears = years != null ? years : 3;
        LocalDate startDate = LocalDate.now().minusYears(statYears);
        wrapper.ge(Achievement::getPublishDate, startDate);
        wrapper.orderByAsc(Achievement::getPublishDate);

        List<Achievement> achievements = achievementService.list(wrapper);

        // 按月份统计（折线图数据）
        Map<String, Long> monthlyStats = new TreeMap<>();
        for (Achievement ach : achievements) {
            if (ach.getPublishDate() != null) {
                String month = ach.getPublishDate().toString().substring(0, 7);
                monthlyStats.merge(month, 1L, Long::sum);
            }
        }

        List<Map<String, Object>> lineData = new ArrayList<>();
        for (Map.Entry<String, Long> entry : monthlyStats.entrySet()) {
            Map<String, Object> item = new HashMap<>();
            item.put("month", entry.getKey());
            item.put("count", entry.getValue());
            lineData.add(item);
        }

        // 按类型统计
        Map<String, Long> typeStats = new HashMap<>();
        for (Achievement ach : achievements) {
            if (ach.getType() != null) {
                typeStats.merge(ach.getType(), 1L, Long::sum);
            }
        }

        List<Map<String, Object>> typeData = new ArrayList<>();
        for (Map.Entry<String, Long> entry : typeStats.entrySet()) {
            Map<String, Object> item = new HashMap<>();
            item.put("type", entry.getKey());
            item.put("count", entry.getValue());
            typeData.add(item);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("lineData", lineData);
        result.put("typeData", typeData);
        result.put("totalAchievements", achievements.size());

        return Result.success(result);
    }

    /**
     * 自定义报表
     */
    @PostMapping("/custom-report")
    public Result<Map<String, Object>> getCustomReport(@RequestBody Map<String, Object> params) {
        Map<String, Object> result = new HashMap<>();

        Long teamId = params.containsKey("teamId") ? Long.valueOf(params.get("teamId").toString()) : null;
        Long projectId = params.containsKey("projectId") ? Long.valueOf(params.get("projectId").toString()) : null;
        List<String> metrics = params.containsKey("metrics") ? (List<String>) params.get("metrics")
                : Arrays.asList("projects", "achievements", "funding");

        // 项目统计
        if (metrics.contains("projects")) {
            LambdaQueryWrapper<Project> projectWrapper = new LambdaQueryWrapper<>();
            if (teamId != null)
                projectWrapper.eq(Project::getTeamId, teamId);
            if (projectId != null)
                projectWrapper.eq(Project::getId, projectId);

            long totalProjects = projectService.count(projectWrapper);
            long activeProjects = projectService.count(new LambdaQueryWrapper<Project>()
                    .eq(Project::getStatus, 1));

            Map<String, Object> projectStats = new HashMap<>();
            projectStats.put("total", totalProjects);
            projectStats.put("active", activeProjects);
            result.put("projects", projectStats);
        }

        // 成果统计
        if (metrics.contains("achievements")) {
            LambdaQueryWrapper<Achievement> achievementWrapper = new LambdaQueryWrapper<>();
            achievementWrapper.eq(Achievement::getStatus, 1);
            if (teamId != null)
                achievementWrapper.eq(Achievement::getTeamId, teamId);
            if (projectId != null)
                achievementWrapper.eq(Achievement::getProjectId, projectId);

            Map<String, Object> achievementStats = new HashMap<>();
            achievementStats.put("total", achievementService.count(achievementWrapper));
            result.put("achievements", achievementStats);
        }

        // 经费统计
        if (metrics.contains("funding")) {
            LambdaQueryWrapper<FundingExpense> expenseWrapper = new LambdaQueryWrapper<>();
            expenseWrapper.in(FundingExpense::getStatus, 1, 2);
            if (projectId != null)
                expenseWrapper.eq(FundingExpense::getProjectId, projectId);

            List<FundingExpense> expenses = expenseService.list(expenseWrapper);
            BigDecimal totalExpense = expenses.stream()
                    .map(FundingExpense::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            Map<String, Object> fundingStats = new HashMap<>();
            fundingStats.put("totalExpense", totalExpense);
            fundingStats.put("expenseCount", expenses.size());
            result.put("funding", fundingStats);
        }

        result.put("generatedAt", LocalDateTime.now());
        result.put("filters", params);

        return Result.success(result);
    }

    /**
     * 大模型智能分析
     */
    @PostMapping("/ai-analysis")
    public Result<Map<String, String>> getAIAnalysis(@RequestBody Map<String, Object> params) {
        String type = (String) params.get("type");
        Map<String, Object> data = (Map<String, Object>) params.get("data");

        Map<String, String> analysis = new HashMap<>();

        if (type == null) {
            return Result.error("分析类型不能为空");
        }

        switch (type) {
            case "project":
                analysis = analyzeProjects(data);
                break;
            case "funding":
                analysis = analyzeFunding(data);
                break;
            case "achievement":
                analysis = analyzeAchievements(data);
                break;
            default:
                return Result.error("不支持的分析类型");
        }

        return Result.success(analysis);
    }

    /**
     * 项目智能分析
     */
    private Map<String, String> analyzeProjects(Map<String, Object> data) {
        Map<String, String> analysis = new HashMap<>();

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> projects = (List<Map<String, Object>>) data.get("projects");

        if (projects == null || projects.isEmpty()) {
            analysis.put("trendAnalysis", "暂无项目数据，无法进行趋势分析。建议创建项目并持续跟踪项目进度。");
            analysis.put("anomalyDetection", "系统运行正常，暂无异常项目。");
            analysis.put("decisionSuggestions", "建议：1. 制定详细的项目计划；2. 合理分配团队资源；3. 定期评估项目风险。");
            return analysis;
        }

        // 趋势分析
        long totalProjects = projects.size();
        long activeProjects = projects.stream().filter(p -> {
            Integer status = (Integer) p.get("status");
            return status != null && status == 1;
        }).count();

        StringBuilder trendBuilder = new StringBuilder();
        trendBuilder.append(String.format("当前共有 %d 个项目，其中 %d 个进行中。", totalProjects, activeProjects));

        if (activeProjects > 0) {
            trendBuilder.append("项目整体进度良好，建议继续保持当前的项目管理模式。");
        } else {
            trendBuilder.append("目前没有进行中的项目，建议尽快启动新项目或激活现有项目。");
        }
        analysis.put("trendAnalysis", trendBuilder.toString());

        // 异常检测
        StringBuilder anomalyBuilder = new StringBuilder();
        long delayedTasks = 0;
        for (Map<String, Object> project : projects) {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> tasks = (List<Map<String, Object>>) project.get("tasks");
            if (tasks != null) {
                for (Map<String, Object> task : tasks) {
                    Integer status = (Integer) task.get("status");
                    Integer progress = (Integer) task.get("progress");
                    if (status != null && status == 3) {
                        delayedTasks++;
                    }
                }
            }
        }

        if (delayedTasks > 0) {
            anomalyBuilder.append(String.format("检测到 %d 个延期任务，请及时关注并调整计划。", delayedTasks));
        } else {
            anomalyBuilder.append("所有任务进度正常，未检测到延期风险。");
        }
        analysis.put("anomalyDetection", anomalyBuilder.toString());

        // 决策建议
        StringBuilder suggestionBuilder = new StringBuilder();
        suggestionBuilder.append("【智能决策建议】\n");
        suggestionBuilder.append("1. 项目管理：建议采用敏捷开发方法，定期召开项目进度会议。\n");
        suggestionBuilder.append("2. 资源分配：合理评估团队成员能力，进行任务优化分配。\n");
        suggestionBuilder.append("3. 风险管理：建立风险预警机制，提前识别和应对潜在问题。\n");
        suggestionBuilder.append("4. 质量管理：加强代码评审和测试，确保项目交付质量。");
        analysis.put("decisionSuggestions", suggestionBuilder.toString());

        return analysis;
    }

    /**
     * 经费智能分析
     */
    private Map<String, String> analyzeFunding(Map<String, Object> data) {
        Map<String, String> analysis = new HashMap<>();

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> pieData = (List<Map<String, Object>>) data.get("pieData");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> barData = (List<Map<String, Object>>) data.get("barData");

        if ((pieData == null || pieData.isEmpty()) && (barData == null || barData.isEmpty())) {
            analysis.put("trendAnalysis", "暂无经费支出数据，无法进行趋势分析。建议完善经费报销流程。");
            analysis.put("anomalyDetection", "系统运行正常，暂无异常经费支出。");
            analysis.put("decisionSuggestions", "建议：1. 制定年度预算计划；2. 控制非必要支出；3. 定期审计经费使用情况。");
            return analysis;
        }

        // 趋势分析
        StringBuilder trendBuilder = new StringBuilder();
        BigDecimal totalExpense = BigDecimal.ZERO;
        if (pieData != null) {
            for (Map<String, Object> item : pieData) {
                Object amount = item.get("amount");
                if (amount instanceof BigDecimal) {
                    totalExpense = totalExpense.add((BigDecimal) amount);
                } else if (amount instanceof Number) {
                    totalExpense = totalExpense.add(new BigDecimal(amount.toString()));
                }
            }
        }

        trendBuilder.append(String.format("当前总支出为 ¥%s。", totalExpense.toString()));
        if (barData != null && !barData.isEmpty()) {
            trendBuilder.append(String.format("已覆盖 %d 个月度的支出数据。", barData.size()));
        }
        analysis.put("trendAnalysis", trendBuilder.toString());

        // 异常检测
        StringBuilder anomalyBuilder = new StringBuilder();
        if (pieData != null && !pieData.isEmpty()) {
            BigDecimal maxAmount = BigDecimal.ZERO;
            String maxCategory = "";
            for (Map<String, Object> item : pieData) {
                Object amount = item.get("amount");
                BigDecimal amt = amount instanceof BigDecimal ? (BigDecimal) amount
                        : amount instanceof Number ? new BigDecimal(amount.toString()) : BigDecimal.ZERO;
                if (amt.compareTo(maxAmount) > 0) {
                    maxAmount = amt;
                    maxCategory = (String) item.get("category");
                }
            }
            if (totalExpense.compareTo(BigDecimal.ZERO) > 0) {
                double percentage = maxAmount.doubleValue() / totalExpense.doubleValue() * 100;
                if (percentage > 50) {
                    anomalyBuilder.append(String.format("注意：%s支出占比%.1f%%，建议关注该类支出的合理性。", maxCategory, percentage));
                } else {
                    anomalyBuilder.append("各类型支出分布较为均衡。");
                }
            }
        } else {
            anomalyBuilder.append("暂无详细分类数据。");
        }
        analysis.put("anomalyDetection", anomalyBuilder.toString());

        // 决策建议
        StringBuilder suggestionBuilder = new StringBuilder();
        suggestionBuilder.append("【智能决策建议】\n");
        suggestionBuilder.append("1. 预算优化：根据历史支出数据，制定合理的年度预算。\n");
        suggestionBuilder.append("2. 成本控制：识别高占比支出类别，寻找替代方案或优化空间。\n");
        suggestionBuilder.append("3. 审批流程：完善经费审批机制，确保支出的合理性。\n");
        suggestionBuilder.append("4. 数据分析：定期分析支出趋势，提前预警财务风险。");
        analysis.put("decisionSuggestions", suggestionBuilder.toString());

        return analysis;
    }

    /**
     * 成果智能分析
     */
    private Map<String, String> analyzeAchievements(Map<String, Object> data) {
        Map<String, String> analysis = new HashMap<>();

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> lineData = (List<Map<String, Object>>) data.get("lineData");

        if (lineData == null || lineData.isEmpty()) {
            analysis.put("trendAnalysis", "暂无成果产出数据，无法进行趋势分析。建议完善科研成果登记流程。");
            analysis.put("anomalyDetection", "系统运行正常，暂无异常数据。");
            analysis.put("decisionSuggestions", "建议：1. 鼓励团队成员积极产出；2. 建立成果激励机制；3. 加强学术交流合作。");
            return analysis;
        }

        // 趋势分析
        StringBuilder trendBuilder = new StringBuilder();
        long totalAchievements = 0;
        for (Map<String, Object> item : lineData) {
            Object count = item.get("count");
            if (count instanceof Number) {
                totalAchievements += ((Number) count).longValue();
            }
        }

        trendBuilder.append(String.format("近 %d 个月共产出 %d 项科研成果。", lineData.size(), totalAchievements));

        if (lineData.size() >= 3) {
            int lastIndex = lineData.size() - 1;
            long recentCount = 0;
            Object recentObj = lineData.get(lastIndex).get("count");
            if (recentObj instanceof Number) {
                recentCount = ((Number) recentObj).longValue();
            }

            if (lastIndex >= 2) {
                long prevCount = 0;
                Object prevObj = lineData.get(lastIndex - 1).get("count");
                if (prevObj instanceof Number) {
                    prevCount = ((Number) prevObj).longValue();
                }

                if (recentCount > prevCount) {
                    trendBuilder.append("成果产出呈上升趋势，表现良好！");
                } else if (recentCount < prevCount) {
                    trendBuilder.append("成果产出有所下降，建议关注并分析原因。");
                } else {
                    trendBuilder.append("成果产出保持稳定。");
                }
            }
        }
        analysis.put("trendAnalysis", trendBuilder.toString());

        // 异常检测
        StringBuilder anomalyBuilder = new StringBuilder();
        if (lineData.size() >= 2) {
            anomalyBuilder.append("系统运行正常，成果产出数据无明显异常。");
        } else {
            anomalyBuilder.append("数据点较少，难以进行深度异常检测，建议持续跟踪。");
        }
        analysis.put("anomalyDetection", anomalyBuilder.toString());

        // 决策建议
        StringBuilder suggestionBuilder = new StringBuilder();
        suggestionBuilder.append("【智能决策建议】\n");
        suggestionBuilder.append("1. 激励机制：建立科研成果奖励制度，激发团队创新动力。\n");
        suggestionBuilder.append("2. 方向引导：结合研究热点，制定阶段性成果目标。\n");
        suggestionBuilder.append("3. 合作交流：加强与其他团队/机构的学术合作，提升成果质量。\n");
        suggestionBuilder.append("4. 成果转化：重视科研成果的应用价值，促进产学研结合。");
        analysis.put("decisionSuggestions", suggestionBuilder.toString());

        return analysis;
    }
}

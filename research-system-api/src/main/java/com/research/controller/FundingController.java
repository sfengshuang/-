package com.research.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.research.common.Result;
import com.research.dto.FundingExpenseDTO;
import com.research.entity.*;
import com.research.mapper.FundingAuditLogMapper;
import com.research.service.FundingBudgetService;
import com.research.service.FundingExpenseService;
import com.research.service.ProjectService;
import com.research.service.UserService;
import com.research.vo.FundingExpenseVO;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/funding")
public class FundingController {

    @Autowired
    private FundingExpenseService expenseService;

    @Autowired
    private ProjectService projectService;

    @Autowired
    private UserService userService;

    @Autowired
    private FundingBudgetService budgetService;

    @Autowired
    private FundingAuditLogMapper auditLogMapper;

    @GetMapping("/expense/list")
    public Result<List<FundingExpenseVO>> listExpense(
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) Integer status) {
        LambdaQueryWrapper<FundingExpense> wrapper = new LambdaQueryWrapper<>();
        if (projectId != null) {
            wrapper.eq(FundingExpense::getProjectId, projectId);
        }
        if (status != null) {
            wrapper.eq(FundingExpense::getStatus, status);
        }
        wrapper.orderByDesc(FundingExpense::getApplyTime);
        List<FundingExpense> expenses = expenseService.list(wrapper);

        List<FundingExpenseVO> voList = expenses.stream().map(exp -> {
            FundingExpenseVO vo = new FundingExpenseVO();
            BeanUtils.copyProperties(exp, vo);

            // 填充申请人名称
            if (exp.getApplicantId() != null) {
                User applicant = userService.getById(exp.getApplicantId());
                if (applicant != null) {
                    vo.setApplicantName(applicant.getRealName());
                }
            }

            // 填充审核人名称
            if (exp.getReviewerId() != null) {
                User reviewer = userService.getById(exp.getReviewerId());
                if (reviewer != null) {
                    vo.setReviewerName(reviewer.getRealName());
                }
            }

            return vo;
        }).collect(Collectors.toList());

        return Result.success(voList);
    }

    @GetMapping("/statistics/{projectId}")
    public Result<Object> getStatistics(@PathVariable Long projectId) {
        Project project = projectService.getById(projectId);
        if (project == null) {
            return Result.error("项目不存在");
        }

        LambdaQueryWrapper<FundingExpense> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(FundingExpense::getProjectId, projectId);
        wrapper.eq(FundingExpense::getStatus, 1);
        List<FundingExpense> expenses = expenseService.list(wrapper);

        BigDecimal totalFunding = project.getTotalFunding() != null ? project.getTotalFunding() : BigDecimal.ZERO;
        BigDecimal usedFunding = expenses.stream()
                .map(FundingExpense::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal remainingFunding = totalFunding.subtract(usedFunding);

        return Result.success(java.util.Map.of(
                "totalFunding", totalFunding,
                "usedFunding", usedFunding,
                "remainingFunding", remainingFunding,
                "expenseCount", expenses.size()));
    }

    @PostMapping("/expense")
    public Result<Void> createExpense(@RequestBody FundingExpenseDTO dto) {
        FundingExpense expense = new FundingExpense();
        BeanUtils.copyProperties(dto, expense);
        expense.setStatus(0);
        expense.setApplyTime(LocalDateTime.now());

        // 设置申请人为当前登录用户
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userService.getByUsername(username);
        if (currentUser != null) {
            expense.setApplicantId(currentUser.getId());
        }

        expenseService.save(expense);
        return Result.success();
    }

    @PutMapping("/expense/audit/{id}")
    @PreAuthorize("hasRole('admin') or hasRole('leader')")
    public Result<Void> auditExpense(@PathVariable Long id,
            @RequestParam Integer status,
            @RequestParam(required = false) String comment) {
        FundingExpense expense = expenseService.getById(id);
        if (expense == null) {
            return Result.error("报销记录不存在");
        }

        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userService.getByUsername(username);

        // 记录审核日志
        FundingAuditLog log = new FundingAuditLog();
        log.setExpenseId(id);
        log.setAuditorId(currentUser.getId());
        log.setAction(status == 1 ? 1 : 2);
        log.setComment(comment);

        if (currentUser.getRole().equals("leader")) {
            // 主持人审核
            log.setAuditType("leader_review");
            expense.setReviewerId(currentUser.getId());
            expense.setReviewTime(LocalDateTime.now());
            expense.setReviewComment(comment);

            if (status == 1) {
                expense.setStatus(1); // 主持人已通过，待管理员复核
            } else {
                expense.setStatus(3); // 已拒绝
            }
        } else if (currentUser.getRole().equals("admin")) {
            // 管理员复核（可以直接审批，也可以复核主持人已审核的）
            log.setAuditType("admin_review");
            expense.setAdminReviewerId(currentUser.getId());
            expense.setAdminReviewTime(LocalDateTime.now());
            expense.setAdminReviewComment(comment);

            if (status == 1) {
                // 如果主持人还没审核，admin直接通过时补充主持人审核信息
                if (expense.getStatus() == 0) {
                    expense.setReviewerId(currentUser.getId());
                    expense.setReviewTime(LocalDateTime.now());
                    expense.setReviewComment("管理员直接审批");
                }
                expense.setStatus(2); // 管理员已复核通过
            } else {
                expense.setStatus(3); // 已拒绝
            }
        }

        auditLogMapper.insert(log);
        expenseService.updateById(expense);

        return Result.success();
    }

    /**
     * 撤销报销申请（仅申请人可撤销待审核的申请）
     */
    @DeleteMapping("/expense/{id}")
    public Result<Void> cancelExpense(@PathVariable Long id) {
        FundingExpense expense = expenseService.getById(id);
        if (expense == null) {
            return Result.error(404, "报销记录不存在");
        }

        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userService.getByUsername(username);

        // 只有申请人可以撤销
        if (!expense.getApplicantId().equals(currentUser.getId())) {
            return Result.error(403, "只有申请人可以撤销申请");
        }

        // 只能撤销待审核的申请
        if (expense.getStatus() != 0) {
            return Result.error("只能撤销待审核的申请");
        }

        expenseService.removeById(id);
        return Result.success();
    }

    /**
     * 上传发票图片
     */
    @PostMapping("/expense/upload-invoice")
    public Result<Map<String, Object>> uploadInvoice(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return Result.error("文件不能为空");
        }

        // 限制文件大小（10MB）
        long maxSize = 10 * 1024 * 1024;
        if (file.getSize() > maxSize) {
            return Result.error("文件大小不能超过10MB");
        }

        try {
            // 创建上传目录
            String uploadDir = System.getProperty("user.dir") + "/uploads/invoices/";
            File dir = new File(uploadDir);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            // 生成文件名
            String originalFilename = file.getOriginalFilename();
            String extension = "";
            if (originalFilename != null && originalFilename.contains(".")) {
                extension = originalFilename.substring(originalFilename.lastIndexOf("."));
            }
            String newFilename = System.currentTimeMillis() + extension;

            // 保存文件
            File dest = new File(uploadDir + newFilename);
            file.transferTo(dest);

            Map<String, Object> result = new HashMap<>();
            result.put("invoiceUrl", "/uploads/invoices/" + newFilename);
            result.put("fileName", originalFilename);
            result.put("fileSize", file.getSize());

            return Result.success(result);
        } catch (IOException e) {
            return Result.error("文件上传失败：" + e.getMessage());
        }
    }

    /**
     * 获取经费使用报表
     */
    @GetMapping("/report/{projectId}")
    public Result<Map<String, Object>> getFundingReport(@PathVariable Long projectId) {
        Project project = projectService.getById(projectId);
        if (project == null) {
            return Result.error("项目不存在");
        }

        Map<String, Object> report = new HashMap<>();

        // 1. 经费概览
        BigDecimal totalFunding = project.getTotalFunding() != null ? project.getTotalFunding() : BigDecimal.ZERO;

        // 已使用经费（管理员复核通过的）
        LambdaQueryWrapper<FundingExpense> usedWrapper = new LambdaQueryWrapper<>();
        usedWrapper.eq(FundingExpense::getProjectId, projectId);
        usedWrapper.eq(FundingExpense::getStatus, 2); // 管理员已复核
        List<FundingExpense> usedExpenses = expenseService.list(usedWrapper);
        BigDecimal usedFunding = usedExpenses.stream()
                .map(FundingExpense::getAmount)
                .filter(a -> a != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal remainingFunding = totalFunding.subtract(usedFunding);
        double usageRate = totalFunding.compareTo(BigDecimal.ZERO) > 0
                ? usedFunding.divide(totalFunding, 4, RoundingMode.HALF_UP).doubleValue() * 100
                : 0;

        Map<String, Object> overview = new HashMap<>();
        overview.put("totalFunding", totalFunding);
        overview.put("usedFunding", usedFunding);
        overview.put("remainingFunding", remainingFunding);
        overview.put("usageRate", Math.round(usageRate * 100) / 100.0);
        overview.put("expenseCount", usedExpenses.size());
        report.put("overview", overview);

        // 2. 按类别统计支出
        Map<String, BigDecimal> categoryStats = usedExpenses.stream()
                .collect(Collectors.groupingBy(
                        e -> e.getCategory() != null ? e.getCategory() : "其他",
                        Collectors.reducing(BigDecimal.ZERO, FundingExpense::getAmount, BigDecimal::add)));

        List<Map<String, Object>> categoryList = categoryStats.entrySet().stream().map(entry -> {
            Map<String, Object> item = new HashMap<>();
            item.put("category", entry.getKey());
            item.put("amount", entry.getValue());
            double percentage = usedFunding.compareTo(BigDecimal.ZERO) > 0
                    ? entry.getValue().divide(usedFunding, 4, RoundingMode.HALF_UP).doubleValue() * 100
                    : 0;
            item.put("percentage", Math.round(percentage * 100) / 100.0);
            return item;
        }).sorted((a, b) -> ((BigDecimal) b.get("amount")).compareTo((BigDecimal) a.get("amount")))
                .collect(Collectors.toList());

        report.put("categoryStats", categoryList);

        // 3. 预算执行情况
        LambdaQueryWrapper<FundingBudget> budgetWrapper = new LambdaQueryWrapper<>();
        budgetWrapper.eq(FundingBudget::getProjectId, projectId);
        List<FundingBudget> budgets = budgetService.list(budgetWrapper);

        List<Map<String, Object>> budgetExecution = budgets.stream().map(budget -> {
            Map<String, Object> item = new HashMap<>();
            item.put("category", budget.getCategory());
            item.put("budgetAmount", budget.getAmount());

            BigDecimal actualAmount = categoryStats.getOrDefault(budget.getCategory(), BigDecimal.ZERO);
            item.put("actualAmount", actualAmount);

            BigDecimal executionRate = budget.getAmount().compareTo(BigDecimal.ZERO) > 0
                    ? actualAmount.divide(budget.getAmount(), 4, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
            item.put("executionRate", Math.round(executionRate.doubleValue() * 100) / 100.0);

            BigDecimal remaining = budget.getAmount().subtract(actualAmount);
            item.put("remaining", remaining);

            return item;
        }).collect(Collectors.toList());

        report.put("budgetExecution", budgetExecution);

        // 4. 审批状态统计
        Map<Integer, Long> statusStats = expenseService.list(
                new LambdaQueryWrapper<FundingExpense>().eq(FundingExpense::getProjectId, projectId)).stream()
                .collect(Collectors.groupingBy(FundingExpense::getStatus, Collectors.counting()));

        Map<String, Object> statusMap = new HashMap<>();
        statusMap.put("pending", statusStats.getOrDefault(0, 0L)); // 待审核
        statusMap.put("leaderApproved", statusStats.getOrDefault(1, 0L)); // 主持人已通过
        statusMap.put("adminApproved", statusStats.getOrDefault(2, 0L)); // 管理员已复核
        statusMap.put("rejected", statusStats.getOrDefault(3, 0L)); // 已拒绝
        report.put("statusStats", statusMap);

        // 5. 最近报销记录
        LambdaQueryWrapper<FundingExpense> recentWrapper = new LambdaQueryWrapper<>();
        recentWrapper.eq(FundingExpense::getProjectId, projectId);
        recentWrapper.orderByDesc(FundingExpense::getApplyTime);
        recentWrapper.last("LIMIT 10");
        List<FundingExpense> recentExpenses = expenseService.list(recentWrapper);

        List<Map<String, Object>> recentList = recentExpenses.stream().map(exp -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", exp.getId());
            item.put("category", exp.getCategory());
            item.put("amount", exp.getAmount());
            item.put("description", exp.getDescription());
            item.put("status", exp.getStatus());
            item.put("applyTime", exp.getApplyTime());

            User applicant = userService.getById(exp.getApplicantId());
            if (applicant != null) {
                item.put("applicantName", applicant.getRealName());
            }

            return item;
        }).collect(Collectors.toList());

        report.put("recentExpenses", recentList);

        return Result.success(report);
    }
}

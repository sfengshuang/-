package com.research.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.research.entity.FundingExpense;
import com.research.entity.Project;
import com.research.entity.ProjectTask;
import com.research.entity.User;
import com.research.service.FundingExpenseService;
import com.research.service.ProjectService;
import com.research.service.ProjectTaskService;
import com.research.service.UserService;
import com.research.common.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.io.File;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/file")
public class FileManagerController {

    @Autowired
    private ProjectTaskService taskService;

    @Autowired
    private FundingExpenseService expenseService;

    @Autowired
    private ProjectService projectService;

    @Autowired
    private UserService userService;

    private static final String TASK_UPLOAD_DIR = System.getProperty("user.dir") + "/uploads/tasks/";
    private static final String DOCUMENT_UPLOAD_DIR = System.getProperty("user.dir") + "/uploads/documents/";

    /**
     * 获取文件列表（管理员）
     */
    @GetMapping("/list")
    @PreAuthorize("hasRole('admin')")
    public Result<Map<String, Object>> listFiles(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) String type) {

        List<Map<String, Object>> allFiles = new ArrayList<>();

        // 1. 获取任务文件
        if (type == null || "task".equals(type) || "all".equals(type)) {
            File taskDir = new File(TASK_UPLOAD_DIR);
            if (taskDir.exists()) {
                File[] files = taskDir.listFiles();
                if (files != null) {
                    for (File file : files) {
                        Map<String, Object> fileInfo = new HashMap<>();
                        fileInfo.put("id", "task_" + file.getName());
                        fileInfo.put("fileName", file.getName());
                        fileInfo.put("fileSize", file.length());
                        fileInfo.put("filePath", "/uploads/tasks/" + file.getName());
                        fileInfo.put("uploadTime", new Date(file.lastModified()));
                        fileInfo.put("fileType", "task");
                        fileInfo.put("uploaderName", "系统");
                        fileInfo.put("taskTitle", "任务文件");
                        fileInfo.put("projectName", "-");

                        allFiles.add(fileInfo);
                    }
                }
            }
        }

        // 2. 获取发票文件
        if (type == null || "invoice".equals(type) || "all".equals(type)) {
            LambdaQueryWrapper<FundingExpense> wrapper = new LambdaQueryWrapper<>();
            wrapper.isNotNull(FundingExpense::getInvoiceUrl);
            List<FundingExpense> expenses = expenseService.list(wrapper);

            for (FundingExpense expense : expenses) {
                if (expense.getInvoiceUrl() != null && !expense.getInvoiceUrl().isEmpty()) {
                    Map<String, Object> fileInfo = new HashMap<>();
                    fileInfo.put("id", "invoice_" + expense.getId());
                    fileInfo.put("fileName",
                            expense.getInvoiceUrl().substring(expense.getInvoiceUrl().lastIndexOf("/") + 1));
                    fileInfo.put("fileSize", 0); // 发票文件大小未知
                    fileInfo.put("filePath", expense.getInvoiceUrl());
                    fileInfo.put("uploadTime", java.sql.Timestamp.valueOf(expense.getApplyTime()));
                    fileInfo.put("fileType", "invoice");

                    // 申请人信息
                    if (expense.getApplicantId() != null) {
                        User applicant = userService.getById(expense.getApplicantId());
                        if (applicant != null) {
                            fileInfo.put("uploaderName", applicant.getRealName());
                            fileInfo.put("applicantName", applicant.getRealName());
                        }
                    }

                    fileInfo.put("expenseId", expense.getId());
                    fileInfo.put("expenseCategory", expense.getCategory());
                    fileInfo.put("expenseAmount", expense.getAmount());

                    // 项目信息
                    if (expense.getProjectId() != null) {
                        Project project = projectService.getById(expense.getProjectId());
                        if (project != null) {
                            fileInfo.put("projectName", project.getName());
                        }
                    }

                    allFiles.add(fileInfo);
                }
            }
        }

        // 3. 获取文档文件
        if (type == null || "document".equals(type) || "all".equals(type)) {
            File docDir = new File(DOCUMENT_UPLOAD_DIR);
            if (docDir.exists()) {
                File[] files = docDir.listFiles();
                if (files != null) {
                    for (File file : files) {
                        Map<String, Object> fileInfo = new HashMap<>();
                        fileInfo.put("id", "doc_" + file.getName());
                        fileInfo.put("fileName", file.getName());
                        fileInfo.put("fileSize", file.length());
                        fileInfo.put("filePath", "/uploads/documents/" + file.getName());
                        fileInfo.put("uploadTime", new Date(file.lastModified()));
                        fileInfo.put("fileType", "document");
                        fileInfo.put("uploaderName", "系统");
                        fileInfo.put("documentTitle", "文档附件");

                        allFiles.add(fileInfo);
                    }
                }
            }
        }

        // 按时间倒序排序
        allFiles.sort((a, b) -> {
            Date timeA = (Date) a.get("uploadTime");
            Date timeB = (Date) b.get("uploadTime");
            return timeB.compareTo(timeA);
        });

        // 分页
        int total = allFiles.size();
        int fromIndex = (page - 1) * size;
        int toIndex = Math.min(fromIndex + size, total);

        List<Map<String, Object>> pageFiles = fromIndex < total
                ? allFiles.subList(fromIndex, toIndex)
                : new ArrayList<>();

        Map<String, Object> result = new HashMap<>();
        result.put("records", pageFiles);
        result.put("total", total);
        result.put("page", page);
        result.put("size", size);

        return Result.success(result);
    }

    /**
     * 删除文件（管理员）
     */
    @DeleteMapping("/{fileId}")
    @PreAuthorize("hasRole('admin')")
    public Result<Void> deleteFile(@PathVariable String fileId) {
        try {
            // 判断文件类型
            if (fileId.startsWith("task_")) {
                String fileName = fileId.substring(5);
                File file = new File(TASK_UPLOAD_DIR + fileName);
                if (file.exists()) {
                    file.delete();
                }
            } else if (fileId.startsWith("invoice_")) {
                // 发票文件不物理删除，只标记状态
                Long expenseId = Long.parseLong(fileId.substring(8));
                FundingExpense expense = expenseService.getById(expenseId);
                if (expense != null) {
                    expense.setInvoiceUrl(null);
                    expenseService.updateById(expense);
                }
            } else if (fileId.startsWith("doc_")) {
                String fileName = fileId.substring(4);
                File file = new File(DOCUMENT_UPLOAD_DIR + fileName);
                if (file.exists()) {
                    file.delete();
                }
            }

            return Result.success();
        } catch (Exception e) {
            return Result.error("删除文件失败: " + e.getMessage());
        }
    }
}

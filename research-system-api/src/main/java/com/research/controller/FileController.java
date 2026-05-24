package com.research.controller;

import com.research.common.Result;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 文件上传控制器
 */
@RestController
@RequestMapping("/file")
public class FileController {

    /**
     * 上传任务文件
     */
    @PostMapping("/upload")
    @PreAuthorize("hasRole('admin') or hasRole('leader') or hasRole('core') or hasRole('member')")
    public Result<Map<String, Object>> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) Long taskId) {

        if (file.isEmpty()) {
            return Result.error("文件不能为空");
        }

        // 限制文件大小（100MB）
        long maxSize = 100 * 1024 * 1024;
        if (file.getSize() > maxSize) {
            return Result.error("文件大小不能超过100MB");
        }

        try {
            // 创建上传目录
            String uploadDir = System.getProperty("user.dir") + "/uploads/tasks/";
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
            String newFilename = UUID.randomUUID().toString() + extension;

            // 保存文件
            File destFile = new File(uploadDir + newFilename);
            file.transferTo(destFile);

            // 返回文件信息
            Map<String, Object> fileInfo = new HashMap<>();
            fileInfo.put("filename", newFilename);
            fileInfo.put("originalName", originalFilename);
            fileInfo.put("size", file.getSize());
            fileInfo.put("path", "/uploads/tasks/" + newFilename);
            fileInfo.put("taskId", taskId);

            return Result.success(fileInfo);
        } catch (IOException e) {
            e.printStackTrace();
            return Result.error("文件上传失败: " + e.getMessage());
        }
    }

    /**
     * 上传文档文件
     */
    @PostMapping("/upload/document")
    @PreAuthorize("hasRole('admin') or hasRole('leader') or hasRole('core') or hasRole('member')")
    public Result<Map<String, Object>> uploadDocument(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) Long documentId) {

        if (file.isEmpty()) {
            return Result.error("文件不能为空");
        }

        // 限制文件大小（50MB）
        long maxSize = 50 * 1024 * 1024;
        if (file.getSize() > maxSize) {
            return Result.error("文件大小不能超过50MB");
        }

        try {
            // 创建上传目录
            String uploadDir = System.getProperty("user.dir") + "/uploads/documents/";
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
            String newFilename = UUID.randomUUID().toString() + extension;

            // 保存文件
            File destFile = new File(uploadDir + newFilename);
            file.transferTo(destFile);

            // 返回文件信息
            Map<String, Object> fileInfo = new HashMap<>();
            fileInfo.put("filename", newFilename);
            fileInfo.put("originalName", originalFilename);
            fileInfo.put("size", file.getSize());
            fileInfo.put("path", "/uploads/documents/" + newFilename);
            fileInfo.put("documentId", documentId);

            return Result.success(fileInfo);
        } catch (IOException e) {
            e.printStackTrace();
            return Result.error("文件上传失败: " + e.getMessage());
        }
    }
}

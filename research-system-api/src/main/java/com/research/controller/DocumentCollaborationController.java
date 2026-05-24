package com.research.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.research.common.Result;
import com.research.entity.*;
import com.research.mapper.DocumentVersionMapper;
import com.research.mapper.DocumentCommentMapper;
import com.research.mapper.DocumentPermissionMapper;
import com.research.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/document")
public class DocumentCollaborationController {

    @Autowired
    private DocumentService documentService;

    @Autowired
    private DocumentVersionMapper versionMapper;

    @Autowired
    private DocumentCommentMapper commentMapper;

    @Autowired
    private DocumentPermissionMapper permissionMapper;

    @Autowired
    private UserService userService;

    @Autowired
    private TeamMemberService teamMemberService;

    /**
     * 获取文档版本历史
     */
    @GetMapping("/version/list/{documentId}")
    public Result<List<Map<String, Object>>> getVersionHistory(@PathVariable Long documentId) {
        LambdaQueryWrapper<DocumentVersion> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DocumentVersion::getDocumentId, documentId);
        wrapper.orderByDesc(DocumentVersion::getEditTime);
        List<DocumentVersion> versions = versionMapper.selectList(wrapper);

        List<Map<String, Object>> result = versions.stream().map(version -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", version.getId());
            map.put("version", version.getVersion());
            map.put("comment", version.getComment());
            map.put("editTime", version.getEditTime());

            User editor = userService.getById(version.getEditorId());
            if (editor != null) {
                map.put("editorName", editor.getRealName());
                map.put("editorUsername", editor.getUsername());
            }

            return map;
        }).collect(Collectors.toList());

        return Result.success(result);
    }

    /**
     * 获取特定版本内容
     */
    @GetMapping("/version/{versionId}")
    public Result<Map<String, Object>> getVersionContent(@PathVariable Long versionId) {
        DocumentVersion version = versionMapper.selectById(versionId);
        if (version == null) {
            return Result.error("版本不存在");
        }

        Map<String, Object> result = new HashMap<>();
        result.put("id", version.getId());
        result.put("version", version.getVersion());
        result.put("content", version.getContent());
        result.put("comment", version.getComment());
        result.put("editTime", version.getEditTime());

        User editor = userService.getById(version.getEditorId());
        if (editor != null) {
            result.put("editorName", editor.getRealName());
        }

        return Result.success(result);
    }

    /**
     * 回滚到指定版本
     */
    @PutMapping("/version/rollback/{versionId}")
    @PreAuthorize("hasRole('admin') or hasRole('leader')")
    public Result<Void> rollbackToVersion(@PathVariable Long versionId) {
        DocumentVersion version = versionMapper.selectById(versionId);
        if (version == null) {
            return Result.error("版本不存在");
        }

        Document doc = documentService.getById(version.getDocumentId());
        if (doc == null) {
            return Result.error("文档不存在");
        }

        // 保存当前版本到历史
        saveVersionHistory(doc, "回滚到版本 " + version.getVersion());

        // 更新文档内容
        doc.setContent(version.getContent());
        doc.setVersion(version.getVersion());
        documentService.updateById(doc);

        return Result.success();
    }

    /**
     * 获取文档评论列表
     */
    @GetMapping("/comment/list/{documentId}")
    public Result<List<Map<String, Object>>> getComments(@PathVariable Long documentId) {
        LambdaQueryWrapper<DocumentComment> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DocumentComment::getDocumentId, documentId);
        wrapper.isNull(DocumentComment::getParentId); // 只获取主评论
        wrapper.orderByDesc(DocumentComment::getCreateTime);
        List<DocumentComment> comments = commentMapper.selectList(wrapper);

        List<Map<String, Object>> result = comments.stream().map(comment -> {
            Map<String, Object> map = commentToMap(comment);

            // 获取回复
            LambdaQueryWrapper<DocumentComment> replyWrapper = new LambdaQueryWrapper<>();
            replyWrapper.eq(DocumentComment::getParentId, comment.getId());
            replyWrapper.orderByAsc(DocumentComment::getCreateTime);
            List<DocumentComment> replies = commentMapper.selectList(replyWrapper);

            map.put("replies", replies.stream().map(this::commentToMap).collect(Collectors.toList()));

            return map;
        }).collect(Collectors.toList());

        return Result.success(result);
    }

    /**
     * 添加评论
     */
    @PostMapping("/comment")
    public Result<Void> addComment(@RequestBody Map<String, Object> params) {
        Long documentId = Long.valueOf(params.get("documentId").toString());
        String content = params.get("content").toString();

        // 获取当前用户（必须）
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userService.getByUsername(username);
        if (currentUser == null) {
            return Result.error("用户不存在");
        }

        DocumentComment comment = new DocumentComment();
        comment.setDocumentId(documentId);
        comment.setContent(content);
        comment.setUserId(currentUser.getId()); // 设置用户ID

        if (params.containsKey("lineNumber")) {
            comment.setLineNumber(Integer.valueOf(params.get("lineNumber").toString()));
        }
        if (params.containsKey("selectedText")) {
            comment.setSelectedText(params.get("selectedText").toString());
        }
        if (params.containsKey("parentId") && params.get("parentId") != null) {
            comment.setParentId(Long.valueOf(params.get("parentId").toString()));
        }

        comment.setStatus(0);

        try {
            commentMapper.insert(comment);
            return Result.success();
        } catch (Exception e) {
            return Result.error("添加评论失败：" + e.getMessage());
        }
    }

    /**
     * 解决评论
     */
    @PutMapping("/comment/resolve/{commentId}")
    public Result<Void> resolveComment(@PathVariable Long commentId) {
        DocumentComment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            return Result.error("评论不存在");
        }
        comment.setStatus(1);
        commentMapper.updateById(comment);
        return Result.success();
    }

    /**
     * 设置文档权限
     */
    @PostMapping("/permission")
    public Result<Void> setPermission(@RequestBody Map<String, Object> params) {
        Long documentId = Long.valueOf(params.get("documentId").toString());
        Long userId = Long.valueOf(params.get("userId").toString());
        String permissionType = params.get("permissionType").toString();

        // 获取当前用户
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userService.getByUsername(username);
        if (currentUser == null) {
            return Result.error("用户不存在");
        }

        // 检查文档是否存在
        Document doc = documentService.getById(documentId);
        if (doc == null) {
            return Result.error("文档不存在");
        }

        // 权限检查：只有文档作者、项目主持人或管理员可以设置权限
        boolean hasPermission = false;
        if (doc.getAuthorId().equals(currentUser.getId())) {
            hasPermission = true; // 文档作者
        } else if ("admin".equals(currentUser.getRole())) {
            hasPermission = true; // 管理员
        } else if ("leader".equals(currentUser.getRole())) {
            hasPermission = true; // 项目主持人
        }

        if (!hasPermission) {
            return Result.error("没有权限设置文档权限");
        }

        // 检查是否已存在权限
        LambdaQueryWrapper<DocumentPermission> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DocumentPermission::getDocumentId, documentId);
        wrapper.eq(DocumentPermission::getUserId, userId);
        DocumentPermission existing = permissionMapper.selectOne(wrapper);

        if (existing != null) {
            existing.setPermissionType(permissionType);
            permissionMapper.updateById(existing);
        } else {
            DocumentPermission permission = new DocumentPermission();
            permission.setDocumentId(documentId);
            permission.setUserId(userId);
            permission.setPermissionType(permissionType);
            permission.setCreateTime(java.time.LocalDateTime.now());
            permission.setUpdateTime(java.time.LocalDateTime.now());
            
            try {
                permissionMapper.insert(permission);
            } catch (Exception e) {
                System.err.println("权限设置失败: " + e.getMessage());
                e.printStackTrace();
                return Result.error("权限设置失败：" + e.getMessage());
            }
        }

        return Result.success();
    }

    /**
     * 获取文档权限列表
     */
    @GetMapping("/permission/list/{documentId}")
    public Result<List<Map<String, Object>>> getPermissions(@PathVariable Long documentId) {
        LambdaQueryWrapper<DocumentPermission> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DocumentPermission::getDocumentId, documentId);
        List<DocumentPermission> permissions = permissionMapper.selectList(wrapper);

        List<Map<String, Object>> result = permissions.stream().map(perm -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", perm.getId());
            map.put("permissionType", perm.getPermissionType());

            User user = userService.getById(perm.getUserId());
            if (user != null) {
                map.put("userId", user.getId());
                map.put("username", user.getUsername());
                map.put("realName", user.getRealName());
            }

            return map;
        }).collect(Collectors.toList());

        return Result.success(result);
    }

    /**
     * 检查用户权限
     */
    @GetMapping("/permission/check")
    public Result<Map<String, Object>> checkPermission(
            @RequestParam Long documentId,
            @RequestParam(required = false) Long userId) {

        // 每次都重新获取当前用户，确保是最新的
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userService.getByUsername(username);
        if (currentUser == null) {
            return Result.error("用户未登录");
        }
        
        if (userId == null) {
            userId = currentUser.getId();
        }

        Document doc = documentService.getById(documentId);
        if (doc == null) {
            return Result.error("文档不存在");
        }

        Map<String, Object> result = new HashMap<>();
        result.put("canView", false);
        result.put("canEdit", false);

        // 1. 文档作者默认有查看和编辑权限
        boolean isAuthor = doc.getAuthorId() != null && doc.getAuthorId().equals(userId);
        if (isAuthor) {
            result.put("canView", true);
            result.put("canEdit", true);
            return Result.success(result);
        }

        // 2. 管理员和项目主持人始终有编辑权限
        if ("admin".equals(currentUser.getRole()) || "leader".equals(currentUser.getRole())) {
            result.put("canView", true);
            result.put("canEdit", true);
            return Result.success(result);
        }

        // 3. 检查allowCollaboration设置（仅允许查看，不允许编辑）
        if (doc.getAllowCollaboration() != null && doc.getAllowCollaboration()) {
            result.put("canView", true);
            // 注意：allowCollaboration为true只允许查看，不允许编辑
        }

        // 4. 检查accessLevel（仅允许查看，不允许编辑）
        if ("public".equals(doc.getAccessLevel())) {
            result.put("canView", true);
        } else if ("team".equals(doc.getAccessLevel()) && doc.getProjectId() != null) {
            result.put("canView", true);
        }

        // 5. 检查个人权限（实时从数据库查询）
        LambdaQueryWrapper<DocumentPermission> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(DocumentPermission::getDocumentId, documentId);
        wrapper.eq(DocumentPermission::getUserId, userId);
        DocumentPermission perm = permissionMapper.selectOne(wrapper);

        if (perm != null) {
            result.put("canView", true);
            // edit和admin权限都可以编辑
            if ("edit".equals(perm.getPermissionType()) || "admin".equals(perm.getPermissionType())) {
                result.put("canEdit", true);
            }
        }

        return Result.success(result);
    }

    /**
     * 文件上传（支持大文件）
     */
    @PostMapping("/upload")
    public Result<Map<String, Object>> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) Long documentId) {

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
            String newFilename = System.currentTimeMillis() + extension;

            // 保存文件
            File dest = new File(uploadDir + newFilename);
            file.transferTo(dest);

            // 返回文件信息
            Map<String, Object> result = new HashMap<>();
            result.put("fileUrl", "/uploads/documents/" + newFilename);
            result.put("fileName", originalFilename);
            result.put("fileSize", file.getSize());
            result.put("fileType", file.getContentType());

            // 如果关联到文档，更新文档
            if (documentId != null) {
                Document doc = documentService.getById(documentId);
                if (doc != null) {
                    doc.setFileUrl(result.get("fileUrl").toString());
                    doc.setFileSize(file.getSize());
                    documentService.updateById(doc);
                }
            }

            return Result.success(result);
        } catch (IOException e) {
            return Result.error("文件上传失败：" + e.getMessage());
        }
    }

    /**
     * 保存版本历史（内部方法）
     */
    private void saveVersionHistory(Document doc, String comment) {
        DocumentVersion version = new DocumentVersion();
        version.setDocumentId(doc.getId());
        version.setVersion(doc.getVersion());
        version.setContent(doc.getContent());
        version.setComment(comment);
        version.setEditTime(LocalDateTime.now());

        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userService.getByUsername(username);
        if (currentUser != null) {
            version.setEditorId(currentUser.getId());
        } else {
            // 如果获取不到用户，使用文档作者ID
            version.setEditorId(doc.getAuthorId());
        }

        try {
            versionMapper.insert(version);
        } catch (Exception e) {
            System.err.println("保存版本历史失败: " + e.getMessage());
        }
    }

    /**
     * 评论转Map
     */
    private Map<String, Object> commentToMap(DocumentComment comment) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", comment.getId());
        map.put("content", comment.getContent());
        map.put("lineNumber", comment.getLineNumber());
        map.put("selectedText", comment.getSelectedText());
        map.put("status", comment.getStatus());
        map.put("createTime", comment.getCreateTime());

        User user = userService.getById(comment.getUserId());
        if (user != null) {
            map.put("userName", user.getRealName());
            map.put("userUsername", user.getUsername());
        }

        return map;
    }

    /**
     * 生成文档分享链接
     */
    @PostMapping("/share")
    public Result<Map<String, Object>> shareDocument(@RequestParam Long documentId) {
        Document doc = documentService.getById(documentId);
        if (doc == null) {
            return Result.error("文档不存在");
        }

        // 获取当前用户
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userService.getByUsername(username);
        if (currentUser == null) {
            return Result.error("用户未登录");
        }

        // 生成唯一分享码
        String shareCode = generateShareCode(documentId, currentUser.getId());

        Map<String, Object> result = new HashMap<>();
        result.put("shareCode", shareCode);
        result.put("shareUrl", "/document/shared/" + shareCode);
        result.put("documentId", documentId);
        result.put("documentTitle", doc.getTitle());
        result.put("expireTime", LocalDateTime.now().plusDays(7)); // 7天后过期

        return Result.success(result);
    }

    /**
     * 通过分享码访问文档
     */
    @GetMapping("/shared/{shareCode}")
    public Result<Map<String, Object>> getSharedDocument(@PathVariable String shareCode) {
        // 解析分享码获取文档ID
        Long documentId = parseShareCode(shareCode);
        if (documentId == null) {
            return Result.error("分享链接无效或已过期");
        }

        Document doc = documentService.getById(documentId);
        if (doc == null) {
            return Result.error("文档不存在");
        }

        // 检查分享是否过期
        // 这里可以添加过期检查逻辑

        Map<String, Object> result = new HashMap<>();
        result.put("id", doc.getId());
        result.put("title", doc.getTitle());
        result.put("content", doc.getContent());
        result.put("type", doc.getType());
        result.put("version", doc.getVersion());
        result.put("authorId", doc.getAuthorId());
        result.put("allowCollaboration", doc.getAllowCollaboration());

        return Result.success(result);
    }

    /**
     * 生成分享码
     */
    private String generateShareCode(Long documentId, Long userId) {
        // 使用Base64编码生成分享码
        String raw = documentId + "-" + userId + "-" + System.currentTimeMillis();
        return java.util.Base64.getEncoder().encodeToString(raw.getBytes())
                .replace("+", "-").replace("/", "_").replace("=", "");
    }

    /**
     * 解析分享码
     */
    private Long parseShareCode(String shareCode) {
        try {
            // 解码分享码
            String decoded = new String(java.util.Base64.getUrlDecoder().decode(shareCode));
            // 格式: documentId-userId-timestamp
            String[] parts = decoded.split("-");
            if (parts.length >= 1) {
                return Long.parseLong(parts[0]);
            }
        } catch (Exception e) {
            return null;
        }
        return null;
    }
}

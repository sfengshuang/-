package com.research.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.research.common.Result;
import com.research.dto.DocumentDTO;
import com.research.entity.Document;
import com.research.entity.User;
import com.research.entity.DocumentVersion;
import com.research.entity.DocumentComment;
import com.research.service.DocumentService;
import com.research.service.UserService;
import com.research.service.ProjectService;
import com.research.service.TeamService;
import com.research.vo.DocumentVO;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.stream.Collectors;

/**
 * 文档管理控制器
 * 负责文档的增删改查、版本管理、权限控制等核心功能
 * 
 * 主要功能：
 * 1. 文档列表查询（支持权限过滤）
 * 2. 文档详情查询
 * 3. 文档创建（带权限验证）
 * 4. 文档更新（带版本管理）
 * 5. 文档删除
 * 6. 最近活动查询（聚合版本历史和评论记录）
 * 
 * @author Research System Team
 * @version 1.0
 */
@RestController
@RequestMapping("/document")
public class DocumentController {

    /**
     * 文档服务，提供文档的基本CRUD操作
     */
    @Autowired
    private DocumentService documentService;

    /**
     * 用户服务，用于获取用户信息
     */
    @Autowired
    private UserService userService;

    /**
     * 文档版本Mapper，用于操作文档版本历史表
     */
    @Autowired
    private com.research.mapper.DocumentVersionMapper versionMapper;

    /**
     * 文档评论Mapper，用于操作文档评论表
     */
    @Autowired
    private com.research.mapper.DocumentCommentMapper commentMapper;

    /**
     * 团队服务，用于获取团队信息
     */
    @Autowired
    private TeamService teamService;

    /**
     * 团队成员服务，用于查询用户所属团队
     */
    @Autowired
    private com.research.service.TeamMemberService teamMemberService;

    /**
     * 项目服务，用于获取项目信息
     */
    @Autowired
    private ProjectService projectService;

    /**
     * 获取文档列表
     * 支持按项目和类型筛选，自动根据用户权限过滤文档
     * 
     * 权限控制策略：
     * - 管理员(admin)：可以查看所有文档
     * - 普通用户：只能查看以下文档
     *   1. 自己创建的文档（author_id = 当前用户ID）
     *   2. 公开文档（access_level = 'public'）
     *   3. 所在团队的文档（access_level = 'team' 且 team_id 在用户所属团队中）
     *   4. 有明确权限的文档（在document_permission表中有记录）
     * 
     * @param projectId 项目ID（可选），用于筛选特定项目下的文档
     * @param type 文档类型（可选），如：项目报告、研究论文、会议记录等
     * @return 文档列表，包含项目名称、团队名称、作者名称等扩展信息
     */
    @GetMapping("/list")
    public Result<List<DocumentVO>> list(
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) String type) {

        // ========== 第一步：获取当前登录用户信息 ==========
        // 从Spring Security上下文中获取当前用户名
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        // 根据用户名查询用户对象
        User currentUser = userService.getByUsername(username);

        // 创建MyBatis-Plus查询条件包装器
        LambdaQueryWrapper<Document> wrapper = new LambdaQueryWrapper<>();

        // ========== 第二步：根据用户角色构建权限过滤条件 ==========
        if (currentUser != null) {
            // 管理员可以看到所有文档，不需要添加过滤条件
            if ("admin".equals(currentUser.getRole())) {
                // admin可以看到所有文档
            } else {
                // ========== 非管理员用户：需要应用权限过滤 ==========
                
                // 获取用户所在的所有团队ID（一个用户可能属于多个团队）
                java.util.List<com.research.entity.TeamMember> members = teamMemberService.getMembersByUserId(currentUser.getId());
                // 提取团队ID列表，使用final修饰符以便在lambda表达式中使用
                final java.util.List<Long> teamIds = (members != null && !members.isEmpty()) ? 
                    members.stream()
                        .map(com.research.entity.TeamMember::getTeamId)
                        .collect(java.util.stream.Collectors.toList()) : null;
                
                // ========== 构建复合查询条件（OR逻辑）==========
                wrapper.and(w -> {
                    // 条件1：用户自己创建的文档
                    w.eq(Document::getAuthorId, currentUser.getId());
                    
                    // 条件2：公开文档（所有人可访问）
                    w.or().eq(Document::getAccessLevel, "public");
                    
                    // 条件3：团队文档（用户所在团队的文档）
                    if (teamIds != null && !teamIds.isEmpty()) {
                        w.or().and(w2 -> w2
                            .eq(Document::getAccessLevel, "team")  // 文档访问级别为团队
                            .in(Document::getTeamId, teamIds)       // 且团队ID在用户所属团队列表中
                        );
                    }
                    
                    // 条件4：通过document_permission表明确授权的文档
                    // 使用子查询获取用户有权限的文档ID列表
                    w.or().inSql(Document::getId, 
                        "SELECT document_id FROM document_permission WHERE user_id = " + currentUser.getId());
                });
            }
        }

        // ========== 第三步：应用额外筛选条件 ==========
        // 如果指定了项目ID，只查询该项目下的文档
        if (projectId != null) {
            wrapper.eq(Document::getProjectId, projectId);
        }
        // 如果指定了文档类型，只查询该类型的文档
        if (type != null && !type.isEmpty()) {
            wrapper.eq(Document::getType, type);
        }
        
        // 按更新时间降序排列，最新的文档在前
        wrapper.orderByDesc(Document::getUpdateTime);
        
        // 执行查询，获取文档列表
        List<Document> documents = documentService.list(wrapper);

        // ========== 第四步：转换为VO对象，补充关联信息 ==========
        List<DocumentVO> voList = documents.stream().map(doc -> {
            DocumentVO vo = new DocumentVO();
            // 复制文档基本信息（标题、内容、类型、版本等）
            BeanUtils.copyProperties(doc, vo);

            // 获取并设置项目名称
            if (doc.getProjectId() != null) {
                com.research.entity.Project project = projectService.getById(doc.getProjectId());
                if (project != null) {
                    vo.setProjectName(project.getName());
                }
            }

            // 获取并设置团队名称
            if (doc.getTeamId() != null) {
                com.research.entity.Team team = teamService.getById(doc.getTeamId());
                if (team != null) {
                    vo.setTeamName(team.getName());
                }
            }

            // 获取并设置作者真实姓名
            if (doc.getAuthorId() != null) {
                User author = userService.getById(doc.getAuthorId());
                if (author != null) {
                    vo.setAuthorName(author.getRealName());
                }
            }

            return vo;
        }).collect(Collectors.toList());

        // 返回封装好的文档列表
        return Result.success(voList);
    }

    /**
     * 根据ID获取文档详情
     * 
     * @param id 文档ID
     * @return 文档详情信息
     */
    @GetMapping("/{id}")
    public Result<DocumentVO> getById(@PathVariable Long id) {
        // 根据ID查询文档
        Document doc = documentService.getById(id);
        if (doc == null) {
            return Result.error("文档不存在");
        }
        // 转换为VO对象
        DocumentVO vo = new DocumentVO();
        BeanUtils.copyProperties(doc, vo);
        return Result.success(vo);
    }

    /**
     * 创建新文档
     * 权限要求：admin、leader或core角色
     * 
     * 业务流程：
     * 1. 验证用户权限
     * 2. 检查团队创建权限（只有团队负责人能在团队中创建文档）
     * 3. 设置文档初始版本为v1.0
     * 4. 设置文档作者为当前登录用户
     * 5. 保存到数据库
     * 
     * @param dto 文档数据传输对象，包含标题、内容、类型、项目ID、团队ID等
     * @return 操作结果
     */
    @PostMapping
    @PreAuthorize("hasRole('admin') or hasRole('leader') or hasRole('core')")
    public Result<Void> create(@RequestBody DocumentDTO dto) {
        // 将DTO转换为实体对象
        Document doc = new Document();
        BeanUtils.copyProperties(dto, doc);
        // 设置初始版本号为v1.0
        doc.setVersion("v1.0");
        // 设置文档状态为1（正常）
        doc.setStatus(1);

        // ========== 设置文档作者为当前登录用户 ==========
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userService.getByUsername(username);
        if (currentUser != null) {
            doc.setAuthorId(currentUser.getId());

            // ========== 权限检查：团队文档创建权限验证 ==========
            // 如果文档关联到特定团队，需要验证用户是否有权限在该团队创建文档
            if (dto.getTeamId() != null) {
                com.research.entity.Team team = teamService.getById(dto.getTeamId());
                if (team != null && !team.getLeaderId().equals(currentUser.getId())
                        && !"admin".equals(currentUser.getRole())) {
                    // 只有团队负责人或管理员才能在团队中创建文档
                    return Result.error("只有团队负责人才能在当前团队创建文档");
                }
            }
        }

        // 保存文档到数据库
        documentService.save(doc);
        return Result.success();
    }

    /**
     * 更新文档
     * 支持文档内容更新、访问级别修改、协作开关修改等
     * 
     * 核心功能：
     * 1. 权限验证：验证用户是否有权限编辑该文档
     * 2. 版本管理：如果内容发生变化，自动保存历史版本
     * 3. 版本号自动递增：内容更新时自动升级版本号（v1.0 -> v1.1）
     * 
     * 编辑权限判断逻辑（满足任一即可）：
     * - 文档作者
     * - 管理员(admin)
     * - 项目主持人(leader)
     * - 核心成员(core)
     * - 文档开启了协作编辑(allowCollaboration=true)
     * 
     * @param dto 文档数据传输对象，必须包含文档ID
     * @return 操作结果
     */
    @PutMapping
    public Result<Void> update(@RequestBody DocumentDTO dto) {
        // ========== 第一步：查询文档是否存在 ==========
        Document doc = documentService.getById(dto.getId());
        if (doc == null) {
            return Result.error("文档不存在");
        }

        // ========== 第二步：获取当前登录用户 ==========
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userService.getByUsername(username);
        if (currentUser == null) {
            return Result.error("用户未登录");
        }

        // ========== 第三步：权限检查 ==========
        boolean canEdit = false;
        // 条件1：文档作者可以编辑
        if (doc.getAuthorId() != null && doc.getAuthorId().equals(currentUser.getId())) {
            canEdit = true; // 文档作者
        } 
        // 条件2：管理员可以编辑
        else if ("admin".equals(currentUser.getRole())) {
            canEdit = true; // 管理员
        } 
        // 条件3：项目主持人可以编辑
        else if ("leader".equals(currentUser.getRole())) {
            canEdit = true; // 项目主持人
        } 
        // 条件4：核心成员可以编辑
        else if ("core".equals(currentUser.getRole())) {
            canEdit = true; // 核心成员
        } 
        // 条件5：文档开启了协作编辑功能
        else if (doc.getAllowCollaboration() != null && doc.getAllowCollaboration()) {
            canEdit = true; // 启用了协作编辑
        }

        // 如果没有编辑权限，返回错误
        if (!canEdit) {
            return Result.error("没有权限编辑此文档");
        }

        // ========== 第四步：判断文档内容是否发生变化 ==========
        boolean contentChanged = dto.getContent() != null && !dto.getContent().equals(doc.getContent());
        
        // ========== 第五步：如果内容变化，保存历史版本 ==========
        if (contentChanged) {
            // 创建版本历史对象
            com.research.entity.DocumentVersion version = new com.research.entity.DocumentVersion();
            version.setDocumentId(doc.getId());          // 关联文档ID
            version.setVersion(doc.getVersion());        // 保存当前版本号
            version.setContent(doc.getContent());        // 保存当前内容（更新前的内容）
            version.setComment("编辑前版本");            // 版本说明
            version.setEditTime(java.time.LocalDateTime.now()); // 编辑时间
            version.setEditorId(currentUser.getId());    // 编辑者ID

            // 插入版本历史记录
            try {
                versionMapper.insert(version);
            } catch (Exception e) {
                // 版本保存失败不影响主流程，只记录错误日志
                System.err.println("保存版本历史失败: " + e.getMessage());
            }
        }

        // ========== 第六步：更新文档字段 ==========
        // 使用BeanUtils复制DTO中的字段到实体对象
        // 包括：title, content, type, projectId, teamId, accessLevel, allowCollaboration等
        BeanUtils.copyProperties(dto, doc);
        
        // ========== 第七步：版本号自动递增 ==========
        // 只有内容变化时才更新版本号，其他字段修改不影响版本号
        if (contentChanged) {
            String versionStr = doc.getVersion();
            // 验证版本号格式是否为 v数字.数字（如 v1.0, v2.3）
            if (versionStr != null && versionStr.matches("v\\d+\\.\\d+")) {
                // 解析版本号，递增次版本号
                String[] parts = versionStr.substring(1).split("\\.");
                int minor = Integer.parseInt(parts[1]) + 1;  // 次版本号+1
                doc.setVersion("v" + parts[0] + "." + minor); // 重新组装版本号
            }
        }
        
        // 保存更新后的文档
        documentService.updateById(doc);
        return Result.success();
    }

    /**
     * 删除文档
     * 权限要求：admin或leader角色
     * 
     * @param id 文档ID
     * @return 操作结果
     */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('admin') or hasRole('leader')")
    public Result<Void> delete(@PathVariable Long id) {
        // 根据ID删除文档（软删除，设置deleted字段为1）
        documentService.removeById(id);
        return Result.success();
    }

    /**
     * 获取文档最近活动记录
     * 
     * 功能说明：
     * 聚合文档的版本历史和评论记录，生成最近活动时间线
     * 用于展示文档的协作动态，帮助团队成员了解文档变更情况
     * 
     * 数据来源：
     * 1. document_version 表 - 编辑活动记录
     * 2. document_comment 表 - 评论活动记录
     * 
     * 活动类型：
     * - edit: 文档编辑（来自版本历史）
     * - comment: 评论/批注（来自评论表）
     * 
     * 业务流程：
     * 1. 查询最近10条版本历史记录（编辑活动）
     * 2. 查询最近10条评论记录（评论活动）
     * 3. 合并两种活动并按时间降序排列
     * 4. 返回最近20条活动记录
     * 
     * @param documentId 文档ID
     * @return 最近活动列表，每个活动包含：id, type, user, action, time
     */
    @GetMapping("/activity/recent/{documentId}")
    @PreAuthorize("isAuthenticated()")  // 需要用户登录
    public Result<List<Map<String, Object>>> getRecentActivities(@PathVariable Long documentId) {
        // 创建活动列表，用于存储所有活动记录
        List<Map<String, Object>> activities = new java.util.ArrayList<>();

        // ========== 第一部分：获取版本历史作为编辑活动 ==========
        // 创建版本历史查询条件
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<com.research.entity.DocumentVersion> versionWrapper = 
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
        versionWrapper.eq(com.research.entity.DocumentVersion::getDocumentId, documentId);  // 查询指定文档的版本
        versionWrapper.orderByDesc(com.research.entity.DocumentVersion::getEditTime);       // 按编辑时间降序
        versionWrapper.last("LIMIT 10");                                                     // 只取最近10条
        
        // 执行查询，获取版本历史列表
        java.util.List<com.research.entity.DocumentVersion> versions = versionMapper.selectList(versionWrapper);

        // 遍历版本历史，转换为活动记录
        for (com.research.entity.DocumentVersion version : versions) {
            Map<String, Object> activity = new HashMap<>();
            activity.put("id", "version_" + version.getId());  // 活动ID，前缀区分类型
            activity.put("type", "edit");                       // 活动类型：编辑
            
            // 获取编辑者姓名
            String editorName = "未知用户";
            if (version.getEditorId() != null) {
                User editor = userService.getById(version.getEditorId());
                if (editor != null) {
                    editorName = editor.getRealName();
                }
            }
            activity.put("user", editorName);
            
            // 构建活动描述，包含修改说明（如果有）
            activity.put("action",
                    "编辑了文档" + (version.getComment() != null && !version.getComment().isEmpty()
                            ? "（" + version.getComment() + "）"  // 有修改说明
                            : ""));                               // 无修改说明
            
            // 获取编辑时间
            activity.put("time", version.getEditTime() != null ? version.getEditTime().toString() : "");
            activities.add(activity);
        }

        // ========== 第二部分：获取评论作为评论活动 ==========
        // 创建评论查询条件
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<com.research.entity.DocumentComment> commentWrapper = 
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();
        commentWrapper.eq(com.research.entity.DocumentComment::getDocumentId, documentId);  // 查询指定文档的评论
        commentWrapper.orderByDesc(com.research.entity.DocumentComment::getCreateTime);     // 按创建时间降序
        commentWrapper.last("LIMIT 10");                                                     // 只取最近10条
        
        // 执行查询，获取评论列表
        java.util.List<com.research.entity.DocumentComment> comments = commentMapper.selectList(commentWrapper);

        // 遍历评论，转换为活动记录
        for (com.research.entity.DocumentComment comment : comments) {
            Map<String, Object> activity = new HashMap<>();
            activity.put("id", "comment_" + comment.getId());  // 活动ID，前缀区分类型
            activity.put("type", "comment");                    // 活动类型：评论
            
            // 根据评论类型构建不同的活动描述
            String action = "添加了评论";
            if (comment.getLineNumber() != null) {
                // 有行号说明是批注
                action = "在第 " + comment.getLineNumber() + " 行添加了批注";
            }
            if (comment.getStatus() != null && comment.getStatus() == 1) {
                // 状态为1说明已解决
                action = "标记评论为已解决";
            }
            
            // 获取评论者姓名
            String commentatorName = "未知用户";
            if (comment.getUserId() != null) {
                User commentator = userService.getById(comment.getUserId());
                if (commentator != null) {
                    commentatorName = commentator.getRealName();
                }
            }
            activity.put("user", commentatorName);
            activity.put("action", action);
            activity.put("time", comment.getCreateTime() != null ? comment.getCreateTime().toString() : "");
            activities.add(activity);
        }

        // ========== 第三部分：按时间排序 ==========
        // 使用自定义比较器，按时间降序排列（最新的活动在前）
        activities.sort((a, b) -> {
            String timeA = (String) a.get("time");
            String timeB = (String) b.get("time");
            
            // 处理null值的情况
            if (timeA == null && timeB == null)
                return 0;
            if (timeA == null)
                return 1;  // timeA为空，排在后面
            if (timeB == null)
                return -1; // timeB为空，排在后面
            
            // 字符串降序比较（时间格式为 yyyy-MM-dd HH:mm:ss）
            return timeB.compareTo(timeA);
        });

        // ========== 第四部分：限制返回数量 ==========
        // 只返回最近20条活动记录，避免数据过多
        if (activities.size() > 20) {
            activities = activities.subList(0, 20);
        }

        // 返回活动列表
        return Result.success(activities);
    }
}

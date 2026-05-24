package com.research.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.research.common.Result;
import com.research.dto.AchievementDTO;
import com.research.entity.Achievement;
import com.research.entity.AchievementAuthor;
import com.research.entity.User;
import com.research.mapper.AchievementAuthorMapper;
import com.research.service.AchievementService;
import com.research.service.UserService;
import com.research.vo.AchievementVO;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/achievement")
public class AchievementController {

    @Autowired
    private AchievementService achievementService;

    @Autowired
    private UserService userService;

    @Autowired
    private AchievementAuthorMapper authorMapper;

    /**
     * 高级检索成果
     * 支持：关键词、类型、年份、作者、状态等多条件筛选
     */
    @GetMapping("/list")
    public Result<List<AchievementVO>> list(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String author,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long teamId,
            @RequestParam(required = false) Long projectId) {

        LambdaQueryWrapper<Achievement> wrapper = new LambdaQueryWrapper<>();

        // 类型筛选
        if (type != null && !type.isEmpty()) {
            wrapper.eq(Achievement::getType, type);
        }

        // 年份筛选
        if (year != null) {
            wrapper.apply("YEAR(publish_date) = {0}", year);
        }

        // 关键词搜索（标题、摘要、关键词、作者）
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w
                    .like(Achievement::getTitle, keyword)
                    .or()
                    .like(Achievement::getAbstractText, keyword)
                    .or()
                    .like(Achievement::getKeywords, keyword)
                    .or()
                    .like(Achievement::getAuthors, keyword));
        }

        // 作者筛选
        if (author != null && !author.isEmpty()) {
            wrapper.like(Achievement::getAuthors, author);
        }

        // 状态筛选
        if (status != null) {
            wrapper.eq(Achievement::getStatus, status);
        } else {
            // 默认查询所有状态的成果
            wrapper.in(Achievement::getStatus, 0, 1, 2);
        }

        // 团队筛选
        if (teamId != null) {
            wrapper.eq(Achievement::getTeamId, teamId);
        }

        // 项目筛选
        if (projectId != null) {
            wrapper.eq(Achievement::getProjectId, projectId);
        }

        wrapper.orderByDesc(Achievement::getPublishDate);
        List<Achievement> achievements = achievementService.list(wrapper);

        List<AchievementVO> voList = achievements.stream().map(ach -> {
            AchievementVO vo = new AchievementVO();
            BeanUtils.copyProperties(ach, vo);
            return vo;
        }).collect(Collectors.toList());

        return Result.success(voList);
    }

    /**
     * 分页查询成果
     */
    @GetMapping("/page")
    public Result<Map<String, Object>> page(
            @RequestParam(defaultValue = "1") Integer current,
            @RequestParam(defaultValue = "10") Integer size,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) String keyword) {

        Page<Achievement> page = new Page<>(current, size);
        LambdaQueryWrapper<Achievement> wrapper = new LambdaQueryWrapper<>();

        if (type != null && !type.isEmpty()) {
            wrapper.eq(Achievement::getType, type);
        }
        if (year != null) {
            wrapper.apply("YEAR(publish_date) = {0}", year);
        }
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w
                    .like(Achievement::getTitle, keyword)
                    .or()
                    .like(Achievement::getAuthors, keyword));
        }
        wrapper.in(Achievement::getStatus, 0, 1, 2);
        wrapper.orderByDesc(Achievement::getPublishDate);

        achievementService.page(page, wrapper);

        Map<String, Object> result = new HashMap<>();
        result.put("records", page.getRecords());
        result.put("total", page.getTotal());
        result.put("current", page.getCurrent());
        result.put("size", page.getSize());

        return Result.success(result);
    }

    @GetMapping("/{id}")
    public Result<Map<String, Object>> getById(@PathVariable Long id) {
        Achievement ach = achievementService.getById(id);
        if (ach == null) {
            return Result.error("成果不存在");
        }

        // 增加浏览量
        ach.setViewCount(ach.getViewCount() == null ? 1 : ach.getViewCount() + 1);
        achievementService.updateById(ach);

        Map<String, Object> result = new HashMap<>();
        result.put("achievement", ach);

        // 获取作者列表
        LambdaQueryWrapper<AchievementAuthor> authorWrapper = new LambdaQueryWrapper<>();
        authorWrapper.eq(AchievementAuthor::getAchievementId, id);
        authorWrapper.orderByAsc(AchievementAuthor::getAuthorOrder);
        List<AchievementAuthor> authors = authorMapper.selectList(authorWrapper);
        result.put("authors", authors);

        return Result.success(result);
    }

    @PostMapping
    @PreAuthorize("hasRole('admin') or hasRole('leader') or hasRole('core')")
    public Result<Void> create(@RequestBody AchievementDTO dto) {
        Achievement ach = new Achievement();
        BeanUtils.copyProperties(dto, ach);
        ach.setStatus(1); // 1-已发布
        ach.setViewCount(0);
        ach.setIsPublic(1); // 默认公开

        // 生成分享码
        ach.setShareCode(generateShareCode());

        // 设置成果创建者为当前登录用户
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userService.getByUsername(username);
        if (currentUser != null) {
            ach.setCreatorId(currentUser.getId());
        }

        achievementService.save(ach);

        // 保存作者信息
        if (dto.getAuthorList() != null && !dto.getAuthorList().isEmpty()) {
            saveAuthors(ach.getId(), dto.getAuthorList());
        }

        return Result.success();
    }

    @PutMapping
    @PreAuthorize("hasRole('admin') or hasRole('leader') or hasRole('core')")
    public Result<Void> update(@RequestBody AchievementDTO dto) {
        Achievement ach = achievementService.getById(dto.getId());
        if (ach == null) {
            return Result.error("成果不存在");
        }
        BeanUtils.copyProperties(dto, ach);
        achievementService.updateById(ach);

        // 更新作者信息
        if (dto.getAuthorList() != null) {
            // 删除旧作者
            LambdaQueryWrapper<AchievementAuthor> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(AchievementAuthor::getAchievementId, ach.getId());
            authorMapper.delete(wrapper);

            // 保存新作者
            saveAuthors(ach.getId(), dto.getAuthorList());
        }

        return Result.success();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('admin') or hasRole('leader')")
    public Result<Void> delete(@PathVariable Long id) {
        achievementService.removeById(id);
        return Result.success();
    }

    /**
     * 上传成果附件
     */
    @PostMapping("/upload")
    public Result<Map<String, Object>> uploadAttachment(
            @RequestParam("file") MultipartFile file,
            @RequestParam Long achievementId) {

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
            String uploadDir = System.getProperty("user.dir") + "/uploads/achievements/";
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

            // 更新成果附件信息
            Achievement ach = achievementService.getById(achievementId);
            if (ach != null) {
                ach.setAttachmentUrl("/uploads/achievements/" + newFilename);
                ach.setAttachmentName(originalFilename);
                ach.setAttachmentSize(file.getSize());
                achievementService.updateById(ach);
            }

            // 返回文件信息
            Map<String, Object> result = new HashMap<>();
            result.put("fileUrl", "/uploads/achievements/" + newFilename);
            result.put("fileName", originalFilename);
            result.put("fileSize", file.getSize());

            return Result.success(result);
        } catch (IOException e) {
            return Result.error("文件上传失败：" + e.getMessage());
        }
    }

    /**
     * 获取成果统计信息
     */
    @GetMapping("/statistics")
    public Result<Map<String, Object>> getStatistics(
            @RequestParam(required = false) Long teamId,
            @RequestParam(required = false) Long projectId) {

        LambdaQueryWrapper<Achievement> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Achievement::getStatus, 1); // 只统计已发布的

        if (teamId != null) {
            wrapper.eq(Achievement::getTeamId, teamId);
        }
        if (projectId != null) {
            wrapper.eq(Achievement::getProjectId, projectId);
        }

        List<Achievement> achievements = achievementService.list(wrapper);

        Map<String, Object> stats = new HashMap<>();

        // 总数
        stats.put("total", achievements.size());

        // 按类型统计
        Map<String, Long> typeStats = achievements.stream()
                .collect(Collectors.groupingBy(Achievement::getType, Collectors.counting()));
        stats.put("typeStats", typeStats);

        // 按年份统计
        Map<Integer, Long> yearStats = achievements.stream()
                .filter(a -> a.getPublishDate() != null)
                .collect(Collectors.groupingBy(
                        a -> a.getPublishDate().getYear(),
                        Collectors.counting()));
        stats.put("yearStats", yearStats);

        // 总览量
        int totalViews = achievements.stream()
                .mapToInt(a -> a.getViewCount() == null ? 0 : a.getViewCount())
                .sum();
        stats.put("totalViews", totalViews);

        return Result.success(stats);
    }

    /**
     * 获取团队成果展示页数据（对外分享）
     */
    @GetMapping("/team-showcase/{teamId}")
    public Result<Map<String, Object>> getTeamShowcase(@PathVariable Long teamId) {
        // 获取团队所有公开成果
        LambdaQueryWrapper<Achievement> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Achievement::getTeamId, teamId);
        wrapper.eq(Achievement::getStatus, 1);
        wrapper.eq(Achievement::getIsPublic, 1);
        wrapper.orderByDesc(Achievement::getPublishDate);

        List<Achievement> achievements = achievementService.list(wrapper);

        Map<String, Object> result = new HashMap<>();
        result.put("achievements", achievements);
        result.put("total", achievements.size());

        // 统计信息
        Map<String, Long> typeStats = achievements.stream()
                .collect(Collectors.groupingBy(Achievement::getType, Collectors.counting()));
        result.put("typeStats", typeStats);

        return Result.success(result);
    }

    /**
     * 通过分享码访问成果
     */
    @GetMapping("/shared/{shareCode}")
    public Result<Map<String, Object>> getSharedAchievement(@PathVariable String shareCode) {
        LambdaQueryWrapper<Achievement> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Achievement::getShareCode, shareCode);
        wrapper.eq(Achievement::getIsPublic, 1);

        Achievement ach = achievementService.getOne(wrapper);
        if (ach == null) {
            return Result.error("成果不存在或未公开");
        }

        // 增加浏览量
        ach.setViewCount(ach.getViewCount() == null ? 1 : ach.getViewCount() + 1);
        achievementService.updateById(ach);

        Map<String, Object> result = new HashMap<>();
        result.put("achievement", ach);

        return Result.success(result);
    }

    /**
     * 保存作者信息
     */
    private void saveAuthors(Long achievementId, List<Map<String, Object>> authors) {
        for (int i = 0; i < authors.size(); i++) {
            Map<String, Object> authorData = authors.get(i);
            AchievementAuthor author = new AchievementAuthor();
            author.setAchievementId(achievementId);

            if (authorData.containsKey("userId")) {
                author.setUserId(Long.valueOf(authorData.get("userId").toString()));
                author.setIsRegistered(1);
            } else {
                author.setIsRegistered(0);
            }

            author.setAuthorName(authorData.get("authorName").toString());

            if (authorData.containsKey("authorUnit")) {
                author.setAuthorUnit(authorData.get("authorUnit").toString());
            }

            author.setAuthorOrder(i + 1);

            if (authorData.containsKey("authorType")) {
                author.setAuthorType(authorData.get("authorType").toString());
            }

            if (authorData.containsKey("email")) {
                author.setEmail(authorData.get("email").toString());
            }

            authorMapper.insert(author);
        }
    }

    /**
     * 生成分享码（8位随机字符）
     */
    private String generateShareCode() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        Random random = new Random();
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            code.append(chars.charAt(random.nextInt(chars.length())));
        }
        return code.toString();
    }

    /**
     * 分享成果（生成分享码）
     */
    @PostMapping("/share/{id}")
    @PreAuthorize("isAuthenticated()")
    public Result<Map<String, Object>> shareAchievement(@PathVariable Long id) {
        Achievement achievement = achievementService.getById(id);
        if (achievement == null) {
            return Result.error(404, "成果不存在");
        }

        // 生成分享码
        String shareCode = generateShareCode();
        achievement.setShareCode(shareCode);
        achievement.setIsPublic(1); // 设置为公开
        achievementService.updateById(achievement);

        Map<String, Object> result = new HashMap<>();
        result.put("shareCode", shareCode);
        result.put("shareUrl", "/achievement/public/" + shareCode);
        result.put("title", achievement.getTitle());

        return Result.success(result);
    }

    /**
     * 通过分享码访问成果（公开访问，无需登录）
     */
    @GetMapping("/public/{shareCode}")
    public Result<AchievementVO> getPublicAchievement(@PathVariable String shareCode) {
        LambdaQueryWrapper<Achievement> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Achievement::getShareCode, shareCode);
        wrapper.eq(Achievement::getIsPublic, 1);
        Achievement achievement = achievementService.getOne(wrapper);

        if (achievement == null) {
            return Result.error(404, "成果不存在或已取消分享");
        }

        // 增加浏览量
        achievement.setViewCount(achievement.getViewCount() == null ? 1 : achievement.getViewCount() + 1);
        achievementService.updateById(achievement);

        AchievementVO vo = new AchievementVO();
        BeanUtils.copyProperties(achievement, vo);
        return Result.success(vo);
    }

    /**
     * 获取团队成果列表（公开访问）
     */
    @GetMapping("/team/{teamId}/public")
    public Result<List<AchievementVO>> getTeamPublicAchievements(@PathVariable Long teamId) {
        LambdaQueryWrapper<Achievement> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Achievement::getTeamId, teamId);
        wrapper.eq(Achievement::getIsPublic, 1);
        wrapper.orderByDesc(Achievement::getPublishDate);

        List<Achievement> achievements = achievementService.list(wrapper);
        List<AchievementVO> voList = achievements.stream().map(ach -> {
            AchievementVO vo = new AchievementVO();
            BeanUtils.copyProperties(ach, vo);
            return vo;
        }).collect(Collectors.toList());

        return Result.success(voList);
    }
}

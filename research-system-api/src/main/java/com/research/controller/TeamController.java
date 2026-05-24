package com.research.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.research.common.Result;
import com.research.dto.TeamDTO;
import com.research.entity.Team;
import com.research.entity.User;
import com.research.service.TeamService;
import com.research.service.UserService;
import com.research.vo.TeamVO;
import jakarta.validation.Valid;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/team")
public class TeamController {

    @Autowired
    private TeamService teamService;

    @Autowired
    private UserService userService;

    @GetMapping("/list")
    public Result<List<TeamVO>> list() {
        LambdaQueryWrapper<Team> wrapper = new LambdaQueryWrapper<>();
        // 查询所有状态的团队
        wrapper.orderByDesc(Team::getCreateTime);
        List<Team> teams = teamService.list(wrapper);

        List<TeamVO> teamVOList = teams.stream().map(team -> {
            TeamVO teamVO = new TeamVO();
            BeanUtils.copyProperties(team, teamVO);
            return teamVO;
        }).collect(Collectors.toList());

        return Result.success(teamVOList);
    }

    @PostMapping
    @PreAuthorize("hasRole('admin') or hasRole('leader')")
    public Result<Void> create(@Valid @RequestBody TeamDTO teamDTO) {
        Team team = new Team();
        BeanUtils.copyProperties(teamDTO, team);
        team.setStatus(1);
        team.setMemberCount(1);

        // 设置团队负责人为当前登录用户
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User currentUser = userService.getByUsername(username);
        if (currentUser != null) {
            team.setLeaderId(currentUser.getId());
        }

        teamService.save(team);
        return Result.success();
    }

    @PutMapping
    @PreAuthorize("hasRole('admin') or hasRole('leader')")
    public Result<Void> update(@Valid @RequestBody TeamDTO teamDTO) {
        Team team = new Team();
        BeanUtils.copyProperties(teamDTO, team);
        teamService.updateById(team);
        return Result.success();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('admin')")
    public Result<Void> delete(@PathVariable Long id) {
        teamService.removeById(id);
        return Result.success();
    }
}

package com.research.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.research.entity.ProjectTask;
import com.research.mapper.ProjectTaskMapper;
import com.research.service.ProjectTaskService;
import org.springframework.stereotype.Service;

@Service
public class ProjectTaskServiceImpl extends ServiceImpl<ProjectTaskMapper, ProjectTask> implements ProjectTaskService {
}

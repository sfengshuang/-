package com.research.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.research.entity.SysLog;
import com.research.mapper.SysLogMapper;
import com.research.service.SysLogService;
import org.springframework.stereotype.Service;

@Service
public class SysLogServiceImpl extends ServiceImpl<SysLogMapper, SysLog> implements SysLogService {
}

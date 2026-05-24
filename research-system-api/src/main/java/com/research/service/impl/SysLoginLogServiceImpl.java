package com.research.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.research.entity.SysLoginLog;
import com.research.mapper.SysLoginLogMapper;
import com.research.service.SysLoginLogService;
import org.springframework.stereotype.Service;

@Service
public class SysLoginLogServiceImpl extends ServiceImpl<SysLoginLogMapper, SysLoginLog> implements SysLoginLogService {
}

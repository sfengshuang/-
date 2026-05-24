package com.research.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.research.entity.FundingBudget;
import com.research.mapper.FundingBudgetMapper;
import com.research.service.FundingBudgetService;
import org.springframework.stereotype.Service;

@Service
public class FundingBudgetServiceImpl extends ServiceImpl<FundingBudgetMapper, FundingBudget>
        implements FundingBudgetService {
}

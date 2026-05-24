package com.research.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.research.entity.FundingExpense;
import com.research.mapper.FundingExpenseMapper;
import com.research.service.FundingExpenseService;
import org.springframework.stereotype.Service;

@Service
public class FundingExpenseServiceImpl extends ServiceImpl<FundingExpenseMapper, FundingExpense>
        implements FundingExpenseService {
}

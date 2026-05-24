package com.research.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.research.entity.TeamMember;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface TeamMemberMapper extends BaseMapper<TeamMember> {
}

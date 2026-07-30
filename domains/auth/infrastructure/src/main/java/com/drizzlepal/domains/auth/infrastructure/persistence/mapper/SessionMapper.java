package com.drizzlepal.domains.auth.infrastructure.persistence.mapper;

import org.apache.ibatis.annotations.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.SessionDO;

@Mapper
public interface SessionMapper extends BaseMapper<SessionDO> { }

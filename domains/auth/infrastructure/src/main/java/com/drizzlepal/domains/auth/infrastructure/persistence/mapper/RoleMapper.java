package com.drizzlepal.domains.auth.infrastructure.persistence.mapper;

import org.apache.ibatis.annotations.Mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.RoleDO;

@Mapper
public interface RoleMapper extends BaseMapper<RoleDO> { }

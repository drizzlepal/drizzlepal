package com.drizzlepal.domains.auth.infrastructure.persistence.mapper;

import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;

import org.apache.ibatis.annotations.Mapper;

import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.RefreshTokenDO;

@Mapper
public interface RefreshTokenMapper extends InfrastructureMapper<RefreshTokenDO> { }

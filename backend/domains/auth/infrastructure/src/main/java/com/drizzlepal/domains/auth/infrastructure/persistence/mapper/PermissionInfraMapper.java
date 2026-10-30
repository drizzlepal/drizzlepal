package com.drizzlepal.domains.auth.infrastructure.persistence.mapper;

import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;

import org.apache.ibatis.annotations.Mapper;

import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.PermissionInfraDataObj;

@Mapper
public  interface PermissionInfraMapper extends InfrastructureMapper<PermissionInfraDataObj> { }

package com.drizzlepal.domains.auth.infrastructure.persistence.mapper;

import com.drizzlepal.domains.common.infrastructure.persistence.mapper.InfrastructureMapper;

import com.drizzlepal.domains.auth.infrastructure.persistence.dataobject.SettingInfraDataObj;

import org.apache.ibatis.annotations.Mapper;

/** 设置项 Mapper。 */
@Mapper
public interface SettingInfraMapper extends InfrastructureMapper<SettingInfraDataObj> {

}
